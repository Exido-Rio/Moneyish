package com.aditya.moneyish.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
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
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

enum class InsightsPeriod(val label: String) { WEEK("W"), MONTH("M"), YEAR("Y") }

data class InsightsUiState(
    val period: InsightsPeriod = InsightsPeriod.MONTH,
    val monthTitle: String = "Nov 2026",
    val currency: String = "INR",
    val spentMinor: Long = 0L,
    val incomeMinor: Long = 0L,
    val balanceMinor: Long = 0L,
    val netWorthMinor: Long = 0L,
    val runwayMonths: Float = 0.0f,
    val runwayStatus: String = "No activity yet",
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val availableCategories: List<CategoryEntity> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val primaryGoal: SavingsGoal? = null,
    val pinnedTab: InsightsTabType = InsightsTabType.GOALS,
    val isNotePinned: Boolean = true,
    val caps: List<CategoryCap> = emptyList(),
    val quitTrackers: List<QuitTracker> = emptyList(),
    val habits: List<FinancialHabit> = emptyList(),
) {
    val maxCategoryMinor: Long get() = categoryTotals.maxOfOrNull { it.totalMinor } ?: 0L
}

private data class MonthTotals(
    val spentMinor: Long,
    val incomeMinor: Long,
    val categories: List<CategoryTotal>,
)

private data class NetWorthData(
    val netWorthMinor: Long,
)

private data class GoalsState(
    val goals: List<SavingsGoal>,
    val caps: List<CategoryCap>,
    val quitTrackers: List<QuitTracker>,
    val habits: List<FinancialHabit>,
    val pinnedTab: InsightsTabType,
    val isNotePinned: Boolean,
)

