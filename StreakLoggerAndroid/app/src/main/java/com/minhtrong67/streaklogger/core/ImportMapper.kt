package com.minhtrong67.streaklogger.core

import java.text.Normalizer

/** Chuyển bản ghi thô (từ CSV hoặc JSON) thành nhật ký hợp lệ. Chấp nhận cả tên cột tiếng Việt lẫn tiếng Anh. */
object ImportMapper {

    data class Result(val valid: List<PostInput>, val invalid: Int)

    private val MARKS = Regex("\\p{Mn}+")

    /** Bỏ dấu, viết thường, chỉ giữ chữ và số để so khớp tên cột linh hoạt. */
    fun normalizeKey(key: String): String =
        Normalizer.normalize(key, Normalizer.Form.NFD).replace(MARKS, "")
            .replace('đ', 'd').replace('Đ', 'd').lowercase().replace(Regex("[^a-z0-9]"), "")

    private val ALIASES = mapOf(
        "date" to setOf("date", "postdate", "ngay"),
        "time" to setOf("time", "posttime", "gio"),
        "duration" to setOf("duration", "thoiluong"),
        "description" to setOf("description", "mota"),
    )

    private fun pick(record: Map<String, Any?>, field: String): Any? {
        val aliases = ALIASES.getValue(field)
        for ((k, v) in record) if (normalizeKey(k) in aliases) return v
        return ""
    }

    private fun pad(n: Int) = n.toString().padStart(2, '0')

    /** Số serial ngày của Excel (25569 là 1970-01-01) sang yyyy-MM-dd. */
    private fun serialToDate(serial: Double): String {
        val d = java.time.LocalDate.ofEpochDay(Math.floor(serial - 25569).toLong())
        return DateTimes.dateKey(d)
    }

    /** Nhận yyyy-MM-dd, d/M/yyyy, d-M-yyyy, d.M.yyyy hoặc số serial Excel. Trả về "" nếu không hiểu. */
    fun normalizeDate(value: Any?): String {
        if (value is Number) return if (value.toDouble() >= 1) serialToDate(value.toDouble()) else ""
        val str = (value?.toString() ?: "").trim()
        Regex("^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})(?:[T\\s].*)?$").find(str)?.let {
            return "${it.groupValues[1]}-${pad(it.groupValues[2].toInt())}-${pad(it.groupValues[3].toInt())}"
        }
        // Quy ước Việt Nam: ngày/tháng/năm.
        Regex("^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{4})$").find(str)?.let {
            return "${it.groupValues[3]}-${pad(it.groupValues[2].toInt())}-${pad(it.groupValues[1].toInt())}"
        }
        return ""
    }

    /** Nhận H:mm, HH:mm:ss, 14h30 hoặc phần thập phân của Excel. Rỗng thì mặc định 00:00, sai định dạng trả null. */
    fun normalizeTime(value: Any?): String? {
        if (value is Number) {
            val v = value.toDouble()
            val minutes = (Math.floor((v - Math.floor(v)) * 1440 + 0.5).toInt()) % 1440
            return "${pad(minutes / 60)}:${pad(minutes % 60)}"
        }
        val str = (value?.toString() ?: "").trim()
        if (str.isEmpty()) return "00:00"
        val m = Regex("^(\\d{1,2})\\s*[:h.]\\s*(\\d{2})(?::\\d{2})?$", RegexOption.IGNORE_CASE).find(str) ?: return null
        return "${pad(m.groupValues[1].toInt())}:${m.groupValues[2]}"
    }

    fun mapRecords(records: List<Map<String, Any?>>): Result {
        val valid = ArrayList<PostInput>()
        var invalid = 0
        records.forEach { record ->
            val time = normalizeTime(pick(record, "time"))
            val v = Validation.validatePost(
                duration = pick(record, "duration")?.toString(),
                postDate = normalizeDate(pick(record, "date")),
                postTime = time ?: "",
                description = pick(record, "description")?.toString(),
            )
            if (v.isValid) valid += v.values else invalid += 1
        }
        return Result(valid, invalid)
    }

    /** Khóa tự nhiên (ngày + giờ + thời lượng) để nhập lại dữ liệu trùng thì ghi đè thay vì tạo bản sao. */
    fun naturalKey(date: String, time: String, duration: String): String =
        "${date.trim()}|${time.take(5).trim()}|${duration.trim().lowercase()}"
}
