package com.expressive.launcher.icons

import android.graphics.Matrix
import androidx.annotation.StringRes
import com.expressive.launcher.R
import android.graphics.RectF
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/** Các hình dạng icon phong cách Material 3 Expressive. */
enum class IconShape(
    @StringRes val labelRes: Int,
    /** Tỉ lệ co lớp foreground để không bị cắt bởi hình có răng cưa. */
    val contentScale: Float,
    factory: () -> RoundedPolygon,
) {
    Circle(R.string.shape_circle, 1f, { RoundedPolygon.circle(numVertices = 8) }),
    Squircle(R.string.shape_squircle, 1f, {
        RoundedPolygon.rectangle(width = 2f, height = 2f, rounding = CornerRounding(radius = 0.7f))
    }),
    Cookie(R.string.shape_cookie, 0.86f, {
        RoundedPolygon.star(numVerticesPerRadius = 9, innerRadius = 0.8f, rounding = CornerRounding(0.5f))
    }),
    Burst(R.string.shape_burst, 0.84f, {
        RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.78f, rounding = CornerRounding(0.35f))
    });

    private val polygon: RoundedPolygon by lazy(factory)

    /** Path (android.graphics.Path) đã chuẩn hoá vừa khít ô vuông [size] x [size]. */
    fun path(size: Float): android.graphics.Path {
        val b = polygon.calculateBounds()
        val path = polygon.toPath()
        val m = Matrix()
        m.setRectToRect(RectF(b[0], b[1], b[2], b[3]), RectF(0f, 0f, size, size), Matrix.ScaleToFit.CENTER)
        path.transform(m)
        return path
    }
}

/** Dùng để xem trước hình dạng trong phần cài đặt. */
class IconShapeOutline(private val shape: IconShape) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(shape.path(size.width).asComposePath())
}
