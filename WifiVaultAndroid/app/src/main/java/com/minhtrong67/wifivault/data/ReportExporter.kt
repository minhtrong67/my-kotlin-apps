package com.minhtrong67.wifivault.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.minhtrong67.wifivault.R
import java.io.OutputStream
import java.text.DateFormat
import java.util.Date

class ReportSlice(val name: String, val count: Int, val argb: Int)

class ReportData(
    val total: Int,
    val categoriesCount: Int,
    val topName: String,
    val topCount: Int,
    val bottomName: String,
    val bottomCount: Int,
    val slices: List<ReportSlice>,
)

/**
 * Xuất báo cáo thống kê PDF/PNG bằng Canvas. Màu cố định (nền sáng) nên báo cáo luôn dễ đọc, dễ in
 * và không phụ thuộc chế độ sáng/tối. Dùng font hệ thống nên tiếng Việt không bị lỗi.
 */
object ReportExporter {
    private const val W = 900f
    private const val PAD = 40f

    private const val SURFACE = 0xFFFAF9FD.toInt()
    private const val ON_SURFACE = 0xFF1B1B1F.toInt()
    private const val ON_VARIANT = 0xFF44474F.toInt()
    private const val CONTAINER_LOW = 0xFFF5F3F7.toInt()
    private const val CONTAINER_HIGH = 0xFFE9E7EC.toInt()
    private const val CONTAINER_HIGHEST = 0xFFE3E2E6.toInt()
    private const val PRIMARY = 0xFF0058BA.toInt()
    private const val PRIMARY_C = 0xFFD8E2FF.toInt()
    private const val ON_PRIMARY_C = 0xFF001A41.toInt()
    private const val SECONDARY_C = 0xFFDDE1FF.toInt()
    private const val ON_SECONDARY_C = 0xFF001452.toInt()
    private const val TERTIARY_C = 0xFFFFD6FE.toInt()
    private const val ON_TERTIARY_C = 0xFF35003F.toInt()

