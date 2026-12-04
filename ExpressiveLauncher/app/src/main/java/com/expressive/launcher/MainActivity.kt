package com.expressive.launcher

import android.app.WallpaperManager
import android.app.WallpaperColors
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import com.expressive.launcher.ui.ExpressiveTheme
import com.expressive.launcher.ui.LauncherRoot

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false

        setContent {
            ExpressiveTheme {
                LauncherRoot(vm = vm, onDrawerFullyOpen = ::applySystemBarIcons)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.widgets.startListening()
    }

    override fun onStop() {
        vm.widgets.stopListening()
        super.onStop()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        vm.onActivityResult(this, requestCode, resultCode)
    }

    override fun onResume() {
        super.onResume()
        applySystemBarIcons(false)
    }

    /**
     * Khi ở màn hình chính: màu icon thanh trạng thái theo hình nền (như Pixel).
     * Khi drawer mở: theo theme sáng/tối của hệ thống.
     */
    private fun applySystemBarIcons(drawerOpen: Boolean) {
        val nightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        var darkIcons = !nightMode
        if (!drawerOpen && Build.VERSION.SDK_INT >= 31) {
            val colors = runCatching {
                WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            if (colors != null) {
                darkIcons = (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = darkIcons
        controller.isAppearanceLightNavigationBars = darkIcons
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomePressed(animated = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        vm.iconProvider.trim(level)
    }
}
