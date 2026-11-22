package com.aditya.moneyish.core.money

import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import kotlin.math.max

/**
 * Result of Safe-to-Spend calculation.
 * All amounts are integer minor units (paise: Long).
 */
data class SafeToSpendCalculation(
    val pool0Minor: Long,
    val todaysAllowanceMinor: Long,
    val displayedAllowanceMinor: Long,
    val usedTodayMinor: Long,
    val leftTodayMinor: Long,
    val isOverToday: Boolean,
    val overTodayMinor: Long,
    val poolNowMinor: Long,
    val fromTomorrowMinor: Long?,
    val reservedBills0Minor: Long,
    val daysLeftIncludingToday: Int,
    val hasBudget: Boolean,
    val billsCoverRemainder: Boolean,
    val budgetUsedUp: Boolean,
)

/**
 * Result of the legacy Safe-to-Spend per day calculation for backward compatibility.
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
 * Result of the legacy calculate() function for backward compatibility.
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
 * - Shows whole rupees only, never paise.
 */
object SafeToSpendCalculator {

    /**
     * Pure calculation function:
     * Integer math in smallest currency unit (paise: Long).
     *
     * 1. reservedBills0 = unpaid bills as of the START of today that are overdue or due before the end of this month.
     * 2. spendBeforeToday = everydaySpend for current month up to startOfToday.
     * 3. pool0 = everydayBudget - spendBeforeToday - reservedBills0.
     * 4. todaysAllowance = floor(max(0, pool0) / daysLeftIncludingToday). Fixed all day.
     * 5. usedToday = everydaySpend made today, excluding payments that settled a bill in reservedBills0.
     * 6. leftToday = todaysAllowance - usedToday. Can go negative.
     * 7. poolNow = everydayBudget - everydaySpendNow - unpaidBillsNow.
     * 8. fromTomorrow = daysLeftIncludingToday > 1 ? floor(max(0, poolNow) / (daysLeftIncludingToday - 1)) : null.
     */
    fun calculate(
        everydayBudgetMinor: Long?,
        spendBeforeTodayMinor: Long,
        reservedBills0Minor: Long,
        usedTodayMinor: Long,
        unpaidBillsNowMinor: Long,
        daysLeftIncludingToday: Int,
    ): SafeToSpendCalculation {
        if (everydayBudgetMinor == null || daysLeftIncludingToday <= 0) {
            return SafeToSpendCalculation(
                pool0Minor = 0L,
                todaysAllowanceMinor = 0L,
                displayedAllowanceMinor = 0L,
                usedTodayMinor = 0L,
                leftTodayMinor = 0L,
                isOverToday = false,
                overTodayMinor = 0L,
                poolNowMinor = 0L,
                fromTomorrowMinor = null,
                reservedBills0Minor = reservedBills0Minor,
                daysLeftIncludingToday = daysLeftIncludingToday.coerceAtLeast(0),
                hasBudget = everydayBudgetMinor != null,
                billsCoverRemainder = false,
                budgetUsedUp = false,
            )
        }

        val pool0 = everydayBudgetMinor - spendBeforeTodayMinor - reservedBills0Minor
        val budgetUsedUp = (everydayBudgetMinor - spendBeforeTodayMinor) <= 0L
        val billsCoverRemainder = pool0 <= 0L && reservedBills0Minor > 0L && !budgetUsedUp

        // todaysAllowance = floor(max(0, pool0) / daysLeftIncludingToday)
        // Floor every safe amount to whole rupee (100 paise) so it is never overstated.
        val rawAllowance = if (daysLeftIncludingToday > 0) {
            max(0L, pool0) / daysLeftIncludingToday
        } else {
            0L
        }
        val displayedAllowanceMinor = (rawAllowance / 100L) * 100L
        val todaysAllowanceMinor = displayedAllowanceMinor

        // Show usedToday rounded to the nearest rupee (nearest 100 paise)
        val roundedUsedTodayMinor = ((usedTodayMinor + 50L) / 100L) * 100L

        // leftToday = todaysAllowance - usedToday (can go negative)
        val leftTodayMinor = todaysAllowanceMinor - roundedUsedTodayMinor
        val isOverToday = leftTodayMinor < 0L
        // Compute "over" as usedToday minus the DISPLAYED allowance so numbers on screen add up
        val overTodayMinor = if (isOverToday) (roundedUsedTodayMinor - displayedAllowanceMinor) else 0L

        // poolNow = everydayBudget - everydaySpendNow - unpaidBillsNow
        val everydaySpendNow = spendBeforeTodayMinor + usedTodayMinor
        val poolNow = everydayBudgetMinor - everydaySpendNow - unpaidBillsNowMinor

        // fromTomorrow = daysLeftIncludingToday > 1 ? floor(max(0, poolNow) / (daysLeftIncludingToday - 1)) : null
        val fromTomorrowMinor = if (daysLeftIncludingToday > 1) {
            val rawFromTomorrow = max(0L, poolNow) / (daysLeftIncludingToday - 1)
            (rawFromTomorrow / 100L) * 100L
        } else {
            null
        }

        return SafeToSpendCalculation(
            pool0Minor = pool0,
            todaysAllowanceMinor = todaysAllowanceMinor,
            displayedAllowanceMinor = displayedAllowanceMinor,
            usedTodayMinor = roundedUsedTodayMinor,
            leftTodayMinor = leftTodayMinor,
            isOverToday = isOverToday,
            overTodayMinor = overTodayMinor,
            poolNowMinor = poolNow,
            fromTomorrowMinor = fromTomorrowMinor,
            reservedBills0Minor = reservedBills0Minor,
            daysLeftIncludingToday = daysLeftIncludingToday,
            hasBudget = true,
            billsCoverRemainder = billsCoverRemainder,
            budgetUsedUp = budgetUsedUp,
        )
    }

