package com.minhtrong67.wifivault

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minhtrong67.wifivault.data.AuthRepository
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.data.Category
import com.minhtrong67.wifivault.data.ExportKind
import com.minhtrong67.wifivault.data.ExportRequest
import com.minhtrong67.wifivault.data.FileError
import com.minhtrong67.wifivault.data.FileFormat
import com.minhtrong67.wifivault.data.FileIO
import com.minhtrong67.wifivault.data.Msg
import com.minhtrong67.wifivault.data.ReportData
import com.minhtrong67.wifivault.data.ReportExporter
import com.minhtrong67.wifivault.data.ReportSlice
import com.minhtrong67.wifivault.data.SettingsRepository
import com.minhtrong67.wifivault.data.StartPage
import com.minhtrong67.wifivault.data.TextSize
import com.minhtrong67.wifivault.data.ThemeMode
import com.minhtrong67.wifivault.data.VaultRepository
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.data.WifiFilters
import com.minhtrong67.wifivault.data.WifiInput
import com.minhtrong67.wifivault.data.catId
import com.minhtrong67.wifivault.data.validateCategory
import com.minhtrong67.wifivault.data.validateWifi
import com.minhtrong67.wifivault.data.wifiId
import com.minhtrong67.wifivault.ui.theme.Accents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

enum class ImportKind { WIFI, CATEGORIES }

