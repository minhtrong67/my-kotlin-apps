package com.minhtrong67.wifivault.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star

/**
 * Chuyển một [RoundedPolygon] (thư viện graphics-shapes, bản ổn định) thành [Shape] của Compose.
 * Dùng cùng công thức "star + bo góc" mà Material 3 Expressive dùng cho cookie/sunny, nên không phụ thuộc
 * vào các API Expressive (hiện chỉ có ở bản Material3 alpha).
 */
private class PolygonShape(polygon: RoundedPolygon) : Shape {
    private val cubics = polygon.cubics

    // Đa giác nằm trong hình tròn bán kính 1 quanh (0,0) → ánh xạ sang [0, size]
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val sx = size.width / 2f
        val sy = size.height / 2f
        val path = Path()
        if (cubics.isNotEmpty()) {
            path.moveTo((cubics.first().anchor0X + 1f) * sx, (cubics.first().anchor0Y + 1f) * sy)
            cubics.forEach { c ->
                path.cubicTo(
                    (c.control0X + 1f) * sx, (c.control0Y + 1f) * sy,
                    (c.control1X + 1f) * sx, (c.control1Y + 1f) * sy,
                    (c.anchor1X + 1f) * sx, (c.anchor1Y + 1f) * sy,
                )
            }
            path.close()
        }
        return Outline.Generic(path)
    }
}

/** Các hình đặc trưng của Material 3 Expressive, dùng cho huy hiệu icon và hình trang trí */
val CookieShape: Shape by lazy { PolygonShape(RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.5f))) }
val SunnyShape: Shape by lazy { PolygonShape(RoundedPolygon.star(8, innerRadius = 0.8f, rounding = CornerRounding(0.15f))) }
val Cookie12Shape: Shape by lazy { PolygonShape(RoundedPolygon.star(12, innerRadius = 0.8f, rounding = CornerRounding(0.5f))) }
val CloverShape: Shape by lazy { PolygonShape(RoundedPolygon.star(4, innerRadius = 0.4f, rounding = CornerRounding(0.5f))) }
