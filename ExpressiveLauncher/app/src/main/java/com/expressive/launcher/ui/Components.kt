package com.expressive.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.text.format.DateFormat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import android.provider.Settings
import com.expressive.launcher.R
import androidx.lifecycle.compose.LifecycleStartEffect
import com.expressive.launcher.data.AppEntry
import com.expressive.launcher.icons.LocalIconProvider
import com.expressive.launcher.icons.LocalIconStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val IconSizeDp = 56
const val MaxDock = 5

/** true khi người dùng tắt hoạt ảnh hệ thống (Remove animations / Animator duration scale = 0). */
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var reduce by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        reduce = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    return reduce
}

@Stable
class AppActions(
    val launch: (AppEntry, Rect?) -> Unit,
    val toggleDock: (AppEntry) -> Unit,
    val moveInDock: (AppEntry, Int) -> Unit,
    val hide: (AppEntry) -> Unit,
    val appInfo: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
    val shortcuts: suspend (AppEntry) -> List<ShortcutInfo>,
    val startShortcut: (ShortcutInfo) -> Unit,
) {
    /** Bản sao với hành động mở app khác (vd. đóng hộp thoại thư mục trước khi mở). */
    fun withLaunch(newLaunch: (AppEntry, Rect?) -> Unit) =
        AppActions(newLaunch, toggleDock, moveInDock, hide, appInfo, uninstall, shortcuts, startShortcut)
}

private class BoundsHolder {
    var coords: LayoutCoordinates? = null
    fun bounds(): Rect? {
        val c = coords ?: return null
        if (!c.isAttached) return null
        val b = c.boundsInWindow()
        return Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
    }
}

/** Icon app: bitmap render sẵn + cache, nạp bất đồng bộ ngoài main thread. Tên truy cập do ô (tile) cung cấp. */
@Composable
fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val provider = LocalIconProvider.current
    val style = LocalIconStyle.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    var bitmap by remember(app.key, style, px) { mutableStateOf(provider.peek(app, style, px)) }
    LaunchedEffect(app.key, style, px) {
        if (bitmap == null) bitmap = provider.load(app, style, px)
    }
    Box(modifier.size(size)) {
        bitmap?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppEntry,
    showLabel: Boolean,
    inDock: Boolean,
    dockFull: Boolean,
    actions: AppActions,
    modifier: Modifier = Modifier,
    dockIndex: Int = -1,
    dockCount: Int = 0,
    iconSize: Dp = IconSizeDp.dp,
    drag: TileDrag? = null,
    extraMenu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val reduceMotion = LocalReduceMotion.current
    val colors = MaterialTheme.colorScheme

    // Thao tác lặp lại rất thường xuyên → spring nhẹ, nhanh. Spring mạnh dành cho drawer.
    val scale = animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.92f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tilePress",
    )
    // State layer chuẩn M3: giữ nguyên nghĩa của trạng thái cả khi tắt chuyển động
    val stateLayer = when {
        pressed -> colors.onSurface.copy(alpha = 0.10f)
        hovered -> colors.onSurface.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    val holder = remember { BoundsHolder() }
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val bigFont = LocalDensity.current.fontScale > 1.3f

    val addLabel = stringResource(R.string.add_to_dock)
    val removeLabel = stringResource(R.string.remove_from_dock)
    val fullLabel = stringResource(R.string.dock_full, MaxDock)
    val infoLabel = stringResource(R.string.app_info)
    val hideLabel = stringResource(R.string.hide_app)
    val uninstallLabel = stringResource(R.string.uninstall)
    val dockLabel = if (inDock) removeLabel else addLabel
    val earlierLabel = stringResource(R.string.move_earlier)
    val laterLabel = stringResource(R.string.move_later)
    val canMoveEarlier = inDock && dockIndex > 0
    val canMoveLater = inDock && dockIndex in 0 until dockCount - 1
    val openLabel = stringResource(R.string.open)
    val moreLabel = stringResource(R.string.more_options)

    // Ô ở home/dock: nhấn giữ = nhấc lên để kéo (nhả đứng yên = mở menu). Ô ở drawer/thư mục: nhấn giữ = menu.
    val clickable = if (drag == null) {
        Modifier.combinedClickable(
            interactionSource = interaction, indication = null, role = Role.Button,
            onClickLabel = openLabel, onLongClickLabel = moreLabel,
            onClick = { actions.launch(app, holder.bounds()) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        )
    } else {
        Modifier.combinedClickable(
            interactionSource = interaction, indication = null, role = Role.Button,
            onClickLabel = openLabel,
            onClick = { actions.launch(app, holder.bounds()) },
        )
    }
    val dragModifier = if (drag != null) {
        Modifier.longPressDrag(
            coords = { holder.coords },
            onStart = { pos ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                drag.controller.start(drag.payload, pos)
            },
            onDelta = { drag.controller.moveBy(it) },
            onEnd = { moved ->
                if (moved) {
                    drag.controller.drop()
                } else {
                    drag.controller.cancel()
                    menuOpen = true
                }
            },
        )
    } else Modifier

    Box(
        modifier
            .semantics(mergeDescendants = true) {
                // Icon không có nhãn chữ (dock, home) → cần tên truy cập
                if (!showLabel) contentDescription = app.label
                // Menu nhấn giữ + sắp xếp phải dùng được bằng TalkBack / switch access
                customActions = listOf(
                    CustomAccessibilityAction(dockLabel) {
                        if (inDock || !dockFull) { actions.toggleDock(app); true } else false
                    },
                    CustomAccessibilityAction(earlierLabel) { if (canMoveEarlier) { actions.moveInDock(app, -1); true } else false },
                    CustomAccessibilityAction(laterLabel) { if (canMoveLater) { actions.moveInDock(app, 1); true } else false },
                    CustomAccessibilityAction(hideLabel) { actions.hide(app); true },
                    CustomAccessibilityAction(infoLabel) { actions.appInfo(app); true },
                    CustomAccessibilityAction(uninstallLabel) { actions.uninstall(app); true },
                )
            }
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                // Mục đang bị kéo: ẩn bản gốc (bản "nhấc lên" vẽ ở lớp phủ)
                alpha = if (drag != null && drag.controller.active?.id == drag.payload.id) 0f else 1f
            }
            .background(stateLayer, MaterialTheme.shapes.large)
            .then(
                if (focused) Modifier.border(3.dp, colors.primary, MaterialTheme.shapes.large) else Modifier
            )
            .onGloballyPositioned { holder.coords = it }
            .hoverable(interaction)
            .then(clickable)
            .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
        ) {
            AppIcon(app, iconSize)
            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    maxLines = if (bigFont) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            val shortcuts by produceState(emptyList<ShortcutInfo>(), app.key) {
                value = actions.shortcuts(app)
            }
            shortcuts.forEach { sc ->
                DropdownMenuItem(
                    text = { Text(sc.shortLabel?.toString().orEmpty()) },
                    onClick = { menuOpen = false; actions.startShortcut(sc) },
                )
            }
            if (shortcuts.isNotEmpty()) HorizontalDivider()
            extraMenu?.invoke(this, { menuOpen = false })
            DropdownMenuItem(
                text = { Text(if (!inDock && dockFull) fullLabel else dockLabel) },
                leadingIcon = { Icon(if (inDock) Icons.Rounded.Close else Icons.Rounded.Home, null) },
                enabled = inDock || !dockFull,
                onClick = { menuOpen = false; actions.toggleDock(app) },
            )
            if (canMoveEarlier) {
                DropdownMenuItem(
                    text = { Text(earlierLabel) },
                    onClick = { menuOpen = false; actions.moveInDock(app, -1) },
                )
            }
            if (canMoveLater) {
                DropdownMenuItem(
                    text = { Text(laterLabel) },
                    onClick = { menuOpen = false; actions.moveInDock(app, 1) },
                )
            }
            DropdownMenuItem(
                text = { Text(hideLabel) },
                onClick = { menuOpen = false; actions.hide(app) },
            )
            DropdownMenuItem(
                text = { Text(infoLabel) },
                leadingIcon = { Icon(Icons.Rounded.Info, null) },
                onClick = { menuOpen = false; actions.appInfo(app) },
            )
            HorizontalDivider()
            // Hành động phá huỷ: tách riêng + màu error (hệ thống còn hỏi xác nhận lần nữa)
            DropdownMenuItem(
                text = { Text(uninstallLabel, color = colors.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = colors.error) },
                onClick = { menuOpen = false; actions.uninstall(app) },
            )
        }
    }
}

