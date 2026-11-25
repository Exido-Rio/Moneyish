package com.aditya.moneyish.feature.insights

import android.content.Context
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
import com.aditya.moneyish.core.widget.WidgetUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class InsightsPeriod(val label: String) { WEEK("W"), MONTH("M"), YEAR("Y") }

data class InsightsUiState(
    val period: InsightsPeriod = InsightsPeriod.MONTH,
    val monthTitle: String = "November 2026",
    val dateRangeSubtitle: String = "Nov 1 – Nov 20",
    val canGoNext: Boolean = false,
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
    val boardOrder: List<String> = emptyList(),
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
    val boardOrder: List<String>,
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
    private val appContext: Context? = null,
) : ViewModel() {

    private fun notifyWidgets() {
        appContext?.let { WidgetUpdater.updateAll(it) }
    }

    private val zone: ZoneId = ZoneId.systemDefault()
    private val period = MutableStateFlow(InsightsPeriod.MONTH)
    private val periodOffset = MutableStateFlow(0)

    private data class Range(
        val start: Long,
        val end: Long,
        val title: String,
        val subtitle: String,
        val canGoNext: Boolean,
    )

    private val range = combine(period, periodOffset) { p, offset ->
        val today = LocalDate.now(zone)
        when (p) {
            InsightsPeriod.WEEK -> {
                val targetEnd = today.plusWeeks(offset.toLong())
                val targetStart = targetEnd.minusDays(6)
                val start = Periods.toMillis(targetStart)
                val end = Periods.toMillis(targetEnd) + DAY_END
                val title = if (offset == 0) "This Week" else "${targetStart.format(DateTimeFormatter.ofPattern("d MMM"))} – ${targetEnd.format(DateTimeFormatter.ofPattern("d MMM"))}"
                val subtitle = "${targetStart.format(DateTimeFormatter.ofPattern("d MMM"))} – ${targetEnd.format(DateTimeFormatter.ofPattern("d MMM, yyyy"))}"
                Range(start, end, title, subtitle, canGoNext = offset < 0)
            }
            InsightsPeriod.MONTH -> {
                val targetYm = YearMonth.from(today).plusMonths(offset.toLong())
                val (start, end) = Periods.monthRangeMillis(targetYm.toString(), zone)
                val title = Periods.formatMonthTitle(targetYm.toString())
                val endDay = if (offset == 0) minOf(today.dayOfMonth, targetYm.lengthOfMonth()) else targetYm.lengthOfMonth()
                val monthShort = targetYm.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                val subtitle = "$monthShort 1 – $monthShort $endDay"
                Range(start, end, title, subtitle, canGoNext = offset < 0)
            }
            InsightsPeriod.YEAR -> {
                val targetYear = today.year + offset
                val start = Periods.toMillis(LocalDate.of(targetYear, 1, 1))
                val end = Periods.toMillis(LocalDate.of(targetYear, 12, 31)) + DAY_END
                val title = "$targetYear"
                val endDesc = if (offset == 0) "${today.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${today.dayOfMonth}" else "Dec 31"
                val subtitle = "Jan 1 – $endDesc"
                Range(start, end, title, subtitle, canGoNext = offset < 0)
            }
        }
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
        goalRepository.observeBoardOrder(),
    ) { (goals, caps), (quit, habits), (pinnedTab, isNotePinned), boardOrder ->
        GoalsState(
            goals = goals,
            caps = caps,
            quitTrackers = quit,
            habits = habits,
            pinnedTab = pinnedTab,
            isNotePinned = isNotePinned,
            boardOrder = boardOrder,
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
                dateRangeSubtitle = r.subtitle,
                canGoNext = r.canGoNext,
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
                boardOrder = gs.boardOrder,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectPeriod(p: InsightsPeriod) {
        period.value = p
        periodOffset.value = 0
    }

    fun previousPeriod() {
        periodOffset.value -= 1
    }

    fun nextPeriod() {
        if (periodOffset.value < 0) {
            periodOffset.value += 1
        }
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
            notifyWidgets()
        }
    }

    fun createGoal(
        name: String,
        targetMinor: Long,
        monthlyPaceMinor: Long,
        targetDate: String,
        savedMinor: Long = 0L,
        pinToBoard: Boolean? = null,
        onCreated: ((SavingsGoal) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val created = goalRepository.createGoal(name, targetMinor, monthlyPaceMinor, targetDate, savedMinor, pinToBoard)
            notifyWidgets()
            onCreated?.invoke(created)
        }
    }

    fun setPin(type: String, id: String, isPinned: Boolean) {
        viewModelScope.launch {
            goalRepository.setPin(type, id, isPinned)
            notifyWidgets()
        }
    }

    fun swapPinned(unpinType: String, unpinId: String, pinType: String, pinId: String) {
        viewModelScope.launch {
            goalRepository.swapPinned(unpinType, unpinId, pinType, pinId)
            notifyWidgets()
        }
    }

    fun getPinnedCount(): Int {
        val s = uiState.value
        return s.goals.count { it.isPinned } +
            s.caps.count { it.isPinned } +
            s.quitTrackers.count { it.isPinned } +
            s.habits.count { it.isPinned }
    }

    fun togglePinGoal(goalId: String) {
        viewModelScope.launch {
            goalRepository.togglePinGoal(goalId)
            notifyWidgets()
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goalId)
            notifyWidgets()
        }
    }

    fun reorderGoals(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderGoals(fromIndex, toIndex)
            notifyWidgets()
        }
    }

    fun reorderGoals(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderGoals(fromId, toId)
            notifyWidgets()
        }
    }

    // Category Cap Actions
    fun createCategoryCap(
        categoryId: Long,
        name: String,
        limitMinor: Long,
        pinToBoard: Boolean? = null,
        onCreated: ((CategoryCap) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val created = goalRepository.addCap(categoryId, name, limitMinor, pinToBoard)
            notifyWidgets()
            onCreated?.invoke(created)
        }
    }

    fun togglePinCap(capId: String) {
        viewModelScope.launch {
            goalRepository.togglePinCap(capId)
            notifyWidgets()
        }
    }

    fun deleteCategoryCap(capId: String) {
        viewModelScope.launch {
            goalRepository.deleteCap(capId)
            notifyWidgets()
        }
    }

    fun reorderCaps(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderCaps(fromIndex, toIndex)
            notifyWidgets()
        }
    }

    fun reorderCaps(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderCaps(fromId, toId)
            notifyWidgets()
        }
    }

    // Habit Quit Tracker Actions
    fun createQuitTracker(
        title: String,
        startDateMillis: Long,
        dailyCostMinor: Long,
        pinToBoard: Boolean? = null,
        onCreated: ((QuitTracker) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val created = goalRepository.addQuitTracker(title, startDateMillis, dailyCostMinor, pinToBoard)
            notifyWidgets()
            onCreated?.invoke(created)
        }
    }

    fun resetQuitTracker(trackerId: String) {
        viewModelScope.launch {
            goalRepository.resetQuitTracker(trackerId)
            notifyWidgets()
        }
    }

    fun togglePinQuit(trackerId: String) {
        viewModelScope.launch {
            goalRepository.togglePinQuit(trackerId)
            notifyWidgets()
        }
    }

    fun deleteQuitTracker(trackerId: String) {
        viewModelScope.launch {
            goalRepository.deleteQuitTracker(trackerId)
            notifyWidgets()
        }
    }

    fun reorderQuitTrackers(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderQuitTrackers(fromIndex, toIndex)
            notifyWidgets()
        }
    }

    fun reorderQuitTrackers(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderQuitTrackers(fromId, toId)
            notifyWidgets()
        }
    }

    // Financial Habits (Money Pills)
    fun createHabit(title: String, targetPillAmountMinor: Long) {
        viewModelScope.launch {
            goalRepository.addHabit(title, targetPillAmountMinor)
            notifyWidgets()
        }
    }

    fun toggleHabitToday(habitId: String) {
        viewModelScope.launch {
            goalRepository.toggleHabitToday(habitId)
            notifyWidgets()
        }
    }

    fun togglePinHabit(habitId: String) {
        viewModelScope.launch {
            goalRepository.togglePinHabit(habitId)
            notifyWidgets()
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            goalRepository.deleteHabit(habitId)
            notifyWidgets()
        }
    }

    fun reorderHabits(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            goalRepository.reorderHabits(fromIndex, toIndex)
            notifyWidgets()
        }
    }

    fun reorderHabits(fromId: String, toId: String) {
        viewModelScope.launch {
            goalRepository.reorderHabits(fromId, toId)
            notifyWidgets()
        }
    }

    fun reorderBoardItems(
        fromType: String,
        fromId: String,
        toType: String,
        toId: String,
    ) {
        viewModelScope.launch {
            goalRepository.reorderBoardItems(fromType, fromId, toType, toId)
            notifyWidgets()
        }
    }

    private companion object {
        const val DAY_END = 86_399_999L
    }
}
