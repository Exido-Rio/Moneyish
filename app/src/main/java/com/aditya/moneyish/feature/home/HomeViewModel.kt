package com.aditya.moneyish.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.MonthlyBudgetEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.export.BackupCodec
import com.aditya.moneyish.core.export.BackupManager
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.money.SafeToSpendCalculation
import com.aditya.moneyish.core.money.SafeToSpendCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

data class CategorySpendingSummary(
    val category: CategoryEntity,
    val totalMinor: Long,
    val count: Int,
    val fraction: Float,
)

data class HomeUiState(
    val loading: Boolean = true,
    val monthKey: String = Periods.currentMonthKey(),
    val monthTitle: String = "",
    val homeCurrency: String = "INR",
    val budgetMinor: Long? = null,
    val spentMinor: Long = 0L,
    val everydaySpendMinor: Long = 0L,
    val oneOffSpendMinor: Long = 0L,
    val spentTodayMinor: Long = 0L,
    val balanceMinor: Long = 0L,
    val daysLeftInMonth: Int = 0,
    val recent: List<TransactionWithCategory> = emptyList(),
    val monthTransactions: List<TransactionWithCategory> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val upcomingBill: RecurringBillEntity? = null,
    val upcomingBillDaysLeft: Int = 0,
    val unpaidBillsThisMonthMinor: Long = 0L,
    val safeToSpendCalculation: SafeToSpendCalculation? = null,
    val allBills: List<RecurringBillEntity> = emptyList(),
) {
    /** May go negative; the UI shows negative values in the spend (coral) token. */
    val leftToSpendMinor: Long? get() = budgetMinor?.minus(everydaySpendMinor)

    /** everydaySpend/budget; null when no budget set. May exceed 1f. */
    val budgetFraction: Float?
        get() = budgetMinor?.takeIf { it > 0 }?.let { everydaySpendMinor.toFloat() / it }

    val monthExpenses: List<TransactionWithCategory>
        get() = monthTransactions.filter { it.transaction.type == TransactionType.EXPENSE.name && it.transaction.amountMinor > 0 }

    val categorySummaries: List<CategorySpendingSummary>
        get() {
            val total = spentMinor.toFloat().coerceAtLeast(1f)
            return monthExpenses.groupBy { it.category.id }
                .map { (_, items) ->
                    val sum = items.sumOf { it.transaction.amountMinor }
                    CategorySpendingSummary(
                        category = items.first().category,
                        totalMinor = sum,
                        count = items.size,
                        fraction = (sum.toFloat() / total).coerceIn(0f, 1f),
                    )
                }
                .sortedByDescending { it.totalMinor }
        }

    val biggestExpenses: List<TransactionWithCategory>
        get() = monthExpenses.sortedByDescending { it.transaction.amountMinor }
}

/**
 * Balance = opening balance (user-entered, default 0) + all income − all
 * spend. (Called "Balance" for v1; renamed Net Worth when accounts exist.)
 */
