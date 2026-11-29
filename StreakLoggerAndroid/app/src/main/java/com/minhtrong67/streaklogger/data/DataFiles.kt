package com.minhtrong67.streaklogger.data

import android.content.Context
import android.net.Uri
import com.minhtrong67.streaklogger.core.Csv
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.StreakPost
import com.minhtrong67.streaklogger.core.TimeStreak
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/** Đọc và ghi tệp nhập/xuất (CSV, JSON) qua Storage Access Framework. Định dạng JSON giống hệt bản web. */
object DataFiles {
    /** Giới hạn dung lượng khi nhập (5 MB) như bản web. */
    private const val MAX_IMPORT_CHARS = 5 * 1024 * 1024

    class InvalidFileException(message: String) : Exception(message)

    fun readText(context: Context, uri: Uri): String {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw InvalidFileException("Cannot open file")
        if (text.length > MAX_IMPORT_CHARS) throw InvalidFileException("File too large (max 5 MB)")
        return text
    }

    fun writeText(context: Context, uri: Uri, text: String) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: throw InvalidFileException("Cannot write file")
    }

    /** Nhận dạng theo nội dung (JSON bắt đầu bằng { hoặc [) nên không phụ thuộc phần mở rộng hay MIME type mà ứng dụng tệp báo. */
    fun parseRecords(text: String): List<Map<String, Any?>> {
        val trimmed = text.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) parseJson(trimmed) else Csv.parseRecords(trimmed)
    }

    private fun parseJson(text: String): List<Map<String, Any?>> {
        val array = if (text.startsWith("[")) JSONArray(text) else JSONObject(text).optJSONArray("streakPosts")
            ?: throw InvalidFileException("Invalid JSON structure")
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            o.keys().asSequence().associateWith { k -> o.get(k).takeUnless { it === JSONObject.NULL } }
        }
    }

    /** JSON gồm cả mốc thời gian lẫn toàn bộ nhật ký (mới nhất trước). */
    fun toJson(posts: List<StreakPost>, streak: TimeStreak?): String {
        val root = JSONObject()
        root.put("exportedAt", DateTimes.toIsoString(Instant.now()))
        root.put("timeStreak", streak?.let {
            JSONObject().put("title", it.title).put("start_at", DateTimes.toIsoString(it.startAt)).put("note", it.note ?: JSONObject.NULL)
        } ?: JSONObject.NULL)
        val arr = JSONArray()
        posts.sortedByDescending { "${it.postDate} ${it.postTime}" }.forEach {
            arr.put(
                JSONObject().put("post_date", it.postDate).put("post_time", it.postTime)
                    .put("duration", it.duration).put("description", it.description ?: JSONObject.NULL),
            )
        }
        root.put("streakPosts", arr)
        return root.toString(2)
    }

    /** CSV có BOM để Excel mở đúng tiếng Việt. Cột: ngày, giờ, buổi, thời lượng, mô tả (giống bản web). */
    fun toCsv(posts: List<StreakPost>, headers: List<String>, periodLabel: (StreakPost) -> String): String {
        val rows = posts.sortedByDescending { "${it.postDate} ${it.postTime}" }.map {
            listOf(DateTimes.formatDateOnly(it.postDate), it.postTime.take(5), periodLabel(it), it.duration, it.description ?: "")
        }
        return "\uFEFF" + Csv.write(headers, rows)
    }
}