/** Kế hoạch nhập đang chờ người dùng xác nhận */
data class ImportPlan(
    val kind: ImportKind,
    val wifiRows: List<WifiInput>,
    val catRows: List<String>,
    val fresh: Int,
    val overwritten: Int,
    val skipped: Int,
) {
    val total: Int
        get() = fresh + overwritten
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val authRepo = AuthRepository(app)
    private val vaultRepo = VaultRepository()
    private val settingsRepo = SettingsRepository(app)

    /** null = đang đọc cài đặt (splash vẫn hiển thị để tránh nháy sai màu) */
    val settings = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val authState: StateFlow<AuthState> = authRepo.state.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val _events = Channel<Msg>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private fun say(res: Int, vararg args: Any) { _events.trySend(Msg(res, args.toList())) }

    /** Cho UI hiển thị một thông báo (snackbar) */
    fun notify(res: Int) = say(res)

    @OptIn(ExperimentalCoroutinesApi::class)
    val vault: StateFlow<VaultUi> = authState
        .map { (it as? AuthState.SignedIn)?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(VaultUi())
            else vaultRepo.observe(uid)
                .onStart { emit(VaultUi()) }
                .catch { say(R.string.data_load_fail); emit(VaultUi(loading = false)) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, VaultUi())

    private val uid: String? get() = (authState.value as? AuthState.SignedIn)?.uid

    // ------------------------------------------------------------------ Đăng nhập
    /** Gọi từ UI (cần Activity context) */
    suspend fun signIn(activity: Context): Boolean = try {
        authRepo.signIn(activity); true
    } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
        false // người dùng tự đóng hộp thoại → không báo lỗi
    } catch (e: Exception) {
        say(R.string.auth_failed); false
    }

    fun signOut() { viewModelScope.launch { authRepo.signOut() } }

    // ------------------------------------------------------------------ Cài đặt
    fun setTheme(v: ThemeMode) { viewModelScope.launch { settingsRepo.setTheme(v) } }
    fun setSeed(v: Int) { viewModelScope.launch { settingsRepo.setSeed(v) } }
    fun setDynamic(v: Boolean) { viewModelScope.launch { settingsRepo.setDynamic(v) } }
    fun setTextSize(v: TextSize) { viewModelScope.launch { settingsRepo.setTextSize(v) } }
    fun setStartPage(v: StartPage) { viewModelScope.launch { settingsRepo.setStartPage(v) } }
    fun resetSettings() { viewModelScope.launch { settingsRepo.reset(); say(R.string.settings_reset_done) } }

    // ------------------------------------------------------------------ Bộ lọc wifi
    private val _filters = MutableStateFlow(WifiFilters())
    val filters: StateFlow<WifiFilters> = _filters
    fun updateFilters(f: (WifiFilters) -> WifiFilters) = _filters.update(f)

    // ------------------------------------------------------------------ Wifi
    fun saveWifi(editing: Wifi?, data: WifiInput) {
        val uid = uid ?: return
        val v = vault.value
        val onError = { say(R.string.wifi_toast_save_fail) }
        if (editing == null) {
            vaultRepo.upsertWifis(uid, listOf(data), v.wifis.map { it.id }.toSet(), v.categories.map { it.id }.toSet(), onError)
            say(R.string.wifi_toast_added)
        } else {
            vaultRepo.updateWifi(uid, editing.id, data, editing.createdAt, onError)
            say(R.string.wifi_toast_updated)
        }
    }

    fun deleteWifi(w: Wifi) {
        val uid = uid ?: return
        vaultRepo.deleteWifis(uid, listOf(w.id)) { say(R.string.wifi_toast_delete_fail) }
        say(R.string.wifi_toast_deleted)
    }

    // ------------------------------------------------------------------ Danh mục
    fun addCategory(name: String) {
        val uid = uid ?: return
        vaultRepo.addCategory(uid, name) { say(R.string.cat_toast_fail) }
        say(R.string.cat_toast_added)
    }

    fun renameCategory(cat: Category, newName: String) {
        val uid = uid ?: return
        vaultRepo.renameCategory(uid, cat, newName, vault.value.wifis) { say(R.string.cat_toast_fail) }
        say(R.string.cat_toast_renamed)
    }

    /** @return true nếu đã xoá, false nếu danh mục còn wifi đang dùng */
    fun deleteCategory(cat: Category): Boolean {
        val uid = uid ?: return false
        val used = vault.value.wifis.count { it.category == cat.name }
        if (used > 0) { say(R.string.cat_cannot_delete, used); return false }
        vaultRepo.deleteCategory(uid, cat.id) { say(R.string.cat_toast_fail) }
        say(R.string.cat_toast_deleted)
        return true
    }

    fun checkCategory(name: String, selfName: String?): Msg? = validateCategory(name, vault.value.categories.map { it.name }, selfName)

    // ------------------------------------------------------------------ Xuất
    fun export(context: Context, uri: Uri, req: ExportRequest) {
        val v = vault.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val wifis = v.wifis.sortedWith(compareBy<Wifi>({ it.createdAt }, { it.name }))
                val cats = v.categories.sortedWith(compareBy<Category>({ it.createdAt }, { it.name }))
                context.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
                    if (req.kind == ExportKind.REPORT) ReportExporter.export(context, out, req.format, buildReport(v))
                    else FileIO.write(out, req, wifis, cats)
                }
                when (req.kind) {
                    ExportKind.WIFI -> say(R.string.data_exported, wifis.size, req.format.label)
                    ExportKind.CATEGORIES -> say(R.string.data_exported, cats.size, req.format.label)
                    ExportKind.ALL -> say(R.string.data_exported_all, wifis.size, cats.size, req.format.label)
                    ExportKind.REPORT -> say(R.string.stats_export_done, req.format.label)
                }
            } catch (e: Exception) {
                say(if (req.kind == ExportKind.REPORT) R.string.stats_export_fail else R.string.data_export_fail)
            }
        }
    }

    private fun buildReport(v: VaultUi): ReportData {
        val byCat = v.wifis.groupingBy { it.category }.eachCount().entries
            .sortedWith(compareBy({ -it.value }, { it.key }))
        val avg = if (v.wifis.isEmpty()) "0" else "%.1f".format(v.wifis.sumOf { it.password.length }.toDouble() / v.wifis.size)
        return ReportData(
            total = v.wifis.size,
            categoriesCount = v.categories.size,
            avgLength = avg,
            withNote = v.wifis.count { it.note.isNotEmpty() },
            slices = byCat.map { ReportSlice(it.key, it.value, Accents[v.accentOf(it.key) % Accents.size].toArgb()) },
        )
    }

    // ------------------------------------------------------------------ Nhập
    private val _plan = MutableStateFlow<ImportPlan?>(null)
    val importPlan: StateFlow<ImportPlan?> = _plan

    fun prepareImport(context: Context, uri: Uri, kind: ImportKind) {
        val v = vault.value
        viewModelScope.launch {
            try {
                val plan = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readCapped(FileIO.MAX_BYTES) }
                    when (kind) {
                        ImportKind.WIFI -> {
                            val rows = FileIO.readWifis(bytes)
                            val valid = rows.filter { !validateWifi(it).hasAny }
                            val unique = LinkedHashMap<String, WifiInput>().also { m -> valid.forEach { m[wifiId(it.name)] = it } }
                            val ids = v.wifis.map { it.id }.toSet()
                            val over = unique.keys.count { it in ids }
                            ImportPlan(kind, unique.values.toList(), emptyList(), unique.size - over, over, rows.size - valid.size)
                        }
                        ImportKind.CATEGORIES -> {
                            val names = FileIO.readCategories(bytes)
                            val validNames = names.filter { validateCategory(it, emptyList()) == null }
                            val valid = validNames.associateBy { catId(it) }
                            val ids = v.categories.map { it.id }.toSet()
                            val fresh = valid.keys.count { it !in ids }
                            ImportPlan(kind, emptyList(), valid.values.toList(), fresh, valid.size - fresh, names.size - validNames.size)
                        }
                    }
                }
                if (plan.total == 0) say(R.string.data_no_valid) else _plan.value = plan
            } catch (e: FileError) {
                say(e.res)
            } catch (e: Exception) {
                say(R.string.data_read_fail)
            }
        }
    }

    fun cancelImport() { _plan.value = null }

    fun confirmImport() {
        val plan = _plan.value ?: return
        _plan.value = null
        val uid = uid ?: return
        val v = vault.value
        val onError = { say(R.string.data_import_fail) }
        when (plan.kind) {
            ImportKind.WIFI -> {
                val (total, updated) = vaultRepo.upsertWifis(
                    uid, plan.wifiRows, v.wifis.map { it.id }.toSet(), v.categories.map { it.id }.toSet(), onError
                )
                say(R.string.data_imported_wifi, total, total - updated, updated)
            }
            ImportKind.CATEGORIES -> {
                val added = vaultRepo.upsertCategories(uid, plan.catRows, v.categories.map { it.id }.toSet(), onError)
                say(R.string.data_imported_cat, added)
            }
        }
    }
}

/** Đọc tối đa [max] byte; vượt quá thì coi như file không hợp lệ (tránh tốn RAM với file khổng lồ) */
private fun InputStream.readCapped(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
        val n = read(buf)
        if (n < 0) break
        total += n
        if (total > max) throw FileError(R.string.data_read_fail)
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
