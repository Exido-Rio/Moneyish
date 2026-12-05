package com.aditya.moneyish.feature.insights

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.CategoryTotal
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.money.TransactionType
import kotlin.math.roundToLong

internal data class InsightsFlowMetrics(
    val spentMinor: Long,
    val regularSpentMinor: Long,
    val oneOffSpentMinor: Long,
    val incomeMinor: Long,
    val categoryTotals: List<CategoryTotal>,
    val regularCategoryTotals: List<CategoryTotal>,
    val netWorthMinor: Long,
    val netWorthHistory: List<Long>,
    val runwayMonths: Float,
    val runwayStatus: String,
)

/**
 * Pure analytics calculator for [InsightsViewModel] covering:
 * - Period cash flow (in / out / everyday vs. marked one-off expenses)
 * - Category totals with both "all expenses" and "hide one-offs" breakdowns
 * - Chronological Net Worth series for the period sparkline
 * - Monthly-normalized Runway estimate and status
 */
internal object InsightsMetricsCalculator {

    private const val DAY_MS = 86_400_000L
    private const val AVG_DAYS_PER_MONTH = 30.4375

    fun calculate(
        allTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        openingBalanceMinor: Long,
        period: InsightsPeriod,
        rangeStart: Long,
        rangeEnd: Long,
        canGoNext: Boolean,
        nowMillis: Long,
    ): InsightsFlowMetrics {
        val sortedTx = if (isSortedByTimestamp(allTransactions)) {
            allTransactions
        } else {
            allTransactions.sortedBy { it.timestamp }
        }
        val categoriesById = categories.associateBy { it.id }

        val periodTx = sortedTx.filter { it.timestamp in rangeStart..rangeEnd }
        val incomeMinor = periodTx
            .filter { it.type == TransactionType.INCOME.name && it.amountMinor > 0L }
            .sumOf { it.amountMinor }

        val periodExpenses = periodTx.filter {
            it.type == TransactionType.EXPENSE.name && it.amountMinor > 0L
        }
        val spentMinor = periodExpenses.sumOf { it.amountMinor }
        val regularExpenses = periodExpenses.filter { !it.isOneOff }
        val regularSpentMinor = regularExpenses.sumOf { it.amountMinor }
        val oneOffSpentMinor = (spentMinor - regularSpentMinor).coerceAtLeast(0L)

        val categoryTotals = groupCategoryTotals(periodExpenses, categoriesById)
        val regularCategoryTotals = groupCategoryTotals(regularExpenses, categoriesById)

        var netWorthMinor = openingBalanceMinor
        for (tx in sortedTx) {
            if (tx.amountMinor <= 0L) continue
            netWorthMinor += signedAmount(tx)
        }

        val effectiveEnd = if (canGoNext) {
            rangeEnd
        } else {
            nowMillis.coerceIn(rangeStart, rangeEnd)
        }
        val lookbackStart = when {
            !canGoNext && period != InsightsPeriod.YEAR ->
                minOf(rangeStart, effectiveEnd - (29L * DAY_MS))
            else -> rangeStart
        }

        val netWorthHistory = buildNetWorthSeries(
            sortedTransactions = sortedTx,
            openingBalanceMinor = openingBalanceMinor,
            windowStart = lookbackStart,
            windowEnd = effectiveEnd.coerceAtLeast(lookbackStart),
            finalBalanceMinor = if (!canGoNext) netWorthMinor else null,
        )

        val burnSourceMinor = if (regularSpentMinor > 0L) regularSpentMinor else spentMinor
        val monthlyBurnMinor = normalizeToMonthlyBurn(
            burnMinor = burnSourceMinor,
            period = period,
            rangeStart = rangeStart,
            effectiveEnd = effectiveEnd,
        )

        val runwayMonths = when {
            netWorthMinor <= 0L -> 0f
            monthlyBurnMinor <= 0L -> 99f
            else -> (netWorthMinor.toDouble() / monthlyBurnMinor.toDouble())
                .toFloat()
                .coerceIn(0f, 99f)
        }

        val runwayStatus = when {
            netWorthMinor == 0L && spentMinor == 0L -> "No activity yet"
            netWorthMinor <= 0L -> "Depleted"
            spentMinor == 0L -> "Healthy"
            runwayMonths < 1.0f -> "Very tight"
            runwayMonths < 3.0f -> "Tight"
            runwayMonths < 6.0f -> "Moderate"
            else -> "Healthy"
        }

        return InsightsFlowMetrics(
            spentMinor = spentMinor,
            regularSpentMinor = regularSpentMinor,
            oneOffSpentMinor = oneOffSpentMinor,
            incomeMinor = incomeMinor,
            categoryTotals = categoryTotals,
            regularCategoryTotals = regularCategoryTotals,
            netWorthMinor = netWorthMinor,
            netWorthHistory = netWorthHistory,
            runwayMonths = runwayMonths,
            runwayStatus = runwayStatus,
        )
    }

