package com.expressive.launcher.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.expressive.launcher.data.FolderItem
import com.expressive.launcher.data.GRID_COLS
import com.expressive.launcher.data.GRID_ROWS
import com.expressive.launcher.data.HomeState
import com.expressive.launcher.data.AppItem
import com.expressive.launcher.widgets.WidgetController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.expressive.launcher.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expressive.launcher.LauncherViewModel
import com.expressive.launcher.data.AppEntry
import com.expressive.launcher.icons.IconStyle
import com.expressive.launcher.icons.LocalIconProvider
import com.expressive.launcher.icons.LocalIconStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** progress: 0 = đóng, 1 = mở hoàn toàn. Mọi chuyển động dùng spring. */
@Stable
class DrawerState(private val scope: CoroutineScope) {
    val progress = Animatable(0f)
    var heightPx: Float = 1f
    var focusSearch by mutableStateOf(false)

    /** Bật khi người dùng tắt hoạt ảnh hệ thống: chuyển trạng thái tức thì, nghĩa vẫn giữ nguyên. */
    var reduceMotion: Boolean = false

    private fun spec(): AnimationSpec<Float> =
        if (reduceMotion) snap() else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

    fun dragBy(dy: Float) {
        scope.launch { progress.snapTo((progress.value - dy / heightPx).coerceIn(0f, 1f)) }
    }

    fun settle(velocityY: Float) {
        scope.launch {
            val target = when {
                velocityY < -900f -> 1f
                velocityY > 900f -> 0f
                progress.value > 0.5f -> 1f
                else -> 0f
            }
            progress.animateTo(target, spec(), -velocityY / heightPx)
        }
    }

    fun open(focus: Boolean = false) {
        focusSearch = focus
        scope.launch { progress.animateTo(1f, spec()) }
    }

    fun close() {
        scope.launch { progress.animateTo(0f, spec()) }
    }

    fun snapClose() {
        scope.launch { progress.snapTo(0f) }
    }
}

private class DrawerNestedScroll(private val drawer: DrawerState) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y < 0f && drawer.progress.value < 1f) {
            drawer.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            drawer.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (drawer.progress.value < 1f) {
            drawer.settle(available.y)
            return available
        }
        return Velocity.Zero
    }
}

private enum class Sheet { None, Settings, Widgets, Hidden }

private fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun LauncherRoot(vm: LauncherViewModel, onDrawerFullyOpen: (Boolean) -> Unit) {
    val allApps by vm.apps.collectAsStateWithLifecycle()
    val visibleApps by vm.visibleApps.collectAsStateWithLifecycle()
    val dock by vm.dock.collectAsStateWithLifecycle()
    val home by vm.home.collectAsStateWithLifecycle()
    val hidden by vm.hidden.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val drawer = remember { DrawerState(scope) }
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    var sheet by rememberSaveable { mutableStateOf(Sheet.None) }
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }

    val reduceMotion = rememberReduceMotion()
    SideEffect { drawer.reduceMotion = reduceMotion }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val colors = MaterialTheme.colorScheme
    val iconStyle = remember(settings.themedIcons, settings.shape, colors.primaryContainer, colors.onPrimaryContainer) {
        IconStyle(
            themed = settings.themedIcons,
            shape = settings.shape,
            container = colors.primaryContainer.toArgb(),
            content = colors.onPrimaryContainer.toArgb(),
        )
    }

    val actions = remember(vm, view) {
        AppActions(
            launch = { app, r ->
                val opts = r?.let {
                    ActivityOptions.makeScaleUpAnimation(view, it.left, it.top, it.width(), it.height()).toBundle()
                }
                vm.launch(app, r, opts)
            },
            toggleDock = vm::toggleDock,
            moveInDock = vm::moveInDock,
            hide = vm::hideApp,
            appInfo = vm::openAppInfo,
            uninstall = vm::uninstall,
            shortcuts = vm::shortcuts,
            startShortcut = vm::startShortcut,
        )
    }

    val appsByKey = remember(allApps) { allApps.associateBy { it.key } }
    val dockKeys = remember(dock) { dock.map { it.key }.toSet() }
    val homeKeys = remember(home) {
        home.pages.flatten().flatMap { e ->
            when (val i = e.item) {
                is AppItem -> listOf(i.key)
                is FolderItem -> i.keys
                else -> emptyList()
            }
        }.toSet()
    }

    // ---- Trang home + kéo thả ----
    val pagerState = rememberPagerState { home.pages.size }
    LaunchedEffect(pagerState) { snapshotFlow { pagerState.settledPage }.collect { vm.setCurrentPage(it) } }

    val drag = remember { DragController() }
    val targets = remember { DropTargets() }
    SideEffect {
        drag.onDrop = { payload, pos ->
            val app: AppEntry? = when (payload) {
                is DragPayload.HomeApp -> payload.app
                is DragPayload.DockApp -> payload.app
                is DragPayload.HomeFolder -> null
            }
            when {
                targets.remove.contains(pos) -> when (payload) {
                    is DragPayload.HomeApp, is DragPayload.HomeFolder -> vm.removeFromHome(payload.id)
                    is DragPayload.DockApp -> vm.removeFromDock(payload.app.key)
                }
                targets.info.contains(pos) && app != null -> actions.appInfo(app)
                targets.dock.contains(pos) -> {
                    val n = dock.size + (if (payload is DragPayload.HomeApp) 1 else 0)
                    val idx = if (n <= 0) 0 else
                        (((pos.x - targets.dock.left) / targets.dock.width) * n).toInt().coerceIn(0, n - 1)
                    when (payload) {
                        is DragPayload.HomeApp -> vm.homeToDock(payload.entryId, idx)
                        is DragPayload.DockApp -> vm.dockInsert(payload.app.key, idx)
                        is DragPayload.HomeFolder -> Unit
                    }
                }
                targets.grid.contains(pos) -> {
                    val g = targets.grid
                    val col = (((pos.x - g.left) / g.width) * GRID_COLS).toInt().coerceIn(0, GRID_COLS - 1)
                    val row = (((pos.y - g.top) / g.height) * GRID_ROWS).toInt().coerceIn(0, GRID_ROWS - 1)
                    val page = pagerState.currentPage
                    when (payload) {
                        is DragPayload.HomeApp, is DragPayload.HomeFolder -> vm.dropOnHome(payload.id, page, col, row)
                        is DragPayload.DockApp -> vm.dockToHome(payload.app.key, page, col, row)
                    }
                }
            }
        }
    }

    // Kéo sát mép trái/phải giữ ~0,7 giây → sang trang; mép phải của trang cuối → tạo trang mới
    LaunchedEffect(drag) {
        val edge = with(density) { 48.dp.toPx() }
        snapshotFlow {
            if (drag.active == null) 0 else {
                val g = targets.grid
                val x = drag.pointer.x
                when {
                    g == Rect.Zero -> 0
                    x < g.left + edge -> -1
                    x > g.right - edge -> 1
                    else -> 0
                }
            }
        }.distinctUntilChanged().collectLatest { bucket ->
            if (bucket == 0) return@collectLatest
            while (true) {
                delay(700)
                val cur = pagerState.currentPage
                if (bucket < 0) {
                    if (cur > 0) pagerState.animateScrollToPage(cur - 1)
                } else {
                    if (cur == pagerState.pageCount - 1) {
                        if (vm.home.value.pages.last().isEmpty()) continue
                        vm.addPage()
                        delay(150)
                    }
                    pagerState.animateScrollToPage(cur + 1)
                }
            }
        }
    }

    // Chỉ compose drawer khi đang kéo/mở → tiết kiệm bộ nhớ & CPU khi ở màn hình chính
    val drawerVisible by remember { derivedStateOf { drawer.progress.value > 0.001f } }
    val drawerFull by remember { derivedStateOf { drawer.progress.value > 0.6f } }
    LaunchedEffect(drawerFull) { onDrawerFullyOpen(drawerFull) }

    BackHandler(enabled = drawerVisible) { drawer.close() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        drawer.snapClose()
        drag.cancel()
    }
    LaunchedEffect(Unit) {
        vm.homeEvents.collect { animated -> if (animated) drawer.close() else drawer.snapClose() }
    }

    CompositionLocalProvider(
        LocalIconProvider provides vm.iconProvider,
        LocalIconStyle provides iconStyle,
        LocalReduceMotion provides reduceMotion,
    ) {
        Box(Modifier.fillMaxSize().onSizeChanged { drawer.heightPx = it.height.toFloat().coerceAtLeast(1f) }) {
            HomeLayer(
                home = home,
                apps = appsByKey,
                dock = dock,
                dockKeys = dockKeys,
                drawer = drawer,
                drag = drag,
                targets = targets,
                pagerState = pagerState,
                actions = actions,
                widgets = vm.widgets,
                onLongPress = { sheet = Sheet.Settings },
                onOpenFolder = { openFolderId = it },
                onRemoveEntry = vm::removeFromHome,
            )
            if (drawerVisible) {
                AppDrawer(
                    drawer = drawer,
                    apps = visibleApps,
                    dockKeys = dockKeys,
                    homeKeys = homeKeys,
                    columns = settings.columns,
                    loading = loading,
                    actions = actions,
                    onAddToHome = vm::addToHome,
                )
            }
            DragZones(
                drag, targets,
                Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars),
            )
            DragOverlay(drag, appsByKey)
            SnackbarHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, bottom = 176.dp),
            )
        }

        // Thư mục đang mở (tự đóng khi thư mục biến mất, vd. còn < 2 app)
        openFolderId?.let { fid ->
            val folder = home.pages.flatten().map { it.item }.filterIsInstance<FolderItem>()
                .firstOrNull { it.folderId == fid }
            if (folder == null) {
                SideEffect { openFolderId = null }
            } else {
                FolderDialog(
                    folder = folder,
                    apps = appsByKey,
                    dockKeys = dockKeys,
                    actions = actions,
                    onRename = { vm.renameFolder(fid, it) },
                    onRemoveFromFolder = { vm.removeFromFolder(fid, it) },
                    onDismiss = { openFolderId = null },
                )
            }
        }

        when (sheet) {
            Sheet.Settings -> SettingsSheet(
                settings = settings,
                onThemedIcons = vm::setThemedIcons,
                onShape = vm::setShape,
                onColumns = vm::setColumns,
                onWidgets = { sheet = Sheet.Widgets },
                onHiddenApps = { sheet = Sheet.Hidden },
                onWallpaper = {
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), context.getString(R.string.wallpaper))
                        )
                    }
                },
                onDefaultHome = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                },
                onDismiss = { sheet = Sheet.None },
            )
            Sheet.Widgets -> WidgetPickerSheet(
                providers = remember { vm.widgetProviders() },
                onPick = { info ->
                    sheet = Sheet.None
                    context.findActivity()?.let { vm.startAddWidget(it, info) }
                },
                onDismiss = { sheet = Sheet.None },
            )
            Sheet.Hidden -> HiddenAppsSheet(
                hiddenApps = allApps.filter { it.key in hidden },
                onShow = { vm.unhideApp(it.key) },
                onDismiss = { sheet = Sheet.None },
            )
            Sheet.None -> Unit
        }
    }
}

