package com.minhtrong67.streaklogger

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.ui.AppRoot
import com.minhtrong67.streaklogger.ui.AppViewModelFactory
import com.minhtrong67.streaklogger.ui.AuthState
import com.minhtrong67.streaklogger.ui.SessionViewModel
import com.minhtrong67.streaklogger.ui.SettingsViewModel
import com.minhtrong67.streaklogger.ui.theme.StreakLoggerTheme

/** AppCompatActivity (không phải ComponentActivity) để đổi ngôn ngữ từng ứng dụng hoạt động trên cả Android 8 đến 12. */
class MainActivity : AppCompatActivity() {
    private val settingsVm: SettingsViewModel by viewModels { AppViewModelFactory }
    private val sessionVm: SessionViewModel by viewModels { AppViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Giữ màn hình chờ tới khi đọc xong cài đặt và biết trạng thái đăng nhập, tránh nháy sai giao diện.
        splash.setKeepOnScreenCondition { settingsVm.settings.value == null || sessionVm.authState.value is AuthState.Loading }

        setContent {
            val settings by settingsVm.settings.collectAsStateWithLifecycle()
            settings?.let { s -> StreakLoggerTheme(s) { AppRoot(s) } }
        }
    }
}
