package com.aditya.moneyish.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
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
import java.time.YearMonth
import java.time.ZoneId

data class ActivityUiState(
    val monthKey: String = "",
    val monthTitle: String = "",
    val gridCells: List<LocalDate?> = emptyList(), // null = leading blank cell
    val spendByDay: Map<LocalDate, Long> = emptyMap(),
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedDayTotalMinor: Long = 0L,
    val selectedDayRows: List<TransactionWithCategory> = emptyList(),
    val currency: String = "INR",
    val monthTotalMinor: Long = 0L,
    val maxDaySpendMinor: Long = 0L,
    val noSpendDays: Int = 0,
    val firstSpendDate: LocalDate? = null,
    val dominantCategoryByDay: Map<LocalDate, CategoryEntity?> = emptyMap(),
    val recentDays: List<RecentDay> = emptyList(),
)

/** One past day's summary for the "recent days" cards under the calendar. */
data class RecentDay(
    val date: LocalDate,
    val totalMinor: Long,
    val rows: List<TransactionWithCategory>,
)

/**
 * Activity calendar (left swipe from Home). One month of per-day spend
 * plus a detail list for the selected day. Expenses only — income does
 * not mark a day.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModel(
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    settingsRepository: com.aditya.moneyish.core.data.SettingsRepository,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val month = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    private data class MonthData(
        val expenses: List<TransactionEntity> = emptyList(),
        val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    )

    private val monthData = month.flatMapLatest { ym ->
        val (start, end) = Periods.monthRangeMillis(ym.toString(), zone)
        combine(
            transactionRepository.observeBetween(start, end),
            categoryRepository.observeAll(),
        ) { txns, cats ->
            MonthData(
                expenses = txns.filter { it.type == TransactionType.EXPENSE.name },
                categoriesById = cats.associateBy { it.id },
            )
        }
    }

    val uiState: StateFlow<ActivityUiState> = combine(
        monthData,
        month,
        selectedDate,
        settingsRepository.observeHomeCurrency(),
    ) { data, ym, selected, currency ->
        val spendByDay = data.expenses
            .groupBy { Periods.toLocalDate(it.timestamp, zone) }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }

        // Rings/banner only count AFTER the month's first spending day —
        // days before anything was logged are just "not started" (dots).
        val firstSpend = spendByDay.keys.minOrNull()
        val todayLocal = LocalDate.now(zone)
        val noSpendDays = if (firstSpend == null) {
            0
        } else {
            (1..ym.lengthOfMonth()).count { day ->
                val d = ym.atDay(day)
                d.isAfter(firstSpend) && d.isBefore(todayLocal) && (spendByDay[d] ?: 0L) == 0L
            }
        }

        val first = ym.atDay(1)
        // Calendar weeks start on Sunday in the reference.
        val leadingBlanks = first.dayOfWeek.value % 7
        val cells = buildList {
            repeat(leadingBlanks) { add(null) }
            for (day in 1..ym.lengthOfMonth()) add(first.plusDays((day - 1).toLong()))
            val trailingBlanks = (7 - (size % 7)) % 7
            repeat(trailingBlanks) { add(null) }
        }

        val dayRows = data.expenses
            .filter { Periods.toLocalDate(it.timestamp, zone) == selected }
            .sortedByDescending { it.timestamp }
            .mapNotNull { txn ->
                val cat = data.categoriesById[txn.categoryId] ?: return@mapNotNull null
                TransactionWithCategory(txn, cat)
            }

        // All past days in the month (most recent first) with activity.
        val recentDays = spendByDay.keys
            .sortedDescending()
            .mapNotNull { d ->
                val rows = data.expenses
                    .filter { Periods.toLocalDate(it.timestamp, zone) == d }
                    .sortedByDescending { it.timestamp }
                    .mapNotNull { txn ->
                        val cat = data.categoriesById[txn.categoryId] ?: return@mapNotNull null
                        TransactionWithCategory(txn, cat)
                    }
                if (rows.isEmpty()) null else RecentDay(d, rows.sumOf { it.transaction.amountMinor }, rows)
            }

        // Dominant category per active day for colored calendar bubbles
        val dominantCategoryByDay = spendByDay.keys.associateWith { d ->
            data.expenses
                .filter { Periods.toLocalDate(it.timestamp, zone) == d }
                .groupBy { it.categoryId }
                .maxByOrNull { (_, txns) -> txns.sumOf { it.amountMinor } }
                ?.let { (catId, _) -> data.categoriesById[catId] }
        }

        ActivityUiState(
            monthKey = ym.toString(),
            monthTitle = Periods.formatMonthTitle(ym.toString()),
            gridCells = cells,
            spendByDay = spendByDay,
            today = LocalDate.now(zone),
            selectedDate = selected,
            selectedDayTotalMinor = dayRows.sumOf { it.transaction.amountMinor },
            selectedDayRows = dayRows,
            currency = currency,
            monthTotalMinor = spendByDay.values.sum(),
            maxDaySpendMinor = spendByDay.values.maxOrNull() ?: 0L,
            noSpendDays = noSpendDays,
            firstSpendDate = firstSpend,
            dominantCategoryByDay = dominantCategoryByDay,
            recentDays = recentDays,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
        clampSelection()
    }

    fun nextMonth() {
        month.value = month.value.plusMonths(1)
        clampSelection()
    }

    fun selectDay(date: LocalDate) {
        selectedDate.value = date
    }

    private fun clampSelection() {
        val ym = month.value
        val sel = selectedDate.value
        selectedDate.value = when {
            YearMonth.from(sel) == ym -> sel
            YearMonth.now(zone) == ym -> LocalDate.now(zone)
            else -> ym.atDay(1)
        }
    }
}