/**
 * Insights ViewModel driving Image 1 & Image 2:
 * - Period spending & income totals
 * - Live Net Worth & Runway calculations
 * - Multi-category breakdown for "WHERE IT WENT"
 * - Reactive Savings Goals, Category Caps (calculated from live transactions), and Habit Trackers
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
    private val goalRepository: GoalRepository,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val period = MutableStateFlow(InsightsPeriod.MONTH)

    private data class Range(val start: Long, val end: Long, val title: String)

    private val range = period.flatMapLatest { p ->
        val today = LocalDate.now(zone)
        val (start, end) = when (p) {
            InsightsPeriod.WEEK -> Periods.toMillis(today.minusDays(6)) to Periods.toMillis(today) + DAY_END
            InsightsPeriod.MONTH -> Periods.monthRangeMillis(Periods.monthKey(today), zone)
            InsightsPeriod.YEAR -> Periods.toMillis(today.withDayOfYear(1)) to
                Periods.toMillis(today.withDayOfYear(today.lengthOfYear())) + DAY_END
        }
        val monthTitle = Periods.formatMonthTitle(Periods.monthKey(today))
        kotlinx.coroutines.flow.flowOf(Range(start, end, monthTitle))
    }

    private val netWorthFlow = combine(
        settingsRepository.observeOpeningBalanceMinor(),
        transactionRepository.observeAllTimeTotal(TransactionType.INCOME),
        transactionRepository.observeAllTimeTotal(TransactionType.EXPENSE),
    ) { openBal, allIncome, allExpense ->
        val computed = openBal + allIncome - allExpense
        NetWorthData(netWorthMinor = computed)
    }

    private val goalsFlow = combine(
        combine(goalRepository.observeGoals(), goalRepository.observeCaps(), ::Pair),
        combine(goalRepository.observeQuitTrackers(), goalRepository.observeHabits(), ::Pair),
        combine(goalRepository.observePinnedTab(), goalRepository.observeNotePinned(), ::Pair),
    ) { (goals, caps), (quit, habits), (pinnedTab, isNotePinned) ->
        GoalsState(
            goals = goals,
            caps = caps,
            quitTrackers = quit,
            habits = habits,
            pinnedTab = pinnedTab,
            isNotePinned = isNotePinned,
        )
    }

    val uiState: StateFlow<InsightsUiState> = range.flatMapLatest { r ->
        val monthTotalsFlow = combine(
            transactionRepository.observeMonthTotal(TransactionType.EXPENSE, r.start, r.end),
            transactionRepository.observeMonthTotal(TransactionType.INCOME, r.start, r.end),
            transactionRepository.observeCategoryTotals(r.start, r.end),
        ) { spent, income, categories ->
            MonthTotals(spentMinor = spent, incomeMinor = income, categories = categories)
        }

        combine(
            monthTotalsFlow,
            netWorthFlow,
            goalsFlow,
            settingsRepository.observeHomeCurrency(),
            categoryRepository.observeByType(TransactionType.EXPENSE),
        ) { totals, nw, gs, currency, categoriesList ->
            val spent = totals.spentMinor
            val netWorth = nw.netWorthMinor

            // Runway calculation: Net Worth / monthly expense
            val runway = if (spent > 0) {
                (netWorth.toFloat() / spent.toFloat()).coerceIn(0f, 99f)
            } else {
                0.0f
            }

            val runwayStatus = when {
                spent == 0L && netWorth == 0L -> "No activity yet"
                spent == 0L && netWorth > 0L -> "No spending this month"
                runway < 1.0f -> "Very tight"
                runway < 3.0f -> "Tight"
                runway < 6.0f -> "Comfortable"
                else -> "Healthy"
            }

            val primaryGoal = gs.goals.firstOrNull { it.isPinned } ?: gs.goals.firstOrNull()

            // Calculate live spentMinor for each CategoryCap using the current month's transactions
            val liveCaps = gs.caps.map { cap ->
                val spentForCap = totals.categories.firstOrNull { it.categoryId == cap.categoryId }?.totalMinor
                    ?: totals.categories.firstOrNull { it.categoryName.equals(cap.categoryName, ignoreCase = true) }?.totalMinor
                    ?: 0L
                cap.copy(spentMinor = spentForCap)
            }

            InsightsUiState(
                period = period.value,
                monthTitle = r.title,
                currency = currency,
                spentMinor = spent,
                incomeMinor = totals.incomeMinor,
                balanceMinor = totals.incomeMinor - spent,
                netWorthMinor = netWorth,
                runwayMonths = runway,
                runwayStatus = runwayStatus,
                categoryTotals = totals.categories,
                availableCategories = categoriesList,
                goals = gs.goals,
                primaryGoal = primaryGoal,
                pinnedTab = gs.pinnedTab,
                isNotePinned = gs.isNotePinned,
                caps = liveCaps,
                quitTrackers = gs.quitTrackers,
                habits = gs.habits,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectPeriod(p: InsightsPeriod) {
        period.value = p
    }

    fun selectPinnedTab(tab: InsightsTabType) {
        viewModelScope.launch {
            goalRepository.setPinnedTab(tab)
            goalRepository.setNotePinned(true)
        }
    }

    fun toggleNotePinned() {
        viewModelScope.launch {
            goalRepository.setNotePinned(!uiState.value.isNotePinned)
        }
    }

    // Goal Actions
    fun addMoneyToGoal(goalId: String, amountMinor: Long) {
        viewModelScope.launch {
            goalRepository.addMoneyToGoal(goalId, amountMinor)
        }
    }

    fun createGoal(
        name: String,
        targetMinor: Long,
        monthlyPaceMinor: Long,
        targetDate: String,
        savedMinor: Long = 0L,
    ) {
        viewModelScope.launch {
            goalRepository.createGoal(name, targetMinor, monthlyPaceMinor, targetDate, savedMinor)
        }
    }

    fun togglePinGoal(goalId: String) {
        viewModelScope.launch {
            goalRepository.togglePinGoal(goalId)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goalId)
        }
    }

    fun reorderGoals(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderGoals(fromIndex, toIndex)
        }
    }

    fun reorderGoals(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderGoals(fromId, toId)
        }
    }

    // Category Cap Actions
    fun createCategoryCap(categoryId: Long, name: String, limitMinor: Long) {
        viewModelScope.launch {
            goalRepository.addCap(categoryId, name, limitMinor)
        }
    }

    fun togglePinCap(capId: String) {
        viewModelScope.launch {
            goalRepository.togglePinCap(capId)
        }
    }

    fun deleteCategoryCap(capId: String) {
        viewModelScope.launch {
            goalRepository.deleteCap(capId)
        }
    }

    fun reorderCaps(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderCaps(fromIndex, toIndex)
        }
    }

    fun reorderCaps(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderCaps(fromId, toId)
        }
    }

    // Habit Quit Tracker Actions
    fun createQuitTracker(title: String, startDateMillis: Long, dailyCostMinor: Long) {
        viewModelScope.launch {
            goalRepository.addQuitTracker(title, startDateMillis, dailyCostMinor)
        }
    }

    fun resetQuitTracker(trackerId: String) {
        viewModelScope.launch {
            goalRepository.resetQuitTracker(trackerId)
        }
    }

    fun togglePinQuit(trackerId: String) {
        viewModelScope.launch {
            goalRepository.togglePinQuit(trackerId)
        }
    }

    fun deleteQuitTracker(trackerId: String) {
        viewModelScope.launch {
            goalRepository.deleteQuitTracker(trackerId)
        }
    }

    fun reorderQuitTrackers(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderQuitTrackers(fromIndex, toIndex)
        }
    }

    fun reorderQuitTrackers(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderQuitTrackers(fromId, toId)
        }
    }

    // Financial Habits (Money Pills)
    fun createHabit(title: String, targetPillAmountMinor: Long) {
        viewModelScope.launch {
            goalRepository.addHabit(title, targetPillAmountMinor)
        }
    }

    fun toggleHabitToday(habitId: String) {
        viewModelScope.launch {
            goalRepository.toggleHabitToday(habitId)
        }
    }

    fun togglePinHabit(habitId: String) {
        viewModelScope.launch {
            goalRepository.togglePinHabit(habitId)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            goalRepository.deleteHabit(habitId)
        }
    }

    fun reorderHabits(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderHabits(fromIndex, toIndex)
        }
    }

    fun reorderHabits(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderHabits(fromId, toId)
        }
    }

    private companion object {
        const val DAY_END = 86_399_999L
    }
}
