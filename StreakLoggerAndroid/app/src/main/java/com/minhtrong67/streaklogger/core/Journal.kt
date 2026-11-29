package com.minhtrong67.streaklogger.core

import java.text.Collator
import java.util.Locale

enum class SortOrder { NEWEST, OLDEST, NAME_ASC, NAME_DESC }

/** Bộ lọc của nhật ký: tìm kiếm, sắp xếp, buổi trong ngày và khoảng ngày (yyyy-MM-dd, rỗng là không giới hạn). */
data class JournalFilter(
    val query: String = "",
    val sort: SortOrder = SortOrder.NEWEST,
    val period: Period? = null,
    val fromDate: String = "",
    val toDate: String = "",
) {
    /** Số điều kiện đang bật (không tính ô tìm kiếm), dùng cho huy hiệu trên nút lọc. */
    val activeCount: Int
        get() = listOf(sort != SortOrder.NEWEST, period != null, fromDate.isNotEmpty(), toDate.isNotEmpty()).count { it }

    val isActive: Boolean get() = query.isNotBlank() || activeCount > 0
}

object Journal {
    private fun norm(s: String?) = (s ?: "").lowercase()

    fun apply(items: List<StreakPost>, f: JournalFilter, locale: Locale): List<StreakPost> {
        val q = norm(f.query.trim())
        val filtered = items.filter { it ->
            if (q.isNotEmpty() && !norm(it.duration).contains(q) && !norm(it.description).contains(q)) return@filter false
            if (f.period != null && DateTimes.getPeriodOfDay(it.postTime) != f.period) return@filter false
            if (f.fromDate.isNotEmpty() && it.postDate < f.fromDate) return@filter false
            if (f.toDate.isNotEmpty() && it.postDate > f.toDate) return@filter false
            true
        }
        // yyyy-MM-dd và HH:mm so sánh theo chữ cái chính là thứ tự thời gian.
        fun stamp(p: StreakPost) = "${p.postDate} ${p.postTime}"
        val collator = Collator.getInstance(locale)
        return when (f.sort) {
            SortOrder.NEWEST -> filtered.sortedByDescending { stamp(it) }
            SortOrder.OLDEST -> filtered.sortedBy { stamp(it) }
            SortOrder.NAME_ASC -> filtered.sortedWith { a, b -> collator.compare(a.duration, b.duration) }
            SortOrder.NAME_DESC -> filtered.sortedWith { a, b -> collator.compare(b.duration, a.duration) }
        }
    }
}