    /**
     * Sourced calculation from active transactions, bills, and timestamps.
     */
    fun calculateFromData(
        everydayBudgetMinor: Long?,
        monthTransactions: List<TransactionWithCategory>,
        bills: List<RecurringBillEntity>,
        startOfTodayMillis: Long,
        daysLeftIncludingToday: Int,
        daysInMonth: Int,
        currentMonthKey: String,
    ): SafeToSpendCalculation {
        if (everydayBudgetMinor == null || daysLeftIncludingToday <= 0) {
            return calculate(
                everydayBudgetMinor = everydayBudgetMinor,
                spendBeforeTodayMinor = 0L,
                reservedBills0Minor = 0L,
                usedTodayMinor = 0L,
                unpaidBillsNowMinor = 0L,
                daysLeftIncludingToday = daysLeftIncludingToday,
            )
        }

        // Overdue or due before/in current month
        val billsThisMonth = bills.filter { it.dueDayOfMonth <= daysInMonth }

        // 1. reservedBills0: unpaid bills as of start of today that are overdue or due before month end.
        // A bill counts if it existed as of start of today, AND (currently unpaid OR paid at or after startOfToday)
        val billsAtStartOfToday = billsThisMonth.filter { it.createdAt < startOfTodayMillis }
        val reservedBillsList = billsAtStartOfToday.filter { bill ->
            val isUnpaid = bill.lastPaidMonthKey != currentMonthKey
            val paidToday = bill.lastPaidMonthKey == currentMonthKey &&
                ((bill.lastPaidTimestamp != null && bill.lastPaidTimestamp >= startOfTodayMillis) ||
                 (bill.lastPaidTimestamp == null && monthTransactions.any {
                     it.transaction.source == "RECURRING_BILL" &&
                     it.transaction.timestamp >= startOfTodayMillis &&
                     it.transaction.note == bill.title
                 }))
            isUnpaid || paidToday
        }
        val reservedBills0Minor = reservedBillsList.sumOf { it.amountMinor }
        val reservedBillTitles = reservedBillsList.map { it.title }.toSet()

        // 2. spendBeforeToday = everydaySpend for current month up to startOfToday
        val monthExpenses = monthTransactions.filter {
            it.transaction.type == "EXPENSE" && it.transaction.amountMinor > 0L
        }
        val spendBeforeTodayMinor = monthExpenses
            .filter { !it.transaction.isOneOff && it.transaction.timestamp < startOfTodayMillis }
            .sumOf { it.transaction.amountMinor }

        // 5. usedToday = everydaySpend made today, EXCLUDING payments that settled a bill in reservedBills0.
        val todayExpenses = monthExpenses.filter {
            !it.transaction.isOneOff && it.transaction.timestamp >= startOfTodayMillis
        }
        val usedTodayMinor = todayExpenses.filterNot { tx ->
            tx.transaction.source == "RECURRING_BILL" && reservedBillTitles.contains(tx.transaction.note)
        }.sumOf { it.transaction.amountMinor }

        // 7. unpaidBillsNow (overdue or due before month end)
        val unpaidBillsNowMinor = billsThisMonth
            .filter { it.lastPaidMonthKey != currentMonthKey }
            .sumOf { it.amountMinor }

        return calculate(
            everydayBudgetMinor = everydayBudgetMinor,
            spendBeforeTodayMinor = spendBeforeTodayMinor,
            reservedBills0Minor = reservedBills0Minor,
            usedTodayMinor = usedTodayMinor,
            unpaidBillsNowMinor = unpaidBillsNowMinor,
            daysLeftIncludingToday = daysLeftIncludingToday,
        )
    }

    /**
     * Shared, pure unit-tested function for widget and backward compatibility:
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

    /**
     * Legacy calculation for backward compatibility.
     */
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
