package com.aditya.moneyish.core.money

/**
 * Result of the shared Safe-to-Spend per day calculation in whole paise (Long).
 */
data class SafeToSpend(
    val safeToSpendPerDayMinor: Long,
    val everydayBudgetLeftMinor: Long,
    val unpaidBillsDueThisMonthMinor: Long,
    val daysLeftIncludingToday: Int,
    val billsCoverRemainder: Boolean,
    val hasBudget: Boolean,
)

/**
 * Result of the legacy Safe-to-Spend calculation computed in whole paise (Long).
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
 * - safeToSpendPerDay = max(0, everydayBudgetLeft - unpaidBillsDueThisMonth) / daysLeftIncludingToday
 * - Shows whole rupees only, never paise.
 */
object SafeToSpendCalculator {

    /**
     * Shared, pure unit-tested function:
     * safeToSpendPerDay = max(0, everydayBudgetLeft - unpaidBillsDueThisMonth) / daysLeftIncludingToday
     *
     * unpaidBillsDueThisMonth = unpaid bills that are overdue OR due before the end of the current month.
     * Shows whole rupees only, never paise. Never negative.
     */
    fun calculateSafeToSpendPerDay(
        everydayBudgetLeft: Long?,
        unpaidBillsDueThisMonth: Long,
        daysLeftIncludingToday: Int,
    ): SafeToSpend {
        if (everydayBudgetLeft == null || daysLeftIncludingToday <= 0) {
            return SafeToSpend(
                safeToSpendPerDayMinor = 0L,
                everydayBudgetLeftMinor = everydayBudgetLeft ?: 0L,
                unpaidBillsDueThisMonthMinor = unpaidBillsDueThisMonth,
                daysLeftIncludingToday = daysLeftIncludingToday.coerceAtLeast(0),
                billsCoverRemainder = false,
                hasBudget = everydayBudgetLeft != null,
            )
        }

        val netLeft = everydayBudgetLeft - unpaidBillsDueThisMonth
        val billsCoverRemainder = netLeft <= 0L && unpaidBillsDueThisMonth > 0L && everydayBudgetLeft > 0L

        val rawPerDay = if (netLeft > 0L) {
            netLeft / daysLeftIncludingToday
        } else {
            0L
        }

        // Show whole rupees only, never paise (100 paise = 1 whole rupee)
        val wholeRupeesPerDay = (rawPerDay / 100L) * 100L

        return SafeToSpend(
            safeToSpendPerDayMinor = wholeRupeesPerDay,
            everydayBudgetLeftMinor = everydayBudgetLeft,
            unpaidBillsDueThisMonthMinor = unpaidBillsDueThisMonth,
            daysLeftIncludingToday = daysLeftIncludingToday,
            billsCoverRemainder = billsCoverRemainder,
            hasBudget = true,
        )
    }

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

