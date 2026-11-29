package com.minhtrong67.streaklogger.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.android.gms.tasks.Task
import com.minhtrong67.streaklogger.AppContainer
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.StreakLoggerApp
import com.minhtrong67.streaklogger.core.ImportMapper
import com.minhtrong67.streaklogger.core.PostInput
import com.minhtrong67.streaklogger.core.StreakPost
import com.minhtrong67.streaklogger.core.TimeStreak
import com.minhtrong67.streaklogger.core.TimeStreakInput
import com.minhtrong67.streaklogger.data.AppFont
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.Load
import com.minhtrong67.streaklogger.data.SessionUser
import com.minhtrong67.streaklogger.data.SignInResult
import com.minhtrong67.streaklogger.data.StreakRepository
import com.minhtrong67.streaklogger.data.TextSize
import com.minhtrong67.streaklogger.data.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.Instant

enum class MessageKind { SUCCESS, ERROR, WARNING, INFO }

/** Thông báo ngắn (snackbar) gửi từ ViewModel sang giao diện. */
data class UiMessage(val kind: MessageKind, @StringRes val res: Int, val args: List<Any> = emptyList())

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val user: SessionUser) : AuthState
}

sealed interface SignInUi {
    data object Idle : SignInUi
    data object Loading : SignInUi
    data class Error(@StringRes val res: Int, val detail: String? = null) : SignInUi
}

private fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as StreakLoggerApp).container

val AppViewModelFactory = viewModelFactory {
    initializer { SessionViewModel(container()) }
    initializer { DataViewModel(container()) }
    initializer { SettingsViewModel(container()) }
}

class SessionViewModel(private val container: AppContainer) : ViewModel() {
    val authState: StateFlow<AuthState> = container.auth.user
        .map { if (it == null) AuthState.SignedOut else AuthState.SignedIn(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val _signIn = MutableStateFlow<SignInUi>(SignInUi.Idle)
    val signIn: StateFlow<SignInUi> = _signIn.asStateFlow()

    fun signInWithGoogle(activityContext: Context) {
        if (_signIn.value is SignInUi.Loading) return
        _signIn.value = SignInUi.Loading
        viewModelScope.launch {
            _signIn.value = when (val r = container.auth.signInWithGoogle(activityContext)) {
                SignInResult.Success, SignInResult.Cancelled -> SignInUi.Idle
                is SignInResult.Failure -> SignInUi.Error(
                    when (r.reason) {
                        SignInResult.Reason.NETWORK -> R.string.auth_errors_network
                        SignInResult.Reason.NOT_CONFIGURED -> R.string.auth_config_missing_android
                        SignInResult.Reason.NOT_ALLOWED -> R.string.auth_errors_not_allowed
                        SignInResult.Reason.GENERIC -> R.string.auth_errors_generic
                    },
                    r.detail,
                )
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch { container.auth.signOut(context) }
    }
}

/**
 * Dữ liệu của người dùng đang đăng nhập (nhật ký + mốc thời gian), đồng bộ realtime từ Firestore.
 * Một ViewModel dùng chung cho mọi màn hình để Thống kê và Nhật ký cùng nhìn một nguồn dữ liệu.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DataViewModel(private val container: AppContainer) : ViewModel() {

    private val repo: StateFlow<StreakRepository?> = container.auth.user
        .map { it?.uid }
        .distinctUntilChanged()
        .map { uid -> uid?.let { StreakRepository(container.db, it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val posts: StateFlow<Load<List<StreakPost>>> = repo
        .flatMapLatest { it?.observePosts() ?: flowOf(Load.Loading) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Load.Loading)

    val streak: StateFlow<Load<TimeStreak?>> = repo
        .flatMapLatest { it?.observeStreak() ?: flowOf(Load.Loading) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Load.Loading)

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    fun message(kind: MessageKind, @StringRes res: Int, vararg args: Any) {
        _messages.tryEmit(UiMessage(kind, res, args.toList()))
    }

    private val currentPosts get() = (posts.value as? Load.Data<List<StreakPost>>)?.value ?: emptyList()
    private val currentStreak get() = (streak.value as? Load.Data<TimeStreak?>)?.value

    /** Ghi lạc quan: giao diện cập nhật ngay từ bộ nhớ đệm, lỗi từ server (nếu có) sẽ báo sau. */
    private fun write(@StringRes success: Int, block: StreakRepository.() -> Task<Void>) {
        val r = repo.value ?: return
        r.block().addOnFailureListener { message(MessageKind.ERROR, R.string.toast_error) }
        message(MessageKind.SUCCESS, success)
    }

    fun savePost(editingId: String?, input: PostInput) {
        if (editingId == null) write(R.string.toast_saved) { createPost(input) }
        else write(R.string.toast_updated) { updatePost(editingId, input) }
    }

    fun deletePost(id: String) = write(R.string.toast_deleted) { deletePost(id) }

    fun saveStreak(input: TimeStreakInput) {
        val isNew = currentStreak == null
        write(if (isNew) R.string.toast_saved else R.string.toast_updated) { saveStreak(input, isNew) }
    }

    fun resetStreak() = write(R.string.time_streak_reset_done) { resetStreak(Instant.now()) }

    /** Nhập từ danh sách bản ghi đã đọc từ tệp. Dòng lỗi bị bỏ qua và được báo lại. */
    fun importRecords(records: List<Map<String, Any?>>) {
        val r = repo.value ?: return
        val mapped = ImportMapper.mapRecords(records)
        if (mapped.valid.isEmpty()) {
            message(MessageKind.ERROR, if (records.isEmpty()) R.string.csv_import_empty else R.string.csv_import_error)
            return
        }
        _importing.value = true
        viewModelScope.launch {
            try {
                // Khi ngoại tuyến, batch chỉ hoàn tất lúc có mạng lại: giới hạn thời gian chờ rồi báo dữ liệu đã được lưu cục bộ.
                val counts = withTimeout(IMPORT_TIMEOUT_MS) { r.bulkImport(mapped.valid, currentPosts) }
                val total = counts.inserted + counts.updated
                if (mapped.invalid == 0) message(MessageKind.SUCCESS, R.string.csv_import_success, total, counts.updated)
                else message(MessageKind.WARNING, R.string.csv_import_partial, total, mapped.invalid)
            } catch (_: TimeoutCancellationException) {
                message(MessageKind.INFO, R.string.toast_saved)
            } catch (_: Exception) {
                message(MessageKind.ERROR, R.string.csv_import_error)
            } finally {
                _importing.value = false
            }
        }
    }

    fun snapshot(): Pair<List<StreakPost>, TimeStreak?> = currentPosts to currentStreak

    private companion object { const val IMPORT_TIMEOUT_MS = 20_000L }
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    /** null cho tới khi đọc xong cài đặt từ DataStore (màn hình chờ giữ nguyên tới lúc đó để không nháy sai giao diện). */
    val settings: StateFlow<AppSettings?> = container.settings.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(v: ThemeMode) = viewModelScope.launch { container.settings.setThemeMode(v) }
    fun setColorKey(v: String) = viewModelScope.launch { container.settings.setColorKey(v) }
    fun setTextSize(v: TextSize) = viewModelScope.launch { container.settings.setTextSize(v) }
    fun setFont(v: AppFont) = viewModelScope.launch { container.settings.setFont(v) }
    fun resetAppearance() = viewModelScope.launch { container.settings.resetAppearance() }
}
