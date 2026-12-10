package com.aditya.moneyish.feature.insights

import kotlinx.serialization.Serializable
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

/**
 * Savings goal data model.
 */
@Serializable
data class SavingsGoal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long = 0L,
    val monthlyPaceMinor: Long = 0L,
    val targetDateMonthYear: String = "Jan 2027",
    val isPinned: Boolean = false,
) {
    val progressPercent: Int
        get() = if (targetAmountMinor > 0) {
            ((savedAmountMinor.toDouble() / targetAmountMinor) * 100).toInt().coerceIn(0, 100)
        } else 0

    val remainingMinor: Long
        get() = maxOf(0L, targetAmountMinor - savedAmountMinor)

    val isGoalReached: Boolean
        get() = targetAmountMinor > 0L && savedAmountMinor >= targetAmountMinor

    fun remainingMonthsUntilTarget(now: YearMonth = YearMonth.now()): Int? {
        val targetYm = parseTargetMonthYear(targetDateMonthYear) ?: return null
        val months = ChronoUnit.MONTHS.between(now, targetYm).toInt()
        return months.coerceAtLeast(1)
    }

    /**
     * Live monthly pace required from [now] to reach [targetAmountMinor] by [targetDateMonthYear].
     * Returns 0 when the goal is already reached, and falls back to [monthlyPaceMinor] if
     * [targetDateMonthYear] cannot be parsed.
     */
    fun liveMonthlyPaceMinor(now: YearMonth = YearMonth.now()): Long {
        if (isGoalReached || remainingMinor <= 0L) return 0L
        val monthsLeft = remainingMonthsUntilTarget(now) ?: return monthlyPaceMinor
        return calculateMonthlyPaceMinor(remainingMinor, monthsLeft)
    }

    /**
     * Quarter milestone stops: 25%, 50%, 75%, 100%
     */
    val milestones: List<Long>
        get() = listOf(
            (targetAmountMinor * 0.25).toLong(),
            (targetAmountMinor * 0.50).toLong(),
            (targetAmountMinor * 0.75).toLong(),
            targetAmountMinor,
        )

    val nextStopMinor: Long
        get() = milestones.firstOrNull { it > savedAmountMinor } ?: targetAmountMinor

    val awayFromNextStopMinor: Long
        get() = maxOf(0L, nextStopMinor - savedAmountMinor)

    companion object {
        private val MONTH_YEAR_FORMATTERS: List<DateTimeFormatter> by lazy {
            listOf("MMM yyyy", "MMMM yyyy").flatMap { pattern ->
                listOf(Locale.ENGLISH, Locale.getDefault()).distinct().map { locale ->
                    DateTimeFormatterBuilder()
                        .parseCaseInsensitive()
                        .appendPattern(pattern)
                        .toFormatter(locale)
                }
            }
        }

        fun parseTargetMonthYear(raw: String): YearMonth? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            for (formatter in MONTH_YEAR_FORMATTERS) {
                val parsed = runCatching { YearMonth.parse(trimmed, formatter) }.getOrNull()
                if (parsed != null) return parsed
            }
            return runCatching { YearMonth.parse(trimmed) }.getOrNull()
        }

        fun calculateMonthlyPaceMinor(remainingMinor: Long, months: Int): Long {
            if (remainingMinor <= 0L) return 0L
            val monthsSafe = months.coerceAtLeast(1)
            val perMonthMajor = ceil(remainingMinor.toDouble() / 100.0 / monthsSafe.toDouble()).toLong()
            return perMonthMajor.coerceAtLeast(1L) * 100L
        }
    }
}

enum class InsightsTabType(val label: String) {
    GOALS("GOALS"),
    CAPS("CAPS"),
    QUIT("QUIT"),
}

@Serializable
data class CategoryCap(
    val id: String = UUID.randomUUID().toString(),
    val categoryId: Long = 1L,
    val categoryName: String = "Food",
    val limitMinor: Long = 5_000_00L,
    val spentMinor: Long = 0L,
    val isPinned: Boolean = false,
)

@Serializable
data class QuitTracker(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startDateMillis: Long = System.currentTimeMillis(),
    val dailyCostMinor: Long = 100_00L,
    val isPinned: Boolean = false,
) {
    val daysClean: Int
        get() {
            val diff = (System.currentTimeMillis() - startDateMillis).coerceAtLeast(0L)
            return (diff / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(1)
        }

    val savedAmountMinor: Long
        get() = (daysClean.toLong() * dailyCostMinor)
}

@Serializable
data class FinancialHabit(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetPillAmountMinor: Long = 0L,
    val lastCompletedDateEpochDay: Long = -1L,
    val streakDays: Int = 0,
    val isPinned: Boolean = false,
) {
    fun isCompletedToday(todayEpochDay: Long = java.time.LocalDate.now().toEpochDay()): Boolean {
        return lastCompletedDateEpochDay == todayEpochDay
    }
}