class HomeViewModel(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val recurringBillRepository: RecurringBillRepository,
) : ViewModel() {

    private val monthKey = Periods.currentMonthKey()
    private val monthRange = Periods.monthRangeMillis(monthKey)
    private val _dateTick = MutableStateFlow(LocalDate.now())

    fun refreshDate() {
        val now = LocalDate.now()
        if (_dateTick.value != now) {
            _dateTick.value = now
        }
    }

    init {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val nextMidnight = LocalDate.now().plusDays(1).atStartOfDay()
                val delayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1000L) + 500L
                delay(delayMillis)
                _dateTick.value = LocalDate.now()
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        transactionRepository.observeRecent(limit = 50),
        transactionRepository.observeMonthTotal(TransactionType.EXPENSE, monthRange.first, monthRange.second),
        transactionRepository.observeAllTimeTotal(TransactionType.INCOME),
        transactionRepository.observeAllTimeTotal(TransactionType.EXPENSE),
        budgetRepository.observeForMonth(monthKey),
        settingsRepository.observeHomeCurrency(),
        settingsRepository.observeOpeningBalanceMinor(),
        categoryRepository.observeByType(TransactionType.EXPENSE),
        recurringBillRepository.observeAll(),
        transactionRepository.observeBetweenWithCategory(monthRange.first, monthRange.second),
        _dateTick,
    ) { values: Array<*> ->
        val today = values[10] as LocalDate
        val todayStart = Periods.toMillis(today)
        val todayEnd = todayStart + 86_399_999L
        val ym = YearMonth.of(today.year, today.month)
        val daysInMonth = ym.lengthOfMonth()
        val daysLeftInMonth = daysInMonth - today.dayOfMonth + 1

        val bills = values[8] as List<RecurringBillEntity>
        val unpaid = bills.filter { it.lastPaidMonthKey != monthKey }
        val unpaidThisMonth = unpaid.filter { it.dueDayOfMonth <= daysInMonth }
        val unpaidBillsThisMonthMinor = unpaidThisMonth.sumOf { it.amountMinor }
        val overdueBills = unpaid.filter { it.dueDayOfMonth < today.dayOfMonth }.sortedBy { it.dueDayOfMonth }
        val upcomingBills = unpaid.filter { it.dueDayOfMonth >= today.dayOfMonth }.sortedBy { it.dueDayOfMonth }

        val (next, daysLeft) = when {
            overdueBills.isNotEmpty() -> {
                val bill = overdueBills.first()
                bill to (bill.dueDayOfMonth - today.dayOfMonth) // negative: overdue by X calendar days
            }
            upcomingBills.isNotEmpty() -> {
                val bill = upcomingBills.first()
                bill to (bill.dueDayOfMonth - today.dayOfMonth) // >= 0: upcoming within current month
            }
            bills.isNotEmpty() -> {
                val bill = bills.minByOrNull { it.dueDayOfMonth }!!
                val daysUntilNextMonth = (daysInMonth - today.dayOfMonth) + bill.dueDayOfMonth
                bill to daysUntilNextMonth
            }
            else -> null to 0
        }

        val monthTx = values[9] as List<TransactionWithCategory>
        val breakdown = com.aditya.moneyish.core.money.SpendBreakdownCalculator.calculate(monthTx)
        val spentToday = monthTx
            .filter { it.transaction.type == TransactionType.EXPENSE.name && it.transaction.timestamp in todayStart..todayEnd }
            .sumOf { it.transaction.amountMinor }

        val budgetEntity = values[4] as MonthlyBudgetEntity?
        val safeSpendCalc = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = budgetEntity?.amountMinor,
            monthTransactions = monthTx,
            bills = bills,
            startOfTodayMillis = todayStart,
            daysLeftIncludingToday = daysLeftInMonth,
            daysInMonth = daysInMonth,
            currentMonthKey = monthKey,
        )

        HomeUiState(
            loading = false,
            monthKey = monthKey,
            monthTitle = Periods.formatMonthTitle(monthKey),
            recent = values[0] as List<TransactionWithCategory>,
            spentMinor = values[1] as Long,
            everydaySpendMinor = breakdown.everydaySpend,
            oneOffSpendMinor = breakdown.oneOffSpend,
            balanceMinor = (values[2] as Long) - (values[3] as Long) + (values[6] as Long),
            budgetMinor = budgetEntity?.amountMinor,
            homeCurrency = values[5] as String,
            spentTodayMinor = spentToday,
            daysLeftInMonth = daysLeftInMonth,
            expenseCategories = values[7] as List<CategoryEntity>,
            upcomingBill = next,
            upcomingBillDaysLeft = daysLeft,
            unpaidBillsThisMonthMinor = unpaidBillsThisMonthMinor,
            safeToSpendCalculation = safeSpendCalc,
            allBills = bills,
            monthTransactions = monthTx,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(loading = true))

    /** True once the initial local Room database snapshot has emitted. */
    val isDataReady: StateFlow<Boolean> = uiState
        .map { !it.loading }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setBudget(monthKey: String, amountMinor: Long, currencyCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            budgetRepository.setBudget(monthKey, amountMinor, currencyCode)
            onDone()
        }
    }

    fun deleteTransaction(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            transactionRepository.delete(id)
            onDone()
        }
    }

    fun clearCaptureFlag(id: Long) {
        viewModelScope.launch {
            transactionRepository.clearCaptureFlag(id)
        }
    }

    fun excludeSelfTransfer(id: Long) {
        viewModelScope.launch {
            transactionRepository.setOneOffAndClearFlag(id, true)
        }
    }

    private val markingBillIds = mutableSetOf<Long>()

    fun markBillPaid(bill: RecurringBillEntity, onDone: (Long) -> Unit = {}) {
        if (markingBillIds.contains(bill.id)) return
        markingBillIds.add(bill.id)
        viewModelScope.launch {
            try {
                val txId = recurringBillRepository.markPaid(bill, monthKey, uiState.value.homeCurrency)
                onDone(txId)
            } finally {
                markingBillIds.remove(bill.id)
            }
        }
    }

    fun unmarkBillPaid(billId: Long, previousMonthKey: String?, transactionId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            recurringBillRepository.unmarkPaid(billId, previousMonthKey, transactionId)
            onDone()
        }
    }

    fun addRecurringBill(
        title: String,
        amountMinor: Long,
        dueDay: Int,
        countForCurrentMonth: Boolean = false,
        categoryId: Long = 6L,
        account: String = "Bank",
    ) {
        viewModelScope.launch {
            val clampedDay = dueDay.coerceIn(1, 31)
            val initialPaidKey = RecurringBillRepository.initialLastPaidMonthKeyForNewBill(
                dueDayOfMonth = clampedDay,
                countForCurrentMonth = countForCurrentMonth,
            )
            recurringBillRepository.save(
                RecurringBillEntity(
                    id = 0,
                    title = title.trim(),
                    amountMinor = amountMinor,
                    dueDayOfMonth = clampedDay,
                    categoryId = categoryId,
                    accountName = account,
                    lastPaidMonthKey = initialPaidKey,
                ),
            )
        }
    }

    /** Builds the backup JSON content (written to a SAF uri by the UI). */
    suspend fun exportJson(): String = backupManager.buildBackup().let { BackupCodec.encode(it) }

    /** Restores from backup JSON text (read from a SAF uri by the UI). */
    suspend fun importJson(text: String) = backupManager.restore(text)

    /** Wipes all user data (seeded categories stay). */
    suspend fun wipeAll() = backupManager.wipeAll()
}
