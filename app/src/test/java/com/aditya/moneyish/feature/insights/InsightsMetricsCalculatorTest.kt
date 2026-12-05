package com.aditya.moneyish.feature.insights

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.money.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsMetricsCalculatorTest {

    private val dayMs = 86_400_000L
    private val baseTime = 1_796_100_000_000L

    private val categories = listOf(
        CategoryEntity(id = 1L, name = "Food", type = TransactionType.EXPENSE.name, isUserCreated = false),
        CategoryEntity(id = 2L, name = "Miscellaneous", type = TransactionType.EXPENSE.name, isUserCreated = false),
        CategoryEntity(id = 3L, name = "Electronics", type = TransactionType.EXPENSE.name, isUserCreated = true),
        CategoryEntity(id = 10L, name = "Salary", type = TransactionType.INCOME.name, isUserCreated = false),
    )

    private fun tx(
        id: Long,
        type: TransactionType,
        amountMinor: Long,
        categoryId: Long,
        timestamp: Long,
        isOneOff: Boolean = false,
    ) = TransactionEntity(
        id = id,
        type = type.name,
        amountMinor = amountMinor,
        currencyCode = "INR",
        categoryId = categoryId,
        timestamp = timestamp,
        createdAt = timestamp,
        updatedAt = timestamp,
        isOneOff = isOneOff,
    )

    @Test
    fun oneOffExpensesAreExcludedFromRegularTotalsAndCategoriesWhenHidden() {
        val rangeStart = baseTime
        val rangeEnd = baseTime + (10L * dayMs)
        val transactions = listOf(
            tx(1L, TransactionType.INCOME, 502_00L, 10L, baseTime + dayMs),
            tx(2L, TransactionType.EXPENSE, 270_00L, 1L, baseTime + 2 * dayMs, isOneOff = false),
            tx(3L, TransactionType.EXPENSE, 317_00L, 2L, baseTime + 3 * dayMs, isOneOff = false),
            tx(4L, TransactionType.EXPENSE, 5_000_00L, 3L, baseTime + 4 * dayMs, isOneOff = true),
            tx(5L, TransactionType.EXPENSE, 1_000_00L, 1L, baseTime + 5 * dayMs, isOneOff = true),
        )

        val metrics = InsightsMetricsCalculator.calculate(
            allTransactions = transactions,
            categories = categories,
            openingBalanceMinor = 140_000_00L,
            period = InsightsPeriod.MONTH,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            canGoNext = false,
            nowMillis = baseTime + 6 * dayMs,
        )

        assertEquals(6_587_00L, metrics.spentMinor)
        assertEquals(587_00L, metrics.regularSpentMinor)
        assertEquals(6_000_00L, metrics.oneOffSpentMinor)
        assertEquals(502_00L, metrics.incomeMinor)

        // With all expenses included, Electronics (5000) is top category
        assertEquals(3, metrics.categoryTotals.size)
        assertEquals("Electronics", metrics.categoryTotals.first().categoryName)
        assertEquals(1_270_00L, metrics.categoryTotals.first { it.categoryName == "Food" }.totalMinor)

        // With one-offs hidden, Electronics drops out completely and Food shows only ₹270
        assertEquals(2, metrics.regularCategoryTotals.size)
        assertEquals("Miscellaneous", metrics.regularCategoryTotals[0].categoryName)
        assertEquals(317_00L, metrics.regularCategoryTotals[0].totalMinor)
        assertEquals("Food", metrics.regularCategoryTotals[1].categoryName)
        assertEquals(270_00L, metrics.regularCategoryTotals[1].totalMinor)
    }

    @Test
    fun netWorthSeriesTracksChronologicalBalanceAndEndsAtLiveNetWorth() {
        val rangeStart = baseTime
        val rangeEnd = baseTime + (20L * dayMs)
        val now = baseTime + (10L * dayMs)
        val transactions = listOf(
            // Prior balance +₹1,000 before the 30-day trailing window
            tx(1L, TransactionType.INCOME, 1_000_00L, 10L, baseTime - 35 * dayMs),
            // +₹5,000 mid-period
            tx(2L, TransactionType.INCOME, 5_000_00L, 10L, baseTime + 3 * dayMs),
            // -₹2,000 later
            tx(3L, TransactionType.EXPENSE, 2_000_00L, 1L, baseTime + 7 * dayMs),
        )

        val metrics = InsightsMetricsCalculator.calculate(
            allTransactions = transactions,
            categories = categories,
            openingBalanceMinor = 10_000_00L,
            period = InsightsPeriod.MONTH,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            canGoNext = false,
            nowMillis = now,
        )

        // 10,000 + 1,000 + 5,000 - 2,000 = 14,000
        assertEquals(14_000_00L, metrics.netWorthMinor)
        assertEquals(28, metrics.netWorthHistory.size)
        assertEquals(11_000_00L, metrics.netWorthHistory.first())
        assertEquals(14_000_00L, metrics.netWorthHistory.last())
        assertTrue(metrics.netWorthHistory.max() >= 16_000_00L)
    }

    @Test
    fun runwayUsesRegularBurnWhenAvailableAndNormalizesAcrossPeriods() {
        val rangeStart = baseTime
        val rangeEnd = baseTime + (6L * dayMs)
        val transactions = listOf(
            // ₹700 regular spend across 7-day week (~₹3,043.75/month burn) + ₹50,000 one-off
            tx(1L, TransactionType.EXPENSE, 700_00L, 1L, baseTime + dayMs, isOneOff = false),
            tx(2L, TransactionType.EXPENSE, 50_000_00L, 3L, baseTime + 2 * dayMs, isOneOff = true),
        )

        val metrics = InsightsMetricsCalculator.calculate(
            allTransactions = transactions,
            categories = categories,
            openingBalanceMinor = 80_437_50L,
            period = InsightsPeriod.WEEK,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            canGoNext = false,
            nowMillis = rangeStart + 3 * dayMs,
        )

        // Net Worth = 80,437.50 - 50,700 = 29,737.50; monthly regular burn ≈ 3,043.75 -> ~9.77 months
        assertTrue(metrics.runwayMonths in 9.0f..10.5f)
        assertEquals("Healthy", metrics.runwayStatus)
    }
}

