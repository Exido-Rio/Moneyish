package com.aditya.moneyish.core.money

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Month period helpers. A "month key" is the ISO text of YearMonth
 * ("2026-11"). Range boundaries are inclusive epoch millis in the device
 * timezone.
 */
object Periods {

    fun monthKey(date: LocalDate): String = date.yearMonth().toString()

    fun currentMonthKey(zone: ZoneId = ZoneId.systemDefault()): String =
        monthKey(LocalDate.now(zone))

    fun parseMonthKey(key: String): YearMonth = YearMonth.parse(key)

    fun LocalDate.yearMonth(): YearMonth = YearMonth.of(year, month)

    /** Inclusive [startMillis, endMillis] for the month, in [zone]. */
    fun monthRangeMillis(key: String, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val ym = parseMonthKey(key)
        val start = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return start to end
    }

    fun toMillis(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun toLocalDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun formatMonthTitle(key: String): String {
        val ym = parseMonthKey(key)
        return "${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}"
    }
}
