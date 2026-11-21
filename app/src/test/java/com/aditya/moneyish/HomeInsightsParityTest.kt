package com.aditya.moneyish

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.feature.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class HomeInsightsParityTest {

    private val zone = ZoneId.systemDefault()
    private val monthKey = Periods.currentMonthKey(zone)
    private val monthRange = Periods.monthRangeMillis(monthKey, zone)

    private val catFood = CategoryEntity(id = 1, name = "Food & Dining", type = "EXPENSE", isUserCreated = false)
    private val catTransport = CategoryEntity(id = 2, name = "Transport", type = "EXPENSE", isUserCreated = false)
    private val catShopping = CategoryEntity(id = 3, name = "Shopping", type = "EXPENSE", isUserCreated = false)

    @Test
    fun testHomeCategoryTotalsMatchInsightsCategoryTotals() {
        val midMonthTimestamp = (monthRange.first + monthRange.second) / 2

        // Simulate uncapped transactions in the month
        val txns = listOf(
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 1,
                    type = "EXPENSE",
                    amountMinor = 1_500_00L,
                    currencyCode = "INR",
                    categoryId = 1,
                    timestamp = midMonthTimestamp,
                    createdAt = midMonthTimestamp,
                    updatedAt = midMonthTimestamp,
                ),
                category = catFood,
            ),
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 2,
                    type = "EXPENSE",
                    amountMinor = 2_500_00L,
                    currencyCode = "INR",
                    categoryId = 1,
                    timestamp = midMonthTimestamp + 1000,
                    createdAt = midMonthTimestamp + 1000,
                    updatedAt = midMonthTimestamp + 1000,
                ),
                category = catFood,
            ),
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 3,
                    type = "EXPENSE",
                    amountMinor = 3_200_00L,
                    currencyCode = "INR",
                    categoryId = 2,
                    timestamp = midMonthTimestamp + 2000,
                    createdAt = midMonthTimestamp + 2000,
                    updatedAt = midMonthTimestamp + 2000,
                ),
                category = catTransport,
            ),
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 4,
                    type = "EXPENSE",
                    amountMinor = 800_00L,
                    currencyCode = "INR",
                    categoryId = 3,
                    timestamp = midMonthTimestamp + 3000,
                    createdAt = midMonthTimestamp + 3000,
                    updatedAt = midMonthTimestamp + 3000,
                ),
                category = catShopping,
            ),
            // Income transaction (should NOT be in expense category summaries)
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 5,
                    type = "INCOME",
                    amountMinor = 50_000_00L,
                    currencyCode = "INR",
                    categoryId = 99,
                    timestamp = midMonthTimestamp,
                    createdAt = midMonthTimestamp,
                    updatedAt = midMonthTimestamp,
                ),
                category = CategoryEntity(id = 99, name = "Salary", type = "INCOME", isUserCreated = false),
            ),
        )

        // 1. Home ViewModel logic (monthTransactions -> categorySummaries)
        val homeState = HomeUiState(
            monthTransactions = txns,
            spentMinor = txns.filter { it.transaction.type == "EXPENSE" }.sumOf { it.transaction.amountMinor },
        )
        val homeSummaries = homeState.categorySummaries

        // 2. Insights logic (group by category, sum totalMinor, order by totalMinor desc)
        val insightsCategoryTotals = txns
            .filter { it.transaction.type == "EXPENSE" && it.transaction.amountMinor > 0L }
            .groupBy { it.category.id }
            .map { (catId, items) ->
                catId to items.sumOf { it.transaction.amountMinor }
            }
            .sortedByDescending { it.second }

        // Assert exact counts and amounts match
        assertEquals(insightsCategoryTotals.size, homeSummaries.size)
        insightsCategoryTotals.forEachIndexed { index, (catId, expectedSum) ->
            val homeItem = homeSummaries[index]
            assertEquals(catId, homeItem.category.id)
            assertEquals(expectedSum, homeItem.totalMinor)
        }

        // Top spend matches
        val homeTopCategory = homeSummaries.first()
        val insightsTopCategory = insightsCategoryTotals.first()
        assertEquals(catFood.id, homeTopCategory.category.id)
        assertEquals(4_000_00L, homeTopCategory.totalMinor)
        assertEquals(insightsTopCategory.first, homeTopCategory.category.id)
        assertEquals(insightsTopCategory.second, homeTopCategory.totalMinor)
    }
}

