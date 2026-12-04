package com.expressive.launcher.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates

/**
 * Nhấn giữ rồi kéo. Sau khi nhấn giữ đủ lâu, modifier này "chiếm" luồng cảm ứng (consume) để cha (pager, cuộn…) không can thiệp.
 * - onStart: vị trí bắt đầu theo toạ độ cửa sổ.
 * - onDelta: độ dịch chuyển của ngón tay (độc lập với việc pager đang cuộn).
 * - onEnd(moved): nhả tay; moved = false nghĩa là nhấn giữ đứng yên (dùng để mở menu).
 * Đặt modifier này SAU clickable để nó nhận sự kiện trước và huỷ click khi đã nhấn giữ.
 */
@Composable
fun Modifier.longPressDrag(
    coords: () -> LayoutCoordinates?,
    onStart: (Offset) -> Unit,
    onDelta: (Offset) -> Unit,
    onEnd: (moved: Boolean) -> Unit,
): Modifier {
    val coordsNow by rememberUpdatedState(coords)
    val start by rememberUpdatedState(onStart)
    val delta by rememberUpdatedState(onDelta)
    val end by rememberUpdatedState(onEnd)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            var lastLocal = down.position
            // null = hết thời gian chờ = đã nhấn giữ; true = nhả/di chuyển/bị chiếm trước khi đủ lâu
            val aborted = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!ch.pressed || ch.isConsumed) return@withTimeoutOrNull true
                    lastLocal = ch.position
                    if ((ch.position - down.position).getDistance() > slop) return@withTimeoutOrNull true
                }
                @Suppress("UNREACHABLE_CODE")
                false
            }
            if (aborted != null) return@awaitEachGesture

            val c = coordsNow()
            val startWindow = c?.takeIf { it.isAttached }?.localToWindow(lastLocal) ?: lastLocal
            start(startWindow)
            var moved = false
            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                ch.consume()
                if (!ch.pressed) break
                val d = ch.positionChange()
                if (d != Offset.Zero) {
                    moved = true
                    delta(d)
                }
            }
            end(moved)
        }
    }
}
