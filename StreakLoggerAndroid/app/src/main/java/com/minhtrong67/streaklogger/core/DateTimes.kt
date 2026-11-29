package com.minhtrong67.streaklogger.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period as DatePeriod
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Các hàm ngày giờ dùng chung. Quy ước hiển thị giống bản web: dd/MM/yyyy và giờ 24h. */
object DateTimes {

    private fun pad(n: Int) = n.toString().padStart(2, '0')

    /** Định dạng ISO dùng khi lưu `start_at` (khớp `Date#toISOString()` của JavaScript: luôn có mili giây và hậu tố Z). */
    private val ISO_MILLIS: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    fun toIsoString(instant: Instant): String = ISO_MILLIS.format(instant)

    /** Đọc chuỗi ISO (có hoặc không có mili giây). Trả về null nếu sai định dạng. */
    fun parseIso(value: String?): Instant? =
        try { if (value.isNullOrBlank()) null else Instant.parse(value.trim()) } catch (_: Exception) { null }

    fun weekdayLong(day: DayOfWeek, locale: Locale): String =
        day.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    fun weekdayShort(day: DayOfWeek, locale: Locale): String =
        day.getDisplayName(TextStyle.SHORT, locale).replaceFirstChar { it.titlecase(locale) }

    /** "Thứ Bảy, 18/07/2026, 14:30" (hoặc "Saturday, ..."). */
    fun formatFullDateTime(instant: Instant, zone: ZoneId, locale: Locale): String {
        val d = LocalDateTime.ofInstant(instant, zone)
        return "${weekdayLong(d.dayOfWeek, locale)}, ${pad(d.dayOfMonth)}/${pad(d.monthValue)}/${d.year}, ${pad(d.hour)}:${pad(d.minute)}"
    }

    /** "Thứ Bảy, 18/07/2026" cho tiêu đề nhóm trong nhật ký. */
    fun formatWeekdayDate(date: LocalDate, locale: Locale): String =
        "${weekdayLong(date.dayOfWeek, locale)}, ${pad(date.dayOfMonth)}/${pad(date.monthValue)}/${date.year}"

    /** "18/07/2026" từ chuỗi yyyy-MM-dd. Chuỗi sai định dạng được trả nguyên. */
    fun formatDateOnly(isoDate: String): String {
        val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(isoDate) ?: return isoDate
        val (y, mo, d) = m.destructured
        return "$d/$mo/$y"
    }

    fun parseLocalDate(isoDate: String): LocalDate? =
        if (Validation.isValidDate(isoDate)) LocalDate.parse(isoDate) else null

    /** Chênh lệch giữa hai thời điểm theo lịch (năm, tháng, ngày, giờ, phút, giây). Luôn không âm. */
    data class ElapsedParts(
        val years: Int,
        val months: Int,
        val days: Int,
        val hours: Int,
        val minutes: Int,
        val seconds: Int,
        val totalDays: Long,
        val isFuture: Boolean,
    )

    fun computeElapsedParts(target: Instant, now: Instant, zone: ZoneId): ElapsedParts {
        val isFuture = target.isAfter(now)
        val startInstant = if (isFuture) now else target
        val endInstant = if (isFuture) target else now
        val start = LocalDateTime.ofInstant(startInstant, zone)
        val end = LocalDateTime.ofInstant(endInstant, zone)

        // Dùng Period của java.time để mượn tháng/ngày đúng lịch, kể cả cuối tháng (ví dụ 31/01 -> 01/03).
        var endDate = end.toLocalDate()
        var timeDiff = Duration.between(start.toLocalTime(), end.toLocalTime())
        if (timeDiff.isNegative) {
            endDate = endDate.minusDays(1)
            timeDiff = timeDiff.plusDays(1)
        }
        val period = DatePeriod.between(start.toLocalDate(), endDate)
        val totalDays = Duration.between(startInstant, endInstant).toDays()
        return ElapsedParts(
            years = period.years,
            months = period.months,
            days = period.days,
            hours = timeDiff.toHours().toInt(),
            minutes = (timeDiff.toMinutes() % 60).toInt(),
            seconds = (timeDiff.seconds % 60).toInt(),
            totalDays = totalDays,
            isFuture = isFuture,
        )
    }

    /** Nhãn đơn vị đã được địa phương hóa. */
    data class ElapsedLabels(val years: String, val months: String, val days: String, val hours: String, val minutes: String)

    /** "2 năm 3 tháng 10 ngày 05 giờ 12 phút". Năm và tháng chỉ hiện khi lớn hơn 0. */
    fun formatElapsed(parts: ElapsedParts, labels: ElapsedLabels): String {
        val segments = ArrayList<String>()
        if (parts.years > 0) segments += "${parts.years} ${labels.years}"
        if (parts.months > 0) segments += "${parts.months} ${labels.months}"
        segments += "${parts.days} ${labels.days}"
        segments += "${pad(parts.hours)} ${labels.hours}"
        segments += "${pad(parts.minutes)} ${labels.minutes}"
        return segments.joinToString(" ")
    }

    fun getPeriodOfDay(time: String?): Period {
        if (time.isNullOrEmpty()) return Period.EVENING
        val hh = time.take(2).toIntOrNull() ?: return Period.EVENING
        return when {
            hh in 5..10 -> Period.MORNING
            hh in 11..13 -> Period.NOON
            hh in 14..17 -> Period.AFTERNOON
            else -> Period.EVENING
        }
    }

    fun dateKey(date: LocalDate): String = "${date.year}-${pad(date.monthValue)}-${pad(date.dayOfMonth)}"

    /** Hậu tố tên tệp xuất, ví dụ 20261128-1530. */
    fun timestampSuffix(now: LocalDateTime): String =
        "${now.year}${pad(now.monthValue)}${pad(now.dayOfMonth)}-${pad(now.hour)}${pad(now.minute)}"
}
