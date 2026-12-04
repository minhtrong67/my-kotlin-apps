package com.expressive.launcher

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.MediaStore
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.expressive.launcher.data.AppEntry
import com.expressive.launcher.data.AppItem
import com.expressive.launcher.data.FolderItem
import com.expressive.launcher.data.GRID_COLS
import com.expressive.launcher.data.GRID_ROWS
import com.expressive.launcher.data.HomeState
import com.expressive.launcher.data.WidgetItem
import com.expressive.launcher.widgets.WidgetController
import com.expressive.launcher.data.LauncherSettings
import com.expressive.launcher.icons.IconProvider
import com.expressive.launcher.icons.IconShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application
    private val launcherApps = application.getSystemService(LauncherApps::class.java)
    private val prefs = application.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val user: UserHandle = Process.myUserHandle()

    val iconProvider = IconProvider()
    val widgets = WidgetController(application)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _hidden = MutableStateFlow(prefs.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet())
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    /** Danh sách app hiển thị trong drawer (đã trừ app bị ẩn). */
    val visibleApps: StateFlow<List<AppEntry>> = combine(_apps, _hidden) { a, h -> a.filter { it.key !in h } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _home = MutableStateFlow(HomeState.fromJson(prefs.getString(KEY_HOME, null)))
    val home: StateFlow<HomeState> = _home.asStateFlow()

    /** Trang home đang xem (UI cập nhật), dùng khi "Add to home" / thêm widget. */
    @Volatile
    var currentPage: Int = 0
        private set

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    /** Phản hồi ngắn, không chặn (hiển thị bằng Snackbar). */
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** null = chưa khởi tạo dock lần đầu. */
    private val _dockKeys = MutableStateFlow<List<String>?>(
        prefs.getString(KEY_DOCK, null)?.split('\n')?.filter { it.isNotEmpty() }
    )

    val dock: StateFlow<List<AppEntry>> = combine(_apps, _dockKeys) { apps, keys ->
        val byKey = apps.associateBy { it.key }
        keys.orEmpty().mapNotNull { byKey[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _settings = MutableStateFlow(
        LauncherSettings(
            themedIcons = prefs.getBoolean(KEY_THEMED, true),
            shape = runCatching { IconShape.valueOf(prefs.getString(KEY_SHAPE, "") ?: "") }
                .getOrDefault(IconShape.Cookie),
            columns = prefs.getInt(KEY_COLUMNS, 4),
        )
    )
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    /** true = đóng drawer có animation, false = đóng ngay (khi launcher đang ở nền). */
    private val _homeEvents = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val homeEvents: SharedFlow<Boolean> = _homeEvents.asSharedFlow()

    private var reloadJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            onRemoved(packageName)
            changed(packageName)
        }
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = changed(packageName)
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = changed(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = changed(null)
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = changed(null)
    }

    init {
        // Lắng nghe cài/gỡ/cập nhật app bằng callback hệ thống: không polling, không tốn pin
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        loadApps()
    }

    private fun changed(pkg: String?) {
        if (pkg != null) iconProvider.evictPackage(pkg) else iconProvider.evictAll()
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            delay(250) // gộp nhiều sự kiện liên tiếp
            loadApps()
        }
    }

    private fun loadApps() {
        viewModelScope.launch(Dispatchers.Default) {
            val collator = Collator.getInstance()
            val list = launcherApps.getActivityList(null, user)
                .filter { it.applicationInfo.packageName != context.packageName }
                .map { info ->
                    AppEntry(
                        key = info.componentName.flattenToShortString(),
                        label = info.label?.toString().orEmpty(),
                        packageName = info.applicationInfo.packageName,
                        component = info.componentName,
                        user = user,
                        info = info,
                    )
                }
                .sortedWith { a, b -> collator.compare(a.label, b.label) }
            _apps.value = list
            _loading.value = false
            if (_dockKeys.value == null) setDock(resolveDefaultDock(list))
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveDefaultDock(list: List<AppEntry>): List<String> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        return intents.mapNotNull { intent ->
            var pkg = pm.resolveActivity(intent, 0)?.activityInfo?.packageName
            if (pkg == null || pkg == "android") {
                pkg = pm.queryIntentActivities(intent, 0).firstOrNull()?.activityInfo?.packageName
            }
            list.firstOrNull { it.packageName == pkg }?.key
        }.distinct()
    }

    private fun setDock(keys: List<String>) {
        _dockKeys.value = keys
        prefs.edit { putString(KEY_DOCK, keys.joinToString("\n")) }
    }

    fun toggleDock(app: AppEntry) {
        val cur = _dockKeys.value.orEmpty()
        setDock(
            when {
                app.key in cur -> cur - app.key
                cur.size < MAX_DOCK -> cur + app.key
                else -> cur
            }
        )
    }

    /** Dời app trong dock sang trước (delta = -1) hoặc sau (delta = +1). */
    fun moveInDock(app: AppEntry, delta: Int) {
        val cur = _dockKeys.value.orEmpty().toMutableList()
        val i = cur.indexOf(app.key)
        val j = i + delta
        if (i < 0 || j !in cur.indices) return
        cur.add(j, cur.removeAt(i))
        setDock(cur)
    }

    // ---- Màn hình chính: trang, thư mục, kéo thả ----
    private fun updateHome(transform: (HomeState) -> HomeState?) {
        val next = transform(_home.value)?.normalized() ?: return
        commitHome(next)
    }

    private fun commitHome(next: HomeState) {
        if (next == _home.value) return
        _home.value = next
        prefs.edit { putString(KEY_HOME, next.toJson()) }
    }

    fun setCurrentPage(page: Int) {
        currentPage = page
    }

    fun addPage() = commitHome(_home.value.addPage())

    fun addToHome(app: AppEntry) {
        updateHome { it.addApp(app.key, currentPage) }
        _messages.tryEmit(context.getString(R.string.added_to_home, app.label))
    }

    fun removeFromHome(entryId: String) {
        val e = _home.value.find(entryId) ?: return
        (e.item as? WidgetItem)?.let { widgets.delete(it.appWidgetId) }
        updateHome { it.removeEntry(entryId) }
    }

    fun dropOnHome(entryId: String, page: Int, col: Int, row: Int) = updateHome { s ->
        val e = s.find(entryId) ?: return@updateHome null
        s.drop(e.item, page, col, row)
    }

    fun dockToHome(key: String, page: Int, col: Int, row: Int) {
        val s = _home.value
        if (s.containsApp(key)) return
        val next = s.drop(AppItem(key), page, col, row)?.normalized() ?: return
        commitHome(next)
        setDock(_dockKeys.value.orEmpty() - key)
    }

    fun homeToDock(entryId: String, index: Int) {
        val key = (_home.value.find(entryId)?.item as? AppItem)?.key ?: return
        if (!dockInsert(key, index)) return
        updateHome { it.removeEntry(entryId) }
    }

    /** Chèn/di chuyển app trong dock tới vị trí [index]. false nếu dock đã đầy. */
    fun dockInsert(key: String, index: Int): Boolean {
        val cur = _dockKeys.value.orEmpty().toMutableList()
        val existed = cur.remove(key)
        if (!existed && cur.size >= MAX_DOCK) return false
        cur.add(index.coerceIn(0, cur.size), key)
        setDock(cur)
        return true
    }

    fun removeFromDock(key: String) = setDock(_dockKeys.value.orEmpty() - key)

    fun renameFolder(folderId: String, name: String) = updateHome { it.renameFolder(folderId, name.trim()) }

    fun removeFromFolder(folderId: String, key: String) = updateHome { it.removeFromFolder(folderId, key) }

    // ---- Ẩn app ----
    fun hideApp(app: AppEntry) {
        val keys = _hidden.value + app.key
        _hidden.value = keys
        prefs.edit { putStringSet(KEY_HIDDEN, keys) }
        updateHome { it.removeApp(app.key) }
        removeFromDock(app.key)
    }

    fun unhideApp(key: String) {
        val keys = _hidden.value - key
        _hidden.value = keys
        prefs.edit { putStringSet(KEY_HIDDEN, keys) }
    }

    private fun onRemoved(pkg: String?) {
        if (pkg == null) return
        val onHome = _home.value.pages.flatten().flatMap { e ->
            when (val i = e.item) {
                is AppItem -> listOf(i.key)
                is FolderItem -> i.keys
                else -> emptyList()
            }
        }
        (onHome + _dockKeys.value.orEmpty()).filter { it.startsWith("$pkg/") }.distinct().forEach { key ->
            updateHome { it.removeApp(key) }
            removeFromDock(key)
        }
    }

    // ---- Widget ----
    private class PendingWidget(val id: Int, val info: AppWidgetProviderInfo)

    private var pending: PendingWidget? = null

    fun widgetProviders(): List<AppWidgetProviderInfo> = widgets.providers()

    @Suppress("DEPRECATION")
    fun startAddWidget(activity: Activity, info: AppWidgetProviderInfo) {
        val id = widgets.host.allocateAppWidgetId()
        pending = PendingWidget(id, info)
        if (widgets.manager.bindAppWidgetIdIfAllowed(id, info.provider)) {
            configureOrFinish(activity)
        } else {
            // Hệ thống hỏi người dùng cho phép launcher gắn widget này
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            activity.startActivityForResult(intent, REQ_BIND)
        }
    }

    @Suppress("DEPRECATION")
    private fun configureOrFinish(activity: Activity) {
        val p = pending ?: return
        if (p.info.configure != null) {
            widgets.host.startAppWidgetConfigureActivityForResult(activity, p.id, 0, REQ_CONFIGURE, null)
        } else {
            finishAddWidget()
        }
    }

    fun onActivityResult(activity: Activity, requestCode: Int, resultCode: Int) {
        when (requestCode) {
            REQ_BIND -> if (resultCode == Activity.RESULT_OK) configureOrFinish(activity) else cancelPending()
            REQ_CONFIGURE -> if (resultCode == Activity.RESULT_OK) finishAddWidget() else cancelPending()
        }
    }

    private fun cancelPending() {
        pending?.let { widgets.delete(it.id) }
        pending = null
    }

    private fun finishAddWidget() {
        val p = pending ?: return
        pending = null
        val d = context.resources.displayMetrics.density
        // Công thức ô lưới chuẩn của launcher: (kích thước dp + 30) / 70
        val sx = (((p.info.minWidth / d) + 30f) / 70f).toInt().coerceIn(1, GRID_COLS)
        val sy = (((p.info.minHeight / d) + 30f) / 70f).toInt().coerceIn(1, GRID_ROWS)
        updateHome { it.addWidget(p.id, sx, sy, currentPage) }
    }

    // ---- Settings ----
    fun setThemedIcons(v: Boolean) {
        _settings.value = _settings.value.copy(themedIcons = v)
        prefs.edit { putBoolean(KEY_THEMED, v) }
    }

    fun setShape(shape: IconShape) {
        _settings.value = _settings.value.copy(shape = shape)
        prefs.edit { putString(KEY_SHAPE, shape.name) }
    }

    fun setColumns(n: Int) {
        _settings.value = _settings.value.copy(columns = n)
        prefs.edit { putInt(KEY_COLUMNS, n) }
    }

    // ---- Actions ----
    fun launch(app: AppEntry, bounds: Rect?, options: Bundle?) {
        runCatching { launcherApps.startMainActivity(app.component, app.user, bounds, options) }.onFailure {
            _messages.tryEmit(context.getString(R.string.couldnt_open, app.label))
            loadApps() // app có thể vừa bị gỡ → làm mới danh sách
        }
    }

    fun openAppInfo(app: AppEntry) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
    }

    fun uninstall(app: AppEntry) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** App shortcuts (chỉ truy cập được khi app là launcher mặc định). */
    suspend fun shortcuts(app: AppEntry): List<ShortcutInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val q = LauncherApps.ShortcutQuery()
                .setPackage(app.packageName)
                .setActivity(app.component)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            launcherApps.getShortcuts(q, app.user)?.filter { it.isEnabled }?.take(4).orEmpty()
        }.getOrDefault(emptyList())
    }

    fun startShortcut(s: ShortcutInfo) {
        runCatching { launcherApps.startShortcut(s.`package`, s.id, null, null, s.userHandle) }
    }

    fun onHomePressed(animated: Boolean) {
        _homeEvents.tryEmit(animated)
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(callback)
    }

    private companion object {
        const val KEY_DOCK = "dock"
        const val KEY_THEMED = "themed"
        const val KEY_SHAPE = "shape"
        const val KEY_COLUMNS = "columns"
        const val KEY_HOME = "home"
        const val KEY_HIDDEN = "hidden"
        const val REQ_BIND = 7001
        const val REQ_CONFIGURE = 7002
        const val MAX_DOCK = 5
    }
}
