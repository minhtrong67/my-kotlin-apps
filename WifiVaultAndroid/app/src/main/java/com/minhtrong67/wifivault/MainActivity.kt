package com.minhtrong67.wifivault

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.ui.WifiVaultApp

/** AppCompatActivity để dùng được ngôn ngữ riêng của app (AppCompatDelegate.setApplicationLocales) trên mọi phiên bản Android */
class MainActivity : AppCompatActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Giữ splash đến khi đã đọc xong cài đặt và biết trạng thái đăng nhập → không bị nháy sai màu / sai màn hình
        splash.setKeepOnScreenCondition { vm.settings.value == null || vm.authState.value is AuthState.Loading }
        setContent { WifiVaultApp(vm) }
    }
}
