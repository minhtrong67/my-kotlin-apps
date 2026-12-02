package com.minhtrong67.streaklogger.core

import java.time.LocalDate
import kotlin.math.floor

/** Thống kê theo năm: khoảng thời gian, số liệu tổng hợp và dữ liệu cho hai biểu đồ tròn. */
object Stats {

    data class YearRange(val year: Int, val startKey: String, val endKey: String)

    /** `offset` = 0 là năm hiện tại, -1 là năm trước... */
    fun yearRange(today: LocalDate, offset: Int): YearRange {
        val y = today.year + offset
        return YearRange(y, "$y-01-01", "$y-12-31")
    }

    /** So sánh chuỗi yyyy-MM-dd đủ chính xác để lọc theo khoảng. */
    fun filterInRange(posts: List<StreakPost>, range: YearRange): List<StreakPost> =
        posts.filter { it.postDate >= range.startKey && it.postDate <= range.endKey }

    /** Số mục theo 12 tháng của năm (chỉ số 0 là tháng 1). */
    fun monthCounts(posts: List<StreakPost>): IntArray {
        val counts = IntArray(12)
        posts.forEach { p ->
            val m = p.postDate.substring(5, 7).toIntOrNull() ?: return@forEach
            if (m in 1..12) counts[m - 1] += 1
        }
        return counts
    }

    data class PeriodCount(val period: Period, val count: Int)

    fun periodCounts(posts: List<StreakPost>): List<PeriodCount> {
        val map = HashMap<Period, Int>()
        posts.forEach { map.merge(DateTimes.getPeriodOfDay(it.postTime), 1, Int::plus) }
        return Period.entries.map { PeriodCount(it, map[it] ?: 0) }
    }

    /** `average` là số mục trung bình mỗi tháng (chia cho số tháng có ít nhất một mục). */
    data class Metrics(val total: Int, val activeDays: Int, val activeMonths: Int, val average: Double, val busiest: PeriodCount?)

    fun metrics(posts: List<StreakPost>, periodCounts: List<PeriodCount>): Metrics {
        val total = posts.size
        val activeDays = posts.map { it.postDate }.toSet().size
        val activeMonths = posts.map { it.postDate.take(7) }.toSet().size
        val average = if (activeMonths > 0) roundTo(total.toDouble() / activeMonths, 10.0) else 0.0
        val busiest = periodCounts.filter { it.count > 0 }.maxByOrNull { it.count }
        return Metrics(total, activeDays, activeMonths, average, busiest)
    }

    /** Một miếng của biểu đồ tròn. `index` là tháng (1-12) hoặc thứ tự buổi trong ngày. */
    data class Slice(val key: String, val index: Int, val count: Int, val percent: Double, val color: Long)

    /** Bảng màu cố định cho các miếng của biểu đồ theo tháng (ARGB, giống bản web). */
    val SLICE_COLORS: List<Long> = listOf(
        0xFF7C3AED, 0xFF0EA5E9, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899, 0xFF6366F1,
        0xFF14B8A6, 0xFFF97316, 0xFF8B5CF6, 0xFF22C55E, 0xFFEF4444, 0xFF06B6D4,
    )

    /** Màu từng buổi: sáng hổ phách, trưa xanh da trời, chiều xanh ngọc, tối violet. */
    val PERIOD_COLORS: Map<Period, Long> = mapOf(
        Period.MORNING to 0xFFF59E0B,
        Period.NOON to 0xFF0EA5E9,
        Period.AFTERNOON to 0xFF10B981,
        Period.EVENING to 0xFF7C3AED,
    )

    private fun roundTo(value: Double, factor: Double) = floor(value * factor + 0.5) / factor

    private fun withPercent(raw: List<Triple<String, Int, Int>>, colors: (Int) -> Long): List<Slice> {
        val total = raw.sumOf { it.third }
        return raw.mapIndexed { i, (key, index, count) ->
            Slice(key, index, count, if (total > 0) floor(count.toDouble() / total * 1000.0 + 0.5) / 10.0 else 0.0, colors(i))
        }
    }

    /** Biểu đồ "theo thời gian": mỗi tháng có số mục > 0 là một miếng. */
    fun timeSlices(monthCounts: IntArray): List<Slice> {
        val raw = monthCounts.withIndex().filter { it.value > 0 }.map { Triple("m${it.index + 1}", it.index + 1, it.value) }
        return withPercent(raw) { SLICE_COLORS[it % SLICE_COLORS.size] }
    }

    /** Biểu đồ "theo buổi trong ngày": chỉ các buổi có mục. */
    fun periodSlices(counts: List<PeriodCount>): List<Slice> {
        val raw = counts.filter { it.count > 0 }.map { Triple(it.period.name, it.period.ordinal, it.count) }
        val periods = counts.filter { it.count > 0 }.map { it.period }
        return withPercent(raw) { PERIOD_COLORS.getValue(periods[it]) }
    }
}