    fun export(context: Context, out: OutputStream, format: FileFormat, data: ReportData) {
        // Đo chiều cao nội dung bằng một lần vẽ thử
        val probe = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val height = draw(Canvas(probe), context, data)
        probe.recycle()
        when (format) {
            FileFormat.PDF -> {
                val pdf = PdfDocument()
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(W.toInt(), height.toInt(), 1).create())
                draw(page.canvas, context, data)
                pdf.finishPage(page)
                pdf.writeTo(out)
                pdf.close()
            }
            FileFormat.PNG -> {
                val scale = 2f // 2x cho ảnh sắc nét
                val bmp = Bitmap.createBitmap((W * scale).toInt(), (height * scale).toInt(), Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.scale(scale, scale)
                draw(canvas, context, data)
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                bmp.recycle()
            }
            else -> error("Unsupported report format $format")
        }
        out.flush()
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private fun text(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; textAlign = align
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }

    private fun ellipsized(s: String, p: TextPaint, width: Float) = TextUtils.ellipsize(s, p, width, TextUtils.TruncateAt.END).toString()

    /** Vẽ báo cáo và trả về chiều cao tổng */
    private fun draw(c: Canvas, ctx: Context, d: ReportData): Float {
        val inner = W - PAD * 2
        // Nền
        val bgHeightProbe = 20000f
        c.drawRect(0f, 0f, W, bgHeightProbe, fill(SURFACE))

        // ---- Header: logo + tiêu đề + ngày
        var y = PAD
        c.drawCircle(PAD + 24f, y + 24f, 24f, fill(PRIMARY))
        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.2f; strokeCap = Paint.Cap.ROUND; color = 0xFFFFFFFF.toInt() }
        for (r in floatArrayOf(14f, 9.5f, 5f)) c.drawArc(RectF(PAD + 24f - r, y + 28f - r, PAD + 24f + r, y + 28f + r), 225f, 90f, false, arc)
        c.drawCircle(PAD + 24f, y + 35f, 3.4f, fill(PRIMARY_C))

        c.drawText(ctx.getString(R.string.app_name), PAD + 64f, y + 22f, text(ON_SURFACE, 26f))
        c.drawText(ctx.getString(R.string.report_title), PAD + 64f, y + 44f, text(ON_VARIANT, 14f))
        val date = DateFormat.getDateInstance(DateFormat.LONG).format(Date())
        c.drawText(ctx.getString(R.string.report_generated, date), W - PAD, y + 26f, text(ON_VARIANT, 13f, align = Paint.Align.RIGHT))
        y += 48f + 28f

        // ---- 4 ô số liệu
        val gap = 14f
        val tileW = (inner - gap * 3) / 4f
        val tiles = listOf(
            Triple(PRIMARY_C to ON_PRIMARY_C, d.total.toString(), ctx.getString(R.string.stats_total)),
            Triple(SECONDARY_C to ON_SECONDARY_C, d.categoriesCount.toString(), ctx.getString(R.string.stats_categories)),
            Triple(TERTIARY_C to ON_TERTIARY_C, d.topName, "${ctx.getString(R.string.stats_top)} · ${d.topCount}"),
            Triple(CONTAINER_HIGHEST to ON_SURFACE, d.bottomName, "${ctx.getString(R.string.stats_bottom)} · ${d.bottomCount}"),
        )
        tiles.forEachIndexed { i, (colors, value, label) ->
            val x = PAD + i * (tileW + gap)
            c.drawRoundRect(RectF(x, y, x + tileW, y + 96f), 24f, 24f, fill(colors.first))
            c.drawText(ellipsized(value, text(colors.second, 26f, true), tileW - 32f), x + 16f, y + 42f, text(colors.second, 26f, true))
            c.drawText(ellipsized(label, text(colors.second, 12f), tileW - 32f), x + 16f, y + 68f, text(colors.second, 12f))
        }
        y += 96f + 20f

        // ---- Thẻ biểu đồ theo danh mục
        val bodyH = maxOf(220f, d.slices.size * 36f)
        val cardH = 24f + 22f + 18f + 22f + bodyH + 24f
        c.drawRoundRect(RectF(PAD, y, W - PAD, y + cardH), 24f, 24f, fill(CONTAINER_LOW))
        c.drawText(ctx.getString(R.string.stats_ratio_title), PAD + 24f, y + 24f + 14f, text(ON_SURFACE, 18f))
        val noteP = text(ON_VARIANT, 12f)
        c.drawText(ellipsized("", noteP, inner - 48f), PAD + 24f, y + 24f + 14f + 22f, noteP)
        val bodyTop = y + 24f + 22f + 18f + 22f

        if (d.total > 0) {
            val cx = PAD + 24f + 100f
            val cy = bodyTop + bodyH / 2f
            val stroke = 34f
            val rad = 70f
            val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; color = CONTAINER_HIGH }
            c.drawCircle(cx, cy, rad, ring)
            var start = -90f
            d.slices.forEach { s ->
                val sweep = 360f * s.count / d.total
                val g = if (d.slices.size > 1) 2f else 0f
                ring.color = s.argb
                c.drawArc(oval, start + g / 2f, maxOf(sweep - g, 0.5f), false, ring)
                start += sweep
            }
            c.drawText(d.total.toString(), cx, cy + 6f, text(ON_SURFACE, 34f, align = Paint.Align.CENTER))
            c.drawText(ctx.getString(R.string.common_wifi_unit), cx, cy + 26f, text(ON_VARIANT, 13f, align = Paint.Align.CENTER))

            // Chú thích
            val lx = PAD + 24f + 200f + 32f
            val lw = W - PAD - 24f - lx
            val nameP = text(ON_SURFACE, 14f)
            d.slices.forEachIndexed { i, s ->
                val ly = bodyTop + (bodyH - d.slices.size * 36f) / 2f + i * 36f + 18f
                c.drawCircle(lx + 6f, ly - 5f, 6f, fill(s.argb))
                c.drawText(ellipsized(s.name, nameP, lw - 110f), lx + 24f, ly, nameP)
                c.drawText(s.count.toString(), lx + lw - 56f, ly, text(ON_SURFACE, 14f, true, Paint.Align.RIGHT))
                c.drawText("${Math.round(s.count * 100f / d.total)}%", lx + lw, ly, text(ON_VARIANT, 14f, align = Paint.Align.RIGHT))
            }
        }
        y += cardH + 28f

        // ---- Footer
        c.drawText(ctx.getString(R.string.report_footer), W / 2f, y + 12f, text(ON_VARIANT, 12f, align = Paint.Align.CENTER))
        y += 12f + PAD
        return y
    }
}
