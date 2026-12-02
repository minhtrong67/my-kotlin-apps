package com.minhtrong67.streaklogger.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

private val UTC = ZoneId.of("UTC")
private val VI = Locale.forLanguageTag("vi")
private val EN = Locale.ENGLISH
private fun at(s: String): Instant = LocalDateTime.parse(s).atZone(UTC).toInstant()
private fun post(date: String, time: String, duration: String = "30 phút", desc: String? = null, id: String = "$date$time") =
    StreakPost(id, duration, date, time, desc)

class DateTimesTest {
    @Test fun elapsedSimple() {
        val p = DateTimes.computeElapsedParts(at("2024-01-10T08:00:00"), at("2026-04-20T13:45:30"), UTC)
        assertEquals(2, p.years); assertEquals(3, p.months); assertEquals(10, p.days)
        assertEquals(5, p.hours); assertEquals(45, p.minutes); assertEquals(30, p.seconds)
        assertFalse(p.isFuture)
    }

    @Test fun elapsedBorrowsAcrossShortMonth() {
        // Trường hợp bản web tính ra số ngày âm; bản Kotlin phải luôn không âm.
        val p = DateTimes.computeElapsedParts(at("2026-01-31T10:00:00"), at("2026-03-01T09:30:00"), UTC)
        assertEquals(0, p.years); assertEquals(0, p.months); assertEquals(28, p.days)
        assertEquals(23, p.hours); assertEquals(30, p.minutes)
    }

    @Test fun elapsedFutureIsCountdown() {
        val p = DateTimes.computeElapsedParts(at("2026-12-25T00:00:00"), at("2026-12-20T00:00:00"), UTC)
        assertTrue(p.isFuture); assertEquals(5, p.days); assertEquals(5L, p.totalDays)
    }

    @Test fun totalDaysFloors() {
        val p = DateTimes.computeElapsedParts(at("2026-01-01T12:00:00"), at("2026-01-03T11:59:59"), UTC)
        assertEquals(1L, p.totalDays)
    }

    @Test fun formatElapsedHidesZeroYearsAndMonths() {
        val labels = DateTimes.ElapsedLabels("năm", "tháng", "ngày", "giờ", "phút")
        val a = DateTimes.computeElapsedParts(at("2026-04-10T08:00:00"), at("2026-04-12T09:05:00"), UTC)
        assertEquals("2 ngày 01 giờ 05 phút", DateTimes.formatElapsed(a, labels))
        val b = DateTimes.computeElapsedParts(at("2024-01-10T08:00:00"), at("2026-04-20T13:45:00"), UTC)
        assertEquals("2 năm 3 tháng 10 ngày 05 giờ 45 phút", DateTimes.formatElapsed(b, labels))
    }

    @Test fun fullDateTimeVietnameseAndEnglish() {
        // 2026-07-18 là thứ Bảy.
        assertEquals("Thứ Bảy, 18/07/2026, 14:30", DateTimes.formatFullDateTime(at("2026-07-18T14:30:00"), UTC, VI))
        assertEquals("Saturday, 18/07/2026, 14:30", DateTimes.formatFullDateTime(at("2026-07-18T14:30:00"), UTC, EN))
    }

    @Test fun isoRoundTripMatchesJavaScript() {
        val i = at("2026-11-09T10:20:00")
        assertEquals("2026-11-09T10:20:00.000Z", DateTimes.toIsoString(i))
        assertEquals(i, DateTimes.parseIso("2026-11-09T10:20:00.000Z"))
        assertEquals(i, DateTimes.parseIso("2026-11-09T10:20:00Z"))
        assertNull(DateTimes.parseIso("không phải ngày"))
    }

    @Test fun periodOfDayBoundaries() {
        assertEquals(Period.EVENING, DateTimes.getPeriodOfDay("04:59"))
        assertEquals(Period.MORNING, DateTimes.getPeriodOfDay("05:00"))
        assertEquals(Period.MORNING, DateTimes.getPeriodOfDay("10:59"))
        assertEquals(Period.NOON, DateTimes.getPeriodOfDay("11:00"))
        assertEquals(Period.NOON, DateTimes.getPeriodOfDay("13:59"))
        assertEquals(Period.AFTERNOON, DateTimes.getPeriodOfDay("14:00"))
        assertEquals(Period.AFTERNOON, DateTimes.getPeriodOfDay("17:59"))
        assertEquals(Period.EVENING, DateTimes.getPeriodOfDay("18:00"))
        assertEquals(Period.EVENING, DateTimes.getPeriodOfDay(null))
    }

