package com.expressive.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.expressive.launcher.R
import com.expressive.launcher.data.AppEntry
import com.expressive.launcher.data.FolderItem
import kotlin.math.roundToInt

/** Thứ đang được kéo. */
sealed interface DragPayload {
    val id: String

    data class HomeApp(val entryId: String, val app: AppEntry) : DragPayload {
        override val id: String get() = entryId
    }

    data class HomeFolder(val entryId: String, val folder: FolderItem) : DragPayload {
        override val id: String get() = entryId
    }

    data class DockApp(val app: AppEntry) : DragPayload {
        override val id: String get() = "d:${app.key}"
    }
}

/** Trạng thái kéo thả toàn cục. Vị trí ngón tay theo toạ độ cửa sổ. */
@Stable
class DragController {
    var active by mutableStateOf<DragPayload?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set

    var onDrop: (DragPayload, Offset) -> Unit = { _, _ -> }

    fun start(payload: DragPayload, position: Offset) {
        active = payload
        pointer = position
    }

    fun moveBy(delta: Offset) {
        pointer += delta
    }

    fun drop() {
        val payload = active ?: return
        active = null
        onDrop(payload, pointer)
    }

    fun cancel() {
        active = null
    }
}

/** Các vùng thả, theo toạ độ cửa sổ (cập nhật khi layout). */
class DropTargets {
    var grid: Rect = Rect.Zero
    var dock: Rect = Rect.Zero
    var remove: Rect = Rect.Zero
    var info: Rect = Rect.Zero
}

@Stable
class TileDrag(val payload: DragPayload, val controller: DragController)

@Composable
fun DragZones(drag: DragController, targets: DropTargets, modifier: Modifier = Modifier) {
    val payload = drag.active ?: return
    val pointer = drag.pointer
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Zone(
            icon = { Icon(Icons.Rounded.Close, null) },
            label = stringResource(R.string.drop_remove),
            hovered = targets.remove.contains(pointer),
            onBounds = { targets.remove = it },
        )
        if (payload !is DragPayload.HomeFolder) {
            Zone(
                icon = { Icon(Icons.Rounded.Info, null) },
                label = stringResource(R.string.app_info),
                hovered = targets.info.contains(pointer),
                onBounds = { targets.info = it },
            )
        }
    }
}

@Composable
private fun Zone(
    icon: @Composable () -> Unit,
    label: String,
    hovered: Boolean,
    onBounds: (Rect) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.heightIn(min = 56.dp).onGloballyPositioned { onBounds(it.boundsInWindow()) },
        shape = CircleShape,
        color = if (hovered) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (hovered) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Box(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Bản "nhấc lên" của mục đang kéo, bám theo ngón tay. */
@Composable
fun DragOverlay(drag: DragController, apps: Map<String, AppEntry>) {
    val payload = drag.active ?: return
    val density = LocalDensity.current
    val half = with(density) { 32.dp.toPx() }
    val lift = with(density) { 24.dp.toPx() } // đẩy lên để ngón tay không che
    Box(
        Modifier
            .offset { IntOffset((drag.pointer.x - half).roundToInt(), (drag.pointer.y - half - lift).roundToInt()) }
            .size(64.dp)
            .graphicsLayer {
                scaleX = 1.15f
                scaleY = 1.15f
                alpha = 0.95f
            },
        contentAlignment = Alignment.Center,
    ) {
        when (payload) {
            is DragPayload.HomeApp -> AppIcon(payload.app, IconSizeDp.dp)
            is DragPayload.DockApp -> AppIcon(payload.app, IconSizeDp.dp)
            is DragPayload.HomeFolder -> FolderGlyph(payload.folder.keys, apps, IconSizeDp.dp)
        }
    }
}
