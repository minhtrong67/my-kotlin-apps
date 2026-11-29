package com.minhtrong67.streaklogger.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Trường nhập có thể báo lỗi. */
enum class FormField { DURATION, DATE, TIME, DESCRIPTION, TITLE, START, NOTE }

/** Mã lỗi; giao diện ánh xạ sang chuỗi đã dịch. `max` đi kèm lỗi quá dài. */
enum class FieldError {
    DURATION_REQUIRED, DURATION_MAX, DATE_REQUIRED, DATE_INVALID, TIME_REQUIRED, TIME_INVALID,
    DESCRIPTION_MAX, TITLE_REQUIRED, TITLE_MAX, START_REQUIRED, START_INVALID, START_RANGE, NOTE_MAX,
}

data class PostValidation(val values: PostInput, val errors: Map<FormField, FieldError>) {
    val isValid get() = errors.isEmpty()
}

data class StreakValidation(val values: TimeStreakInput?, val errors: Map<FormField, FieldError>) {
    val isValid get() = errors.isEmpty() && values != null
}

/**
 * Kiểm tra và làm sạch dữ liệu trước khi ghi vào Firestore. Cùng quy tắc với bản web và Firestore Rules,
 * nên dữ liệu sai không bao giờ được lưu (dù nhập từ form hay từ tệp).
 */
object Validation {
    const val TITLE_MAX = 100
    const val NOTE_MAX = 500
    const val DURATION_MAX = 100
    const val DESCRIPTION_MAX = 2000

    private val DATE_RE = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val TIME_RE = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")
    private val WHITESPACE = Regex("\\s+")
    private val MANY_BLANK_LINES = Regex("\\n{3,}")

    /** Gộp khoảng trắng liên tiếp thành một và trim (trường một dòng). */
    fun cleanLine(value: String?): String = (value ?: "").replace(WHITESPACE, " ").trim()

    /** Trim từng dòng và cả đoạn, gộp dòng trống thừa (trường nhiều dòng). */
    fun cleanMultiline(value: String?): String =
        (value ?: "").replace("\r\n", "\n").replace('\r', '\n')
            .split('\n').joinToString("\n") { it.trim() }
            .replace(MANY_BLANK_LINES, "\n\n").trim()

    /** Ngày hợp lệ yyyy-MM-dd, đúng lịch (không cho 2026-02-31) và trong khoảng 1900-2100. */
    fun isValidDate(value: String?): Boolean {
        val m = DATE_RE.find(value ?: "") ?: return false
        val y = m.groupValues[1].toInt()
        val mo = m.groupValues[2].toInt()
        val d = m.groupValues[3].toInt()
        if (y < 1900 || y > 2100) return false
        return try { LocalDate.of(y, mo, d); true } catch (_: Exception) { false }
    }

    fun isValidTime(value: String?): Boolean = TIME_RE.matches(value ?: "")

    fun validatePost(duration: String?, postDate: String?, postTime: String?, description: String?): PostValidation {
        val d = cleanLine(duration)
        val date = (postDate ?: "").trim()
        val time = (postTime ?: "").trim().take(5)
        val desc = cleanMultiline(description)
        val errors = LinkedHashMap<FormField, FieldError>()

        if (d.isEmpty()) errors[FormField.DURATION] = FieldError.DURATION_REQUIRED
        else if (d.length > DURATION_MAX) errors[FormField.DURATION] = FieldError.DURATION_MAX

        if (date.isEmpty()) errors[FormField.DATE] = FieldError.DATE_REQUIRED
        else if (!isValidDate(date)) errors[FormField.DATE] = FieldError.DATE_INVALID

        if (time.isEmpty()) errors[FormField.TIME] = FieldError.TIME_REQUIRED
        else if (!isValidTime(time)) errors[FormField.TIME] = FieldError.TIME_INVALID

        if (desc.length > DESCRIPTION_MAX) errors[FormField.DESCRIPTION] = FieldError.DESCRIPTION_MAX

        return PostValidation(PostInput(d, date, time, desc.ifEmpty { null }), errors)
    }

    fun validateTimeStreak(title: String?, startLocal: LocalDateTime?, note: String?, zone: ZoneId): StreakValidation {
        val t = cleanLine(title)
        val n = cleanMultiline(note)
        val errors = LinkedHashMap<FormField, FieldError>()

        if (t.isEmpty()) errors[FormField.TITLE] = FieldError.TITLE_REQUIRED
        else if (t.length > TITLE_MAX) errors[FormField.TITLE] = FieldError.TITLE_MAX

        var startAt: java.time.Instant? = null
        if (startLocal == null) errors[FormField.START] = FieldError.START_REQUIRED
        else if (startLocal.year < 1900 || startLocal.year > 2100) errors[FormField.START] = FieldError.START_RANGE
        else startAt = startLocal.atZone(zone).toInstant()

        if (n.length > NOTE_MAX) errors[FormField.NOTE] = FieldError.NOTE_MAX

        val values = if (startAt != null) TimeStreakInput(t, startAt, n.ifEmpty { null }) else null
        return StreakValidation(values, errors)
    }
}