    @Test fun dateOnlyFormat() {
        assertEquals("05/03/2026", DateTimes.formatDateOnly("2026-03-05"))
        assertEquals("abc", DateTimes.formatDateOnly("abc"))
    }
}

class ValidationTest {
    @Test fun cleansLineAndMultiline() {
        assertEquals("a b c", Validation.cleanLine("  a   b\t c \n"))
        assertEquals("x\n\ny", Validation.cleanMultiline("  x  \r\n\r\n\r\n\r\n y "))
    }

    @Test fun dateValidity() {
        assertTrue(Validation.isValidDate("2026-02-28"))
        assertFalse(Validation.isValidDate("2026-02-31"))
        assertFalse(Validation.isValidDate("1899-12-31"))
        assertFalse(Validation.isValidDate("2101-01-01"))
        assertFalse(Validation.isValidDate("2026-2-3"))
        assertTrue(Validation.isValidDate("2024-02-29"))
        assertFalse(Validation.isValidDate("2026-02-29"))
    }

    @Test fun timeValidity() {
        assertTrue(Validation.isValidTime("00:00")); assertTrue(Validation.isValidTime("23:59"))
        assertFalse(Validation.isValidTime("24:00")); assertFalse(Validation.isValidTime("9:30"))
    }

    @Test fun validPostIsCleaned() {
        val v = Validation.validatePost("  45   phút ", "2026-10-30", "14:10:59", "  học  \n ")
        assertTrue(v.isValid)
        assertEquals(PostInput("45 phút", "2026-10-30", "14:10", "học"), v.values)
    }

    @Test fun emptyDescriptionBecomesNull() {
        assertNull(Validation.validatePost("1h", "2026-10-30", "10:00", "   ").values.description)
    }

    @Test fun postErrors() {
        val v = Validation.validatePost("", "2026-02-31", "25:00", "x".repeat(2001))
        assertEquals(FieldError.DURATION_REQUIRED, v.errors[FormField.DURATION])
        assertEquals(FieldError.DATE_INVALID, v.errors[FormField.DATE])
        assertEquals(FieldError.TIME_INVALID, v.errors[FormField.TIME])
        assertEquals(FieldError.DESCRIPTION_MAX, v.errors[FormField.DESCRIPTION])
    }

    @Test fun timeStreakValidation() {
        val ok = Validation.validateTimeStreak("  Bỏ  đường ", LocalDateTime.parse("2026-01-01T07:30:00"), "", UTC)
        assertTrue(ok.isValid)
        val v = ok.values ?: throw AssertionError("values must not be null")
        assertEquals("Bỏ đường", v.title)
        assertNull(v.note)
        assertEquals(at("2026-01-01T07:30:00"), v.startAt)

        val bad = Validation.validateTimeStreak("", null, "n".repeat(501), UTC)
        assertEquals(FieldError.TITLE_REQUIRED, bad.errors[FormField.TITLE])
        assertEquals(FieldError.START_REQUIRED, bad.errors[FormField.START])
        assertEquals(FieldError.NOTE_MAX, bad.errors[FormField.NOTE])

        val range = Validation.validateTimeStreak("x", LocalDateTime.parse("1800-01-01T00:00:00"), null, UTC)
        assertEquals(FieldError.START_RANGE, range.errors[FormField.START])
    }
}

class StatsTest {
    private val posts = listOf(
        post("2026-01-05", "06:30"), post("2026-01-05", "19:00"), post("2026-03-10", "12:00"),
        post("2026-03-11", "15:00"), post("2025-12-31", "08:00"),
    )

    @Test fun yearRangeAndFilter() {
        val r = Stats.yearRange(LocalDate.of(2026, 11, 28), 0)
        assertEquals("2026-01-01", r.startKey); assertEquals("2026-12-31", r.endKey)
        assertEquals(4, Stats.filterInRange(posts, r).size)
        assertEquals(1, Stats.filterInRange(posts, Stats.yearRange(LocalDate.of(2026, 11, 28), -1)).size)
    }

