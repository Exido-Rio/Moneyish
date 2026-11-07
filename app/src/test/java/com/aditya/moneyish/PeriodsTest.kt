package com.aditya.moneyish

import com.aditya.moneyish.core.money.Periods
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.ZoneId

class PeriodsTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `month key format`() {
        assertEquals("2026-11", Periods.monthKey(LocalDate.of(2026, Month.NOVEMBER, 3)))
        assertEquals("2026-01", Periods.monthKey(LocalDate.of(2026, Month.JANUARY, 31)))
    }

    @Test
    fun `month range covers the whole month inclusively`() {
        val (start, end) = Periods.monthRangeMillis("2026-11", zone)
        val startLocal = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(start), zone)
        val endLocal = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(end), zone)
        assertEquals(1, startLocal.dayOfMonth)
        assertEquals(0, startLocal.hour)
        assertEquals(30, endLocal.dayOfMonth)
        assertEquals(23, endLocal.hour)
        assertEquals(59, endLocal.minute)
        // a transaction at 23:59:59.500 on Nov 30 falls inside
        val lateNight = end - 500
        assertTrue(lateNight in start..end)
    }

    @Test
    fun `month range excludes next month`() {
        val (start, end) = Periods.monthRangeMillis("2026-02", zone)
        val marchFirst = Periods.toMillis(LocalDate.of(2026, Month.MARCH, 1), zone)
        assertTrue(marchFirst > end)
        assertTrue(Periods.toMillis(LocalDate.of(2026, Month.FEBRUARY, 28), zone) in start..end)
    }

    @Test
    fun `format month title`() {
        assertEquals("November 2026", Periods.formatMonthTitle("2026-11"))
    }
}
