package com.minhtrong67.streaklogger.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.minhtrong67.streaklogger.ui.theme.BrandCore
import com.minhtrong67.streaklogger.ui.theme.BrandViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Hình học logo giống hệt bản web (src/theme/brand.js), hệ tọa độ 512x512. */
private const val FLAME_DATA = "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4"
private const val FLAME_CORE_DATA = "M12 21.2a3.4 3.4 0 0 1-3.4-3.4c0-1.9 1.7-2.7 2.4-4.7 1 1.5 4.4 2.8 4.4 4.7a3.4 3.4 0 0 1-3.4 3.4z"

/** Khối cookie 12 cánh: bán kính dao động theo cos(12θ). */
private val CookiePath: Path by lazy {
    Path().apply {
        val steps = 360
        for (i in 0 until steps) {
            val t = i.toDouble() / steps * PI * 2
            val r = 236.0 + 15.0 * cos(12 * t)
            val x = (256 + r * cos(t - PI / 2)).toFloat()
            val y = (256 + r * sin(t - PI / 2)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
private val FlamePath: Path by lazy { PathParser().parsePathString(FLAME_DATA).toPath() }
private val FlameCorePath: Path by lazy { PathParser().parsePathString(FLAME_CORE_DATA).toPath() }

/**
 * Logo Streak Logger: cookie 12 cánh (Material 3 Expressive) với ngọn lửa ở giữa.
 * `cookieRotation` (độ) xoay riêng khối cookie, dùng cho hiệu ứng chuyển động ở màn hình đăng nhập và mốc thời gian.
 */
@Composable
fun BrandMark(
    size: Dp,
    modifier: Modifier = Modifier,
    cookieColor: Color = BrandViolet,
    cookieRotation: Float = 0f,
) {
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 512f
        scale(k, k, pivot = Offset.Zero) {
            rotate(cookieRotation, pivot = Offset(256f, 256f)) { drawPath(CookiePath, cookieColor) }
            translate(88f, 86f) {
                scale(14f, 14f, pivot = Offset.Zero) {
                    drawPath(FlamePath, Color.White)
                    drawPath(FlamePath, Color.White, style = Stroke(1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(FlameCorePath, BrandCore)
                }
            }
        }
    }
}