    @Test fun monthAndPeriodCounts() {
        val inYear = Stats.filterInRange(posts, Stats.yearRange(LocalDate.of(2026, 5, 1), 0))
        val m = Stats.monthCounts(inYear)
        assertEquals(2, m[0]); assertEquals(2, m[2]); assertEquals(0, m[1])
        val pc = Stats.periodCounts(inYear).associate { it.period to it.count }
        assertEquals(1, pc[Period.MORNING]); assertEquals(1, pc[Period.NOON])
        assertEquals(1, pc[Period.AFTERNOON]); assertEquals(1, pc[Period.EVENING])
    }

    @Test fun metrics() {
        val inYear = Stats.filterInRange(posts, Stats.yearRange(LocalDate.of(2026, 5, 1), 0))
        val pc = Stats.periodCounts(inYear)
        val m = Stats.metrics(inYear, pc)
        assertEquals(4, m.total); assertEquals(3, m.activeDays); assertEquals(2, m.activeMonths)
        assertEquals(2.0, m.average, 1e-9)   // 4 mục / 2 tháng có dữ liệu (tháng 1 và tháng 3)
        assertTrue(m.busiest != null)
        assertNull(Stats.metrics(emptyList(), Stats.periodCounts(emptyList())).busiest)
        assertEquals(0.0, Stats.metrics(emptyList(), Stats.periodCounts(emptyList())).average, 1e-9)
        val three = listOf(post("2026-01-05", "06:00"), post("2026-01-06", "06:00"), post("2026-01-07", "06:00"), post("2026-02-01", "06:00"))
        assertEquals(2.0, Stats.metrics(three, Stats.periodCounts(three)).average, 1e-9) // 4 mục / 2 tháng
        val odd = three + post("2026-02-02", "06:00")
        assertEquals(2.5, Stats.metrics(odd, Stats.periodCounts(odd)).average, 1e-9)
    }

