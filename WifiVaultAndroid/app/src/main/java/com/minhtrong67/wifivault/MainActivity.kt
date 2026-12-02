package com.minhtrong67.wifivault

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.minhtrong67.wifivault.ui.WifiVaultApp

/** AppCompatActivity để dùng được ngôn ngữ riêng của app (AppCompatDelegate.setApplicationLocales) trên mọi phiên bản Android */
class MainActivity : AppCompatActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Splash hệ thống chỉ giữ đến khi đọc xong cài đặt (rất nhanh) để biết đúng màu giao diện;
        // phần chờ đăng nhập do BrandSplash (logo + LoadingIndicator) đảm nhiệm, cùng vị trí logo nên không bị nhảy hình.
        splash.setKeepOnScreenCondition { vm.settings.value == null }
        setContent { WifiVaultApp(vm) }
    }
}