@Composable
private fun HomeLayer(
    home: HomeState,
    apps: Map<String, AppEntry>,
    dock: List<AppEntry>,
    dockKeys: Set<String>,
    drawer: DrawerState,
    drag: DragController,
    targets: DropTargets,
    pagerState: androidx.compose.foundation.pager.PagerState,
    actions: AppActions,
    widgets: WidgetController,
    onLongPress: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveEntry: (String) -> Unit,
) {
    val dragState = rememberDraggableState { drawer.dragBy(it) }
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = drawer.progress.value.coerceIn(0f, 1f)
                alpha = 1f - p
                val k = if (drawer.reduceMotion) 0f else 0.08f
                scaleX = 1f - k * p
                scaleY = 1f - k * p
            }
            .draggable(dragState, Orientation.Vertical, onDragStopped = { drawer.settle(it) })
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val w = Modifier.widthIn(max = rememberWidthClass().homeMaxWidth()).fillMaxWidth()
        GlanceCard(w.padding(top = 24.dp))
        HomePager(
            home = home,
            apps = apps,
            dockKeys = dockKeys,
            pagerState = pagerState,
            drag = drag,
            actions = actions,
            widgets = widgets,
            onEmptyLongPress = onLongPress,
            onOpenFolder = onOpenFolder,
            onRemoveEntry = onRemoveEntry,
            modifier = w.weight(1f).onGloballyPositioned { targets.grid = it.boundsInWindow() },
        )
        PageIndicator(pagerState, Modifier.padding(vertical = 8.dp))
        Dock(
            apps = dock, actions = actions, drag = drag,
            onBounds = { targets.dock = it },
            modifier = w,
        )
        Spacer(Modifier.height(12.dp))
        HomeSearchPill(onClick = { drawer.open(focus = true) }, modifier = w)
    }
}

