@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui

import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.rememberLazyListState
import com.minhtrong67.wifivault.ui.screens.BrandSplash
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.AppSettings
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.ui.screens.CategoriesScreen
import com.minhtrong67.wifivault.ui.screens.HomeScreen
import com.minhtrong67.wifivault.ui.screens.LoginScreen
import com.minhtrong67.wifivault.ui.screens.SettingsScreen
import com.minhtrong67.wifivault.ui.screens.StatsScreen
import com.minhtrong67.wifivault.ui.screens.WifiScreen
import com.minhtrong67.wifivault.ui.theme.WifiVaultTheme
import com.minhtrong67.wifivault.ui.theme.resolveDarkTheme

@Composable
fun WifiVaultApp(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings ?: return // splash hệ thống vẫn che trong lúc đọc cài đặt
    WifiVaultTheme(s) {
        SystemBarsEffect(resolveDarkTheme(s.themeMode))
        val auth by vm.authState.collectAsStateWithLifecycle()
        var lastUser by remember { mutableStateOf<AuthState.SignedIn?>(null) }
        (auth as? AuthState.SignedIn)?.let { lastUser = it }

        // Splash thương hiệu hiện tối thiểu một khoảng ngắn → không bị chớp rồi biến mất khi đăng nhập xong quá nhanh
        // rememberSaveable: đổi ngôn ngữ / xoay màn hình (activity dựng lại) không hiện lại splash
        var splashDone by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) { if (!splashDone) { delay(800); splashDone = true } }
        val phase = when {
            auth is AuthState.Loading || !splashDone -> 0
            auth is AuthState.SignedOut -> 1
            else -> 2
        }

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
                label = "auth",
            ) { p ->
                when (p) {
                    0 -> BrandSplash()
                    1 -> LoginScreen(events = vm.events, onSignIn = { vm.signIn(it) })
                    else -> lastUser?.let { MainScaffold(vm, it, s) }
                }
            }
        }
    }
}

/** Thanh trạng thái + thanh điều hướng trong suốt (edge-to-edge), biểu tượng đổi màu theo giao diện */
@Composable
private fun SystemBarsEffect(dark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(dark) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(AColor.argb(0xE6, 0xFF, 0xFF, 0xFF), AColor.argb(0x80, 0x1B, 0x1B, 0x1B)) { dark },
        )
        onDispose { }
    }
}

private class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector)

private val Tabs = listOf(
    Tab("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    Tab("wifi", R.string.nav_wifi, Icons.Outlined.Wifi, Icons.Filled.Wifi),
    Tab("categories", R.string.nav_categories, Icons.Outlined.Sell, Icons.Filled.Sell),
    Tab("stats", R.string.nav_stats, Icons.Outlined.BarChart, Icons.Filled.BarChart),
    Tab("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings),
)

@Composable
private fun MainScaffold(vm: AppViewModel, user: AuthState.SignedIn, settings: AppSettings) {
    val vault by vm.vault.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Chỉ lấy trang khởi động một lần: đổi cài đặt "Trang khởi động" không được đẩy người dùng ra khỏi màn Cài đặt
    val startPage = remember { Tabs.indexOfFirst { it.route == settings.startPage.route }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = startPage) { Tabs.size }
    // Trạng thái cuộn của từng tab nằm ở đây nên vẫn được giữ khi trang bị giải phóng (không phải dựng cả 5 trang lúc mở app)
    val wifiList = rememberLazyListState()
    val catList = rememberLazyListState()
    val statsList = rememberLazyListState()
    val settingsList = rememberLazyListState()
    fun go(page: Int) { scope.launch { pager.animateScrollToPage(page) } }

    LaunchedEffect(Unit) {
        vm.events.collect { m ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // Thanh điều hướng Expressive (hình viên thuốc, chuyển động lò xo)
            ShortNavigationBar {
                Tabs.forEachIndexed { i, t ->
                    val selected = pager.currentPage == i
                    ShortNavigationBarItem(
                        selected = selected,
                        onClick = { if (!selected) go(i) },
                        icon = { Icon(if (selected) t.selectedIcon else t.icon, null) },
                        label = { Text(stringResource(t.label)) },
                    )
                }
            }
        },
    ) { pad ->
        // Vuốt ngang để chuyển màn hình; chỉ dựng trang hiện tại + trang kế bên (nhẹ hơn nhiều lúc khởi động)
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize().padding(bottom = pad.calculateBottomPadding()),
            beyondViewportPageCount = 1,
            key = { Tabs[it].route },
        ) { page ->
            when (Tabs[page].route) {
                "home" -> HomeScreen(
                    user = user, vault = vault,
                    onSeeAll = { go(1) },
                    onOpenWifi = { name -> vm.updateFilters { it.copy(query = name, category = "") }; go(1) },
                )
                "wifi" -> WifiScreen(vm, vault, filters, wifiList)
                "categories" -> CategoriesScreen(vm, vault, catList)
                "stats" -> StatsScreen(vm, vault, statsList)
                else -> SettingsScreen(vm, user, settings, vault, settingsList)
            }
        }
    }
}
