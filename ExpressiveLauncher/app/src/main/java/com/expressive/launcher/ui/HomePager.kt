package com.expressive.launcher.ui

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.expressive.launcher.R
import com.expressive.launcher.data.AppEntry
import com.expressive.launcher.data.AppItem
import com.expressive.launcher.data.FolderItem
import com.expressive.launcher.data.GRID_COLS
import com.expressive.launcher.data.GRID_ROWS
import com.expressive.launcher.data.HomeState
import com.expressive.launcher.data.WidgetItem
import com.expressive.launcher.icons.IconShapeOutline
import com.expressive.launcher.icons.LocalIconStyle
import com.expressive.launcher.widgets.LauncherWidgetHostView
import com.expressive.launcher.widgets.WidgetController

/** Các trang màn hình chính: lưới GRID_COLS × GRID_ROWS, vuốt ngang để đổi trang. */
@Composable
fun HomePager(
    home: HomeState,
    apps: Map<String, AppEntry>,
    dockKeys: Set<String>,
    pagerState: PagerState,
    drag: DragController,
    actions: AppActions,
    widgets: WidgetController,
    onEmptyLongPress: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val emptyLongPress by rememberUpdatedState(onEmptyLongPress)
    HorizontalPager(state = pagerState, modifier = modifier, beyondViewportPageCount = 0) { pageIndex ->
        val entries = home.pages.getOrNull(pageIndex).orEmpty()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cellW = maxWidth / GRID_COLS
            val cellH = maxHeight / GRID_ROWS
            val iconSize = minOf(IconSizeDp.dp, cellW * 0.7f, cellH * 0.7f)

            // Nền: nhấn giữ vùng trống → mở cài đặt (là "anh em" của các mục, không phải cha, nên không tranh cử chỉ)
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(onLongPress = { emptyLongPress() })
                }
            )

            entries.forEach { e ->
                key(e.id) {
                    Box(
                        Modifier
                            .offset(cellW * e.col, cellH * e.row)
                            .size(cellW * e.spanX, cellH * e.spanY),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (val item = e.item) {
                            is AppItem -> {
                                val app = apps[item.key]
                                if (app != null) {
                                    val tileDrag = remember(e.id, app, drag) {
                                        TileDrag(DragPayload.HomeApp(e.id, app), drag)
                                    }
                                    AppTile(
                                        app = app,
                                        showLabel = false,
                                        inDock = item.key in dockKeys,
                                        dockFull = dockKeys.size >= MaxDock,
                                        actions = actions,
                                        modifier = Modifier.fillMaxSize(),
                                        iconSize = iconSize,
                                        drag = tileDrag,
                                        extraMenu = { dismiss ->
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.remove_from_home)) },
                                                onClick = { dismiss(); onRemoveEntry(e.id) },
                                            )
                                        },
                                    )
                                }
                            }
                            is FolderItem -> FolderTile(
                                folder = item,
                                entryId = e.id,
                                apps = apps,
                                iconSize = iconSize,
                                drag = drag,
                                onOpen = { onOpenFolder(item.folderId) },
                                modifier = Modifier.fillMaxSize(),
                            )
                            is WidgetItem -> WidgetTile(
                                appWidgetId = item.appWidgetId,
                                controller = widgets,
                                onRemove = { onRemoveEntry(e.id) },
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Chấm báo trang (chỉ hiện khi có > 1 trang). */
@Composable
fun PageIndicator(pagerState: PagerState, modifier: Modifier = Modifier) {
    val count = pagerState.pageCount
    if (count <= 1) return
    val current = pagerState.currentPage
    val desc = stringResource(R.string.page_of, current + 1, count)
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.semantics { contentDescription = desc },
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .size(if (i == current) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (i == current) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f))
                )
            }
        }
    }
}

/** Biểu tượng thư mục: khung theo hình dạng icon hiện tại + lưới 2×2 icon thu nhỏ. */
@Composable
fun FolderGlyph(keys: List<String>, apps: Map<String, AppEntry>, size: Dp, modifier: Modifier = Modifier) {
    val shape = IconShapeOutline(LocalIconStyle.current.shape)
    val mini = size * 0.3f
    Box(
        modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(size * 0.06f)) {
            for (row in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                    for (col in 0..1) {
                        val a = keys.getOrNull(row * 2 + col)?.let { apps[it] }
                        if (a != null) AppIcon(a, mini) else Spacer(Modifier.size(mini))
                    }
                }
            }
        }
    }
}

@Composable
fun FolderTile(
    folder: FolderItem,
    entryId: String,
    apps: Map<String, AppEntry>,
    iconSize: Dp,
    drag: DragController,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val payload = remember(entryId, folder) { DragPayload.HomeFolder(entryId, folder) }
    val displayName = folder.name.ifBlank { stringResource(R.string.folder) }
    val desc = stringResource(R.string.folder_desc, displayName, folder.keys.size)
    val openLabel = stringResource(R.string.open)

    Box(
        modifier
            .semantics(mergeDescendants = true) { contentDescription = desc }
            .graphicsLayer { alpha = if (drag.active?.id == payload.id) 0f else 1f }
            .onGloballyPositioned { coords = it }
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen)
            .longPressDrag(
                coords = { coords },
                onStart = { pos ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    drag.start(payload, pos)
                },
                onDelta = { drag.moveBy(it) },
                onEnd = { moved -> if (moved) drag.drop() else { drag.cancel(); onOpen() } },
            ),
        contentAlignment = Alignment.Center,
    ) {
        FolderGlyph(folder.keys, apps, iconSize)
    }
}

@Composable
fun WidgetTile(
    appWidgetId: Int,
    controller: WidgetController,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = remember(appWidgetId) { controller.info(appWidgetId) }
    var menuOpen by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    var widthDp by remember { mutableIntStateOf(0) }
    var heightDp by remember { mutableIntStateOf(0) }

    Box(
        modifier
            .clip(MaterialTheme.shapes.large)
            .onSizeChanged {
                widthDp = with(density) { it.width.toDp().value.toInt() }
                heightDp = with(density) { it.height.toDp().value.toInt() }
            }
    ) {
        if (info == null) {
            // Nhà cung cấp widget đã bị gỡ: hiện chỗ giữ + cho phép xoá
            Surface(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(onLongPress = { menuOpen = true })
                },
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.widget_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    controller.host.createView(ctx, appWidgetId, info).also { v ->
                        (v as? LauncherWidgetHostView)?.onLongPress = { menuOpen = true }
                    }
                },
                update = { v ->
                    if (widthDp > 0 && heightDp > 0) {
                        v.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
                    }
                },
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_widget)) },
                onClick = { menuOpen = false; onRemove() },
            )
        }
    }
}
