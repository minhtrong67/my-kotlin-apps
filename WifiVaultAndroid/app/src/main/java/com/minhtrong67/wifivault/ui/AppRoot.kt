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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
    val s = settings ?: return // splash screen vẫn che trong lúc đọc cài đặt
    WifiVaultTheme(s) {
        SystemBarsEffect(resolveDarkTheme(s.themeMode))
        val auth by vm.authState.collectAsStateWithLifecycle()
        var lastUser by remember { mutableStateOf<AuthState.SignedIn?>(null) }
        (auth as? AuthState.SignedIn)?.let { lastUser = it }
        val phase = when (auth) { AuthState.Loading -> 0; AuthState.SignedOut -> 1; is AuthState.SignedIn -> 2 }

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                label = "auth",
            ) { p ->
                when (p) {
                    1 -> LoginScreen(onSignIn = { vm.signIn(it) })
                    2 -> lastUser?.let { MainScaffold(vm, it, s) }
                    else -> Box(Modifier.fillMaxSize())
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
    val nav = rememberNavController()
    // Chỉ lấy trang khởi động một lần: đổi cài đặt "Trang mặc định" không được làm NavHost dựng lại và đẩy người dùng ra khỏi màn Cài đặt
    val startRoute = remember { settings.startPage.route }
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val vault by vm.vault.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.events.collect { m ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
            }
        }
    }

    fun go(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tabs.forEach { t ->
                    val selected = route == t.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { if (!selected) go(t.route) },
                        icon = { Icon(if (selected) t.selectedIcon else t.icon, null) },
                        label = { Text(stringResource(t.label)) },
                    )
                }
            }
        },
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.padding(bottom = pad.calculateBottomPadding()),
            // Chuyển trang kiểu "fade through" của Material: mờ dần rồi hiện trang mới phóng nhẹ lên
            enterTransition = { fadeIn(tween(240, delayMillis = 90)) + scaleIn(tween(240, delayMillis = 90), initialScale = 0.96f) },
            exitTransition = { fadeOut(tween(90)) },
            popEnterTransition = { fadeIn(tween(240, delayMillis = 90)) + scaleIn(tween(240, delayMillis = 90), initialScale = 0.96f) },
            popExitTransition = { fadeOut(tween(90)) },
        ) {
            composable("home") {
                HomeScreen(
                    user = user, vault = vault,
                    onSeeAll = { go("wifi") },
                    onOpenWifi = { name -> vm.updateFilters { it.copy(query = name, category = "") }; go("wifi") },
                )
            }
            composable("wifi") { WifiScreen(vm, vault, filters) }
            composable("categories") { CategoriesScreen(vm, vault) }
            composable("stats") { StatsScreen(vm, vault) }
            composable("settings") { SettingsScreen(vm, user, settings, vault) }
        }
    }
}