@Composable
fun Dock(
    apps: List<AppEntry>,
    actions: AppActions,
    drag: DragController,
    onBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Container đặc (opaque) để tương phản không phụ thuộc hình nền
    Surface(
        modifier = modifier.fillMaxWidth().onGloballyPositioned { onBounds(it.boundsInWindow()) },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        if (apps.isEmpty()) {
            Text(
                stringResource(R.string.dock_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
        } else {
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                apps.forEachIndexed { index, app ->
                    key(app.key) {
                        AppTile(
                            app = app, showLabel = false, inDock = true, dockFull = apps.size >= MaxDock,
                            actions = actions, modifier = Modifier.weight(1f),
                            dockIndex = index, dockCount = apps.size,
                            drag = TileDrag(DragPayload.DockApp(app), drag),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeSearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.search_apps),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Đồng hồ cập nhật bằng broadcast TIME_TICK (mỗi phút), chỉ đăng ký khi launcher hiển thị. */
@Composable
private fun rememberTickingTime(): State<Long> {
    val context = LocalContext.current
    val state = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleStartEffect(Unit) {
        state.longValue = System.currentTimeMillis()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                state.longValue = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

/** Một khoảnh khắc "expressive" có chủ đích: giờ lớn, đậm, tương phản cao. */
@Composable
fun GlanceCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by rememberTickingTime()
    val is24 = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    val minute = now / 60_000L
    val time = remember(minute, is24) {
        SimpleDateFormat(if (is24) "HH:mm" else "h:mm", locale).format(Date(now))
    }
    val date = remember(minute) {
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale).format(Date(now))
    }
    // Chữ hiển thị cỡ lớn: vẫn co giãn theo cài đặt hệ thống nhưng tối đa 130% để không bị cắt
    val fontScale = LocalDensity.current.fontScale
    val timeSp = (72f * minOf(fontScale, 1.3f) / fontScale).sp
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp)) {
            Text(
                time,
                fontSize = timeSp,
                lineHeight = timeSp * 1.05f,
                maxLines = 1,
                softWrap = false,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-2).sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                date,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
