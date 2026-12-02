package com.minhtrong67.streaklogger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.SessionUser
import com.minhtrong67.streaklogger.data.connectivityFlow
import com.minhtrong67.streaklogger.ui.components.BrandMark
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.screens.JournalScreen
import com.minhtrong67.streaklogger.ui.screens.LoginScreen
import com.minhtrong67.streaklogger.ui.screens.SettingsScreen
import com.minhtrong67.streaklogger.ui.screens.StatsScreen
import com.minhtrong67.streaklogger.ui.screens.TimeStreakScreen
import com.minhtrong67.streaklogger.ui.theme.StreakTheme

/** Cổng vào: chờ xác định phiên → đăng nhập hoặc vào ứng dụng chính, chuyển cảnh bằng mờ dần. */
@Composable
fun AppRoot(settings: AppSettings) {
    val session: SessionViewModel = viewModel(factory = AppViewModelFactory)
    val auth by session.authState.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(
            targetState = auth,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root",
        ) { state ->
            when (state) {
                AuthState.Loading -> BootScreen()
                AuthState.SignedOut -> LoginScreen(session)
                is AuthState.SignedIn -> MainShell(state.user, settings, session)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BootScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            BrandMark(size = 96.dp)
            LoadingIndicator()
        }
    }
}

private enum class Tab(val short: Int, val icon: Int) {
    STREAK(R.string.nav_short_time_streaks, R.drawable.ic_hourglass),
    JOURNAL(R.string.nav_short_streak_posts, R.drawable.ic_notebook_text),
    STATS(R.string.nav_short_statistics, R.drawable.ic_chart_column),
    SETTINGS(R.string.nav_short_settings, R.drawable.ic_settings),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainShell(user: SessionUser, settings: AppSettings, session: SessionViewModel) {
    val context = LocalContext.current
    val data: DataViewModel = viewModel(factory = AppViewModelFactory)
    val settingsVm: SettingsViewModel = viewModel(factory = AppViewModelFactory)
    // Vuốt ngang để chuyển màn hình; bấm thanh điều hướng cũng cuộn mượt tới trang tương ứng.
    val pagerState = rememberPagerState(initialPage = 0) { Tab.entries.size }
    val scope = rememberCoroutineScope()
    val tabIndex = pagerState.currentPage
    val journalState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    var lastKind by remember { mutableStateOf(MessageKind.INFO) }
    val online by remember { context.connectivityFlow() }.collectAsStateWithLifecycle(initialValue = true)

    // Thông báo từ ViewModel hiện dưới dạng snackbar; thông báo mới thay thế thông báo đang hiện.
    LaunchedEffect(data) {
        data.messages.collect { msg ->
            lastKind = msg.kind
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(context.getString(msg.res, *msg.args.toTypedArray()))
        }
    }
    BackHandler(enabled = tabIndex != 0) { scope.launch { pagerState.animateScrollToPage(0) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            val s = StreakTheme.semantic
            val cs = MaterialTheme.colorScheme
            val (bg, fg) = when (lastKind) {
                MessageKind.SUCCESS -> s.successContainer to s.onSuccessContainer
                MessageKind.ERROR -> cs.errorContainer to cs.onErrorContainer
                MessageKind.WARNING -> s.warningContainer to s.onWarningContainer
                MessageKind.INFO -> cs.inverseSurface to cs.inverseOnSurface
            }
            SnackbarHost(snackbar) { d -> Snackbar(d, shape = MaterialTheme.shapes.large, containerColor = bg, contentColor = fg) }
        },
        bottomBar = {
            Column {
                // Banner ngoại tuyến: dữ liệu vẫn xem và ghi được, sẽ tự đồng bộ khi có mạng lại.
                AnimatedVisibility(!online, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LIcon(R.drawable.ic_wifi_off, size = 18.dp)
                            Text(stringResource(R.string.common_offline), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                ShortNavigationBar {
                    Tab.entries.forEachIndexed { i, t ->
                        ShortNavigationBarItem(
                            selected = tabIndex == i, onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                            icon = { LIcon(t.icon) }, label = { Text(stringResource(t.short), maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()).fillMaxSize(),
            key = { it },
        ) { index ->
            when (Tab.entries[index]) {
                Tab.STREAK -> TimeStreakScreen(data)
                Tab.JOURNAL -> JournalScreen(data, journalState)
                Tab.STATS -> StatsScreen(data)
                Tab.SETTINGS -> SettingsScreen(user, settings, settingsVm, data, onSignOut = { session.signOut(context) })
            }
        }
    }
}