@Composable
private fun AppDrawer(
    drawer: DrawerState,
    apps: List<AppEntry>,
    dockKeys: Set<String>,
    homeKeys: Set<String>,
    columns: Int,
    loading: Boolean,
    actions: AppActions,
    onAddToHome: (AppEntry) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
            .sortedBy { !it.label.startsWith(q, ignoreCase = true) } // khớp đầu từ lên trước
    }
    val nested = remember(drawer) { DrawerNestedScroll(drawer) }
    val dragState = rememberDraggableState { drawer.dragBy(it) }
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Cửa sổ rộng: số cột tự thích ứng; điện thoại: theo cài đặt
    val widthClass = rememberWidthClass()
    val wide = widthClass != WidthClass.Compact
    val loadingText = stringResource(R.string.loading_apps)
    val cells = if (wide) GridCells.Adaptive(minSize = 96.dp) else GridCells.Fixed(columns)

    LaunchedEffect(Unit) {
        if (drawer.focusSearch) {
            drawer.focusSearch = false
            delay(180)
            runCatching { focusRequester.requestFocus() }
        }
    }
    LaunchedEffect(query) { gridState.scrollToItem(0) }

    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = drawer.progress.value.coerceIn(0f, 1f)
                translationY = (1f - p) * size.height
                val r = 28.dp.toPx() * (1f - p)
                shape = RoundedCornerShape(
                    topStart = CornerSize(r), topEnd = CornerSize(r),
                    bottomEnd = CornerSize(0f), bottomStart = CornerSize(0f),
                )
                clip = true
            }
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .draggable(dragState, Orientation.Vertical, onDragStopped = { drawer.settle(it) })
            .nestedScroll(nested)
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SearchField(
            query = query,
            onQuery = { query = it },
            onSearch = { filtered.firstOrNull()?.let { actions.launch(it, null) } },
            focusRequester = focusRequester,
            modifier = Modifier
                .widthIn(max = widthClass.drawerMaxWidth())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        when {
            // Trạng thái đang tải
            loading && apps.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                CircularProgressIndicator(Modifier.padding(top = 64.dp).semantics { contentDescription = loadingText })
            }
            // Trạng thái rỗng + đường thoát (xoá tìm kiếm)
            filtered.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(top = 48.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (query.isBlank()) stringResource(R.string.no_apps) else stringResource(R.string.no_apps_match, query.trim()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (query.isNotBlank()) {
                    TextButton(onClick = { query = "" }) { Text(stringResource(R.string.clear_search)) }
                }
            }
            else -> LazyVerticalGrid(
                columns = cells,
                state = gridState,
                modifier = Modifier.widthIn(max = widthClass.drawerMaxWidth()).fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = navBottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.key }, contentType = { "app" }) { app ->
                    AppTile(
                        app = app,
                        showLabel = true,
                        inDock = app.key in dockKeys,
                        dockFull = dockKeys.size >= MaxDock,
                        actions = actions,
                        modifier = Modifier.fillMaxWidth(),
                        extraMenu = { dismiss ->
                            if (app.key !in homeKeys) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.add_to_home)) },
                                    onClick = { dismiss(); onAddToHome(app) },
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.search_apps)
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).semantics { contentDescription = label },
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
            }
        }
    }
}
