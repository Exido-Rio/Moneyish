package com.aditya.moneyish.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.export.BackupCodec
import com.aditya.moneyish.core.export.BackupManager
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.notifications.NotificationCaptureLogger
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val homeCurrency: String = "INR",
    val budgetMinor: Long? = null,
    val openingBalanceMinor: Long = 0L,
    val netWorthMinor: Long = 0L,
    val homeRingMode: String = "LEFT_TO_SPEND",
    val autoCaptureEnabled: Boolean = false,
    val readTextEnabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val hideAmountsWidgets: Boolean = false,
    val capturedPackages: Set<String> = emptySet(),
    val defaultCaptureAccount: String = "Bank",
    val totalTransactions: Int = 0,
    val earliestTransactionTimestamp: Long? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val upcomingBill: RecurringBillEntity? = null,
    val upcomingBillDaysLeft: Int = 0,
)

class SettingsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val recurringBillRepository: RecurringBillRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val currentMonthKey = Periods.currentMonthKey()

    init {
        viewModelScope.launch {
            combine(
                settingsRepository.observeHomeCurrency(),
                budgetRepository.observeForMonth(currentMonthKey),
                settingsRepository.observeOpeningBalanceMinor(),
                settingsRepository.observeHomeRingMode(),
            ) { currency, budget, opening, ringMode ->
                _uiState.update {
                    it.copy(
                        homeCurrency = currency,
                        budgetMinor = budget?.amountMinor,
                        openingBalanceMinor = opening,
                        homeRingMode = ringMode,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            combine(
                transactionRepository.observeAllTimeTotal(TransactionType.INCOME),
                transactionRepository.observeAllTimeTotal(TransactionType.EXPENSE),
                settingsRepository.observeOpeningBalanceMinor(),
            ) { income, expense, opening ->
                income - expense + opening
            }.collect { netWorth ->
                _uiState.update { it.copy(netWorthMinor = netWorth) }
            }
        }

        viewModelScope.launch {
            combine(
                settingsRepository.observeAutoCaptureEnabled(),
                settingsRepository.observeReadTextEnabled(),
                settingsRepository.observeRemindersEnabled(),
                settingsRepository.observeHideAmountsWidgets(),
            ) { capture, readText, reminders, hideWidgets ->
                _uiState.update {
                    it.copy(
                        autoCaptureEnabled = capture,
                        readTextEnabled = readText,
                        remindersEnabled = reminders,
                        hideAmountsWidgets = hideWidgets,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            combine(
                settingsRepository.observeCapturedPackages(),
                settingsRepository.observeDefaultCaptureAccount(),
            ) { packages, account ->
                _uiState.update {
                    it.copy(
                        capturedPackages = packages,
                        defaultCaptureAccount = account,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            combine(
                transactionRepository.observeCount(),
                transactionRepository.observeEarliestTimestamp(),
                categoryRepository.observeAll(),
            ) { count, earliest, cats ->
                _uiState.update {
                    it.copy(
                        totalTransactions = count,
                        earliestTransactionTimestamp = earliest,
                        categories = cats,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            recurringBillRepository.observeAll().collect { bills ->
                val today = LocalDate.now()
                val dayNow = today.dayOfMonth
                val ym = YearMonth.of(today.year, today.month)
                val daysInMonth = ym.lengthOfMonth()

                val unpaidBills = bills.filter { it.lastPaidMonthKey != currentMonthKey }
                val sortedUpcoming = unpaidBills.sortedBy { bill ->
                    val diff = bill.dueDayOfMonth - dayNow
                    if (diff >= 0) diff else (diff + daysInMonth)
                }
                val next = sortedUpcoming.firstOrNull() ?: bills.firstOrNull()
                val daysLeft = if (next != null) {
                    val diff = next.dueDayOfMonth - dayNow
                    if (diff >= 0) diff else (diff + daysInMonth)
                } else {
                    0
                }

                _uiState.update {
                    it.copy(
                        recurringBills = bills,
                        upcomingBill = next,
                        upcomingBillDaysLeft = daysLeft,
                    )
                }
            }
        }
    }

    fun setHomeCurrency(code: String) {
        viewModelScope.launch {
            settingsRepository.setHomeCurrency(code)
        }
    }

    fun setMonthlyBudget(amountMinor: Long) {
        viewModelScope.launch {
            val currency = _uiState.value.homeCurrency
            budgetRepository.setBudget(currentMonthKey, amountMinor, currency)
        }
    }

    fun setOpeningBalance(amountMinor: Long) {
        viewModelScope.launch {
            settingsRepository.setOpeningBalanceMinor(amountMinor)
        }
    }

    fun setHomeRingMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setHomeRingMode(mode)
        }
    }

    fun setAutoCaptureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoCaptureEnabled(enabled)
        }
    }

    fun setReadTextEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReadTextEnabled(enabled)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRemindersEnabled(enabled)
        }
    }

    fun setHideAmountsWidgets(hide: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHideAmountsWidgets(hide)
        }
    }

    fun addCapturedPackage(pkg: String) {
        viewModelScope.launch {
            settingsRepository.addCapturedPackage(pkg)
        }
    }

    fun removeCapturedPackage(pkg: String) {
        viewModelScope.launch {
            settingsRepository.removeCapturedPackage(pkg)
        }
    }

    fun setDefaultCaptureAccount(account: String) {
        viewModelScope.launch {
            settingsRepository.setDefaultCaptureAccount(account)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            transactionRepository.delete(id)
            NotificationCaptureLogger.markDeleted(id)
        }
    }

    fun addRecurringBill(
        title: String,
        amountMinor: Long,
        dueDay: Int,
        categoryId: Long = 6L,
        account: String = "Bank",
    ) {
        viewModelScope.launch {
            recurringBillRepository.save(
                RecurringBillEntity(
                    id = 0,
                    title = title.trim(),
                    amountMinor = amountMinor,
                    dueDayOfMonth = dueDay.coerceIn(1, 31),
                    categoryId = categoryId,
                    accountName = account,
                ),
            )
        }
    }

    fun deleteRecurringBill(id: Long) {
        viewModelScope.launch {
            recurringBillRepository.delete(id)
        }
    }

    fun markRecurringBillPaid(bill: RecurringBillEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val currency = _uiState.value.homeCurrency
            recurringBillRepository.markPaid(bill, currentMonthKey, currency)
            onDone()
        }
    }

    fun addCategory(name: String, type: TransactionType, icon: String?, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val id = categoryRepository.addUserCategory(name, type, icon)
            onComplete(id != -1L)
        }
    }

    fun exportBackup(
        context: Context,
        uri: Uri,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val backup = backupManager.buildBackup()
                val json = BackupCodec.encode(backup)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Failed to open output stream")
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to export backup")
            }
        }
    }

    fun importBackup(
        context: Context,
        uri: Uri,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.reader().readText()
                    } ?: error("Failed to open input stream")
                }
                backupManager.restore(json)
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to import backup")
            }
        }
    }

    fun wipeAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            backupManager.wipeAll()
            onComplete()
        }
    }
}