    internal fun buildNetWorthSeries(
        sortedTransactions: List<TransactionEntity>,
        openingBalanceMinor: Long,
        windowStart: Long,
        windowEnd: Long,
        pointCount: Int = 28,
        finalBalanceMinor: Long? = null,
    ): List<Long> {
        val count = pointCount.coerceAtLeast(2)
        val span = (windowEnd - windowStart).coerceAtLeast(0L)

        var running = openingBalanceMinor
        var index = 0
        while (index < sortedTransactions.size && sortedTransactions[index].timestamp < windowStart) {
            running += signedAmount(sortedTransactions[index])
            index++
        }

        val result = ArrayList<Long>(count)
        for (step in 0 until count) {
            val sampleTs = if (step == count - 1) {
                windowEnd
            } else {
                windowStart + ((span.toDouble() * step) / (count - 1)).roundToLong()
            }
            while (index < sortedTransactions.size && sortedTransactions[index].timestamp <= sampleTs) {
                running += signedAmount(sortedTransactions[index])
                index++
            }
            val value = if (step == count - 1 && finalBalanceMinor != null) finalBalanceMinor else running
            result.add(value)
        }
        return result
    }

    private fun groupCategoryTotals(
        expenses: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
    ): List<CategoryTotal> {
        if (expenses.isEmpty()) return emptyList()
        return expenses
            .groupBy { it.categoryId }
            .map { (categoryId, items) ->
                CategoryTotal(
                    categoryId = categoryId,
                    categoryName = categoriesById[categoryId]?.name ?: "Other",
                    totalMinor = items.sumOf { it.amountMinor },
                )
            }
            .sortedByDescending { it.totalMinor }
    }

    private fun normalizeToMonthlyBurn(
        burnMinor: Long,
        period: InsightsPeriod,
        rangeStart: Long,
        effectiveEnd: Long,
    ): Long {
        if (burnMinor <= 0L) return 0L
        return when (period) {
            InsightsPeriod.WEEK -> ((burnMinor.toDouble() * AVG_DAYS_PER_MONTH) / 7.0).roundToLong()
            InsightsPeriod.MONTH -> burnMinor
            InsightsPeriod.YEAR -> {
                val elapsedDays = ((effectiveEnd - rangeStart).coerceAtLeast(DAY_MS)).toDouble() / DAY_MS
                val elapsedMonths = (elapsedDays / AVG_DAYS_PER_MONTH).coerceAtLeast(1.0)
                (burnMinor.toDouble() / elapsedMonths).roundToLong()
            }
        }
    }

    private fun signedAmount(tx: TransactionEntity): Long {
        val amt = tx.amountMinor.coerceAtLeast(0L)
        return when (tx.type) {
            TransactionType.INCOME.name -> amt
            TransactionType.EXPENSE.name -> -amt
            else -> 0L
        }
    }

    private fun isSortedByTimestamp(list: List<TransactionEntity>): Boolean {
        for (i in 1 until list.size) {
            if (list[i].timestamp < list[i - 1].timestamp) return false
        }
        return true
    }
}

