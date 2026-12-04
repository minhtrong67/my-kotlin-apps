package com.expressive.launcher.icons

import android.content.ComponentCallbacks2
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.expressive.launcher.data.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class IconStyle(
    val themed: Boolean,
    val shape: IconShape,
    val container: Int,
    val content: Int,
)

val LocalIconProvider = staticCompositionLocalOf<IconProvider> { error("IconProvider not provided") }
val LocalIconStyle = staticCompositionLocalOf<IconStyle> { error("IconStyle not provided") }

/**
 * Vẽ icon một lần vào Bitmap (đã cắt theo hình M3E) rồi cache bằng LruCache.
 * Khi cuộn / hiển thị chỉ cần blit bitmap → rất nhẹ cho CPU/GPU/pin.
 */
class IconProvider {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 12L).toInt().coerceIn(4 shl 20, 24 shl 20)

    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private fun cacheKey(app: AppEntry, style: IconStyle, size: Int) =
        "${app.key}|${style.themed}|${style.shape.ordinal}|${style.container}|${style.content}|$size"

    fun peek(app: AppEntry, style: IconStyle, size: Int): ImageBitmap? =
        cache.get(cacheKey(app, style, size))?.asImageBitmap()

    suspend fun load(app: AppEntry, style: IconStyle, size: Int): ImageBitmap? {
        val key = cacheKey(app, style, size)
        cache.get(key)?.let { return it.asImageBitmap() }
        val bmp = withContext(Dispatchers.Default) {
            runCatching { render(app, size, style) }.getOrNull()
        } ?: return null
        cache.put(key, bmp)
        return bmp.asImageBitmap()
    }

    fun evictPackage(pkg: String) {
        cache.snapshot().keys.filter { it.startsWith("$pkg/") }.forEach { cache.remove(it) }
    }

    fun evictAll() = cache.evictAll()

    fun trim(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> cache.trimToSize(maxBytes / 2)
        }
    }

    private fun centered(size: Int, factor: Float): Rect {
        val half = size * factor / 2f
        val c = size / 2f
        return Rect((c - half).toInt(), (c - half).toInt(), (c + half).toInt(), (c + half).toInt())
    }

    private fun render(app: AppEntry, size: Int, style: IconStyle): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val drawable = app.info.getIcon(0) ?: return bitmap
        val canvas = Canvas(bitmap)
        val sizeF = size.toFloat()
        val s = style.shape.contentScale

        val layer = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)

        if (drawable is AdaptiveIconDrawable) {
            val mono = if (style.themed && Build.VERSION.SDK_INT >= 33) drawable.monochrome else null
            if (mono != null) {
                // Icon "themed": glyph đơn sắc trên nền tonal của M3
                canvas.drawColor(style.container)
                mono.colorFilter = PorterDuffColorFilter(style.content, PorterDuff.Mode.SRC_IN)
                mono.setBounds(centered(size, 1.5f * s * 0.85f))
                mono.draw(canvas)
            } else {
                drawable.background?.let { it.bounds = centered(size, 1.5f); it.draw(canvas) }
                drawable.foreground?.let { it.bounds = centered(size, 1.5f * s); it.draw(canvas) }
            }
        } else {
            // Icon cũ (không adaptive): đặt trên nền tonal
            canvas.drawColor(style.container)
            drawable.bounds = centered(size, 0.64f)
            drawable.draw(canvas)
        }

        val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawPath(style.shape.path(sizeF), mask)
        canvas.restoreToCount(layer)
        return bitmap
    }
}