    @Test fun slicePercentsRoundToOneDecimal() {
        val s = Stats.timeSlices(intArrayOf(1, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        assertEquals(listOf(1, 3), s.map { it.index })
        assertEquals(33.3, s[0].percent, 1e-9); assertEquals(66.7, s[1].percent, 1e-9)
        assertEquals(Stats.SLICE_COLORS[0], s[0].color); assertEquals(Stats.SLICE_COLORS[1], s[1].color)
    }

    @Test fun periodSlicesUsePeriodColors() {
        val s = Stats.periodSlices(listOf(Stats.PeriodCount(Period.MORNING, 1), Stats.PeriodCount(Period.NOON, 0), Stats.PeriodCount(Period.EVENING, 3)))
        assertEquals(2, s.size)
        assertEquals(Stats.PERIOD_COLORS[Period.MORNING], s[0].color)
        assertEquals(Stats.PERIOD_COLORS[Period.EVENING], s[1].color)
        assertEquals(75.0, s[1].percent, 1e-9)
    }
}

class JournalTest {
    private val items = listOf(
        post("2026-10-30", "14:10", "45 phút", "Học tiếng Anh"),
        post("2026-10-30", "06:30", "30 phút", "Chạy bộ"),
        post("2026-10-29", "11:50", "1 giờ", "Đọc sách"),
        post("2026-10-26", "06:30", "2 giờ", "Viết code"),
    )

    @Test fun searchIsCaseInsensitiveOnDurationAndDescription() {
        assertEquals(1, Journal.apply(items, JournalFilter(query = "CHẠY"), VI).size)
        assertEquals(1, Journal.apply(items, JournalFilter(query = "1 giờ"), VI).size)
    }

    @Test fun newestAndOldest() {
        assertEquals("2026-10-30 14:10", Journal.apply(items, JournalFilter(), VI).first().let { "${it.postDate} ${it.postTime}" })
        assertEquals("2026-10-26", Journal.apply(items, JournalFilter(sort = SortOrder.OLDEST), VI).first().postDate)
    }

    @Test fun periodAndDateRange() {
        assertEquals(2, Journal.apply(items, JournalFilter(period = Period.MORNING), VI).size)
        assertEquals(1, Journal.apply(items, JournalFilter(fromDate = "2026-10-29", toDate = "2026-10-29"), VI).size)
        assertEquals(3, Journal.apply(items, JournalFilter(fromDate = "2026-10-29"), VI).size)
    }

    @Test fun nameSortUsesLocaleCollation() {
        val r = Journal.apply(items, JournalFilter(sort = SortOrder.NAME_ASC), VI).map { it.duration }
        assertEquals(r.sortedWith(java.text.Collator.getInstance(VI)), r)
    }

    @Test fun activeFilterCount() {
        assertEquals(0, JournalFilter().activeCount)
        assertEquals(3, JournalFilter(period = Period.NOON, fromDate = "2026-01-01", sort = SortOrder.OLDEST).activeCount)
        assertTrue(JournalFilter(query = "x").isActive)
    }
}

class CsvTest {
    @Test fun parsesQuotesNewlinesAndBom() {
        val text = "\uFEFFDate,Time,Duration,Description\r\n18/07/2026,14:30,\"1,5 giờ\",\"dòng 1\ndòng \"\"2\"\"\"\r\n\r\n"
        val r = Csv.parseRecords(text)
        assertEquals(1, r.size)
        assertEquals("1,5 giờ", r[0]["Duration"])
        assertEquals("dòng 1\ndòng \"2\"", r[0]["Description"])
        assertEquals("Date", r[0].keys.first())
    }

    @Test fun detectsSemicolonDelimiter() {
        val r = Csv.parseRecords("Ngày;Giờ;Thời lượng;Mô tả\n05/03/2026;7:05;45 phút;ok")
        assertEquals("45 phút", r[0]["Thời lượng"])
    }

    @Test fun writeThenParseRoundTrip() {
        val headers = listOf("Ngày", "Giờ", "Thời lượng", "Mô tả")
        val rows = listOf(listOf("18/07/2026", "14:30", "1,5 giờ", "có \"nháy\"\nvà xuống dòng"), listOf("19/07/2026", "06:00", "30 phút", ""))
        val parsed = Csv.parseRecords(Csv.write(headers, rows))
        assertEquals(2, parsed.size)
        assertEquals("1,5 giờ", parsed[0]["Thời lượng"])
        assertEquals("có \"nháy\"\nvà xuống dòng", parsed[0]["Mô tả"])
        assertEquals("", parsed[1]["Mô tả"])
    }
}

class ImportMapperTest {
    @Test fun acceptsVietnameseAndEnglishHeaders() {
        val vi = mapOf("Ngày" to "30/10/2026", "Giờ" to "6:30", "Thời lượng" to "30 phút", "Mô tả" to "Chạy bộ")
        val en = mapOf("post_date" to "2026-10-30", "post_time" to "06:30", "duration" to "30 phút", "description" to "Chạy bộ")
        val r = ImportMapper.mapRecords(listOf(vi, en))
        assertEquals(2, r.valid.size); assertEquals(0, r.invalid)
        assertEquals(r.valid[0], r.valid[1])
        assertEquals("06:30", r.valid[0].postTime)
    }

    @Test fun normalizesDatesAndTimes() {
        assertEquals("2026-03-05", ImportMapper.normalizeDate("5/3/2026"))
        assertEquals("2026-03-05", ImportMapper.normalizeDate("5-3-2026"))
        assertEquals("2026-03-05", ImportMapper.normalizeDate("2026.3.5"))
        assertEquals("2026-03-05", ImportMapper.normalizeDate("2026-03-05T10:00:00Z"))
        assertEquals("", ImportMapper.normalizeDate("hôm qua"))
        assertEquals("2026-03-05", ImportMapper.normalizeDate(46086.0)) // số serial Excel
        assertEquals("14:30", ImportMapper.normalizeTime("14h30"))
        assertEquals("07:05", ImportMapper.normalizeTime("7:05:59"))
        assertEquals("00:00", ImportMapper.normalizeTime(""))
        assertNull(ImportMapper.normalizeTime("abc"))
        assertEquals("12:00", ImportMapper.normalizeTime(0.5))
    }

    @Test fun invalidRowsAreCountedNotImported() {
        val rows = listOf(
            mapOf("date" to "2026-10-30", "time" to "10:00", "duration" to "1h"),
            mapOf("date" to "31/02/2026", "time" to "10:00", "duration" to "1h"),
            mapOf("date" to "2026-10-30", "time" to "xx", "duration" to "1h"),
            mapOf("date" to "2026-10-30", "time" to "10:00", "duration" to ""),
        )
        val r = ImportMapper.mapRecords(rows)
        assertEquals(1, r.valid.size); assertEquals(3, r.invalid)
    }

    @Test fun naturalKeyIgnoresCaseAndSeconds() {
        assertEquals(ImportMapper.naturalKey("2026-10-30", "06:30:15", " 30 Phút "), ImportMapper.naturalKey("2026-10-30", "06:30", "30 phút"))
    }
}
