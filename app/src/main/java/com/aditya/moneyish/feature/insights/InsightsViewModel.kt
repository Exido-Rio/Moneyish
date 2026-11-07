package com.aditya.moneyish.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryTotal
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId

enum class InsightsPeriod(val label: String) { WEEK("W"), MONTH("M"), YEAR("Y") }

data class InsightsUiState(
    val period: InsightsPeriod = InsightsPeriod.MONTH,
    val currency: String = "INR",
    val spentMinor: Long = 0L,
    val incomeMinor: Long = 0L,
    val balanceMinor: Long = 0L,
    val categoryTotals: List<CategoryTotal> = emptyList(),
) {
    val maxCategoryMinor: Long get() = categoryTotals.maxOfOrNull { it.totalMinor } ?: 0L
}

/**
 * Insights page (right swipe from Home). Period totals + "where it went"
 * category breakdown. Balance here is period income − period spend
 * (opening balance is not part of a period view).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    transactionRepository: TransactionRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val period = MutableStateFlow(InsightsPeriod.MONTH)

    private data class Range(val start: Long, val end: Long)

    private val range = period.flatMapLatest { p ->
        val today = LocalDate.now(zone)
        val r = when (p) {
            InsightsPeriod.WEEK -> Periods.toMillis(today.minusDays(6)) to Periods.toMillis(today) + DAY_END
            InsightsPeriod.MONTH -> Periods.monthRangeMillis(Periods.monthKey(today), zone)
            InsightsPeriod.YEAR -> Periods.toMillis(today.withDayOfYear(1)) to
                Periods.toMillis(today.withDayOfYear(today.lengthOfYear())) + DAY_END
        }
        kotlinx.coroutines.flow.flowOf(Range(r.first, r.second))
    }

    val uiState: StateFlow<InsightsUiState> = range.flatMapLatest { r ->
        combine(
            transactionRepository.observeMonthTotal(TransactionType.EXPENSE, r.start, r.end),
            transactionRepository.observeMonthTotal(TransactionType.INCOME, r.start, r.end),
            transactionRepository.observeCategoryTotals(r.start, r.end),
            settingsRepository.observeHomeCurrency(),
            period,
        ) { spent, income, categories, currency, p ->
            InsightsUiState(
                period = p,
                currency = currency,
                spentMinor = spent,
                incomeMinor = income,
                balanceMinor = income - spent,
                categoryTotals = categories,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectPeriod(p: InsightsPeriod) {
        period.value = p
    }

    private companion object {
        const val DAY_END = 86_399_999L
    }
}
