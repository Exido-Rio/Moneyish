package com.aditya.moneyish.core.money

/**
 * Result of the Safe-to-Spend calculation computed in whole paise (Long).
 */
data class SafeToSpendResult(
    val safeTodayPaise: Long,
    val allowancePaise: Long,
    val isOverToday: Boolean,
    val overTodayPaise: Long,
    val tomorrowDailyPaise: Long,
    val hasBudget: Boolean,
)

/**
 * Deterministic, integer-based Safe-to-Spend calculator adhering to Apple design psychology:
 * - Computes in whole paise (Long) with integer floor. No floating point errors.
 * - Uses fixed start-of-day allowance:
 *     allowance = (left + spentToday) / daysLeft (daysLeft includes today)
 *     safeToday = max(0, allowance - spentToday)
 * - If over today's allowance:
 *     safeToday = 0, with over-today amount and calm "≈ ₹Y/day from tomorrow" projection.
 */
object SafeToSpendCalculator {

    fun calculate(
        leftPaise: Long?,
        spentTodayPaise: Long,
        daysLeftInMonth: Int,
        budgetPaise: Long?,
    ): SafeToSpendResult {
        if (budgetPaise == null || budgetPaise <= 0L || leftPaise == null || daysLeftInMonth <= 0) {
            return SafeToSpendResult(
                safeTodayPaise = 0L,
                allowancePaise = 0L,
                isOverToday = false,
                overTodayPaise = 0L,
                tomorrowDailyPaise = 0L,
                hasBudget = false,
            )
        }

        val startOfDayAllowancePaise = (leftPaise + spentTodayPaise).coerceAtLeast(0L) / daysLeftInMonth
        val safeToday = startOfDayAllowancePaise - spentTodayPaise
        val isOverToday = safeToday < 0L
        val overTodayPaise = if (isOverToday) -safeToday else 0L

        val daysFromTomorrow = daysLeftInMonth - 1
        val tomorrowDailyPaise = if (daysFromTomorrow > 0 && leftPaise > 0L) {
            leftPaise / daysFromTomorrow
        } else if (daysFromTomorrow <= 0 && leftPaise > 0L) {
            leftPaise
        } else {
            0L
        }

        return SafeToSpendResult(
            safeTodayPaise = safeToday.coerceAtLeast(0L),
            allowancePaise = startOfDayAllowancePaise,
            isOverToday = isOverToday,
            overTodayPaise = overTodayPaise,
            tomorrowDailyPaise = tomorrowDailyPaise,
            hasBudget = true,
        )
    }
}

