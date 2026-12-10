package com.aditya.moneyish.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.export.AutoBackupManager
import com.aditya.moneyish.core.export.AutoBackupSnapshot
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
    val categories: List<CategoryEntity> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val upcomingBill: RecurringBillEntity? = null,
    val upcomingBillDaysLeft: Int = 0,
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSeconds: Int = 0,
    val billReminderDaysAhead: Int = 2,
    val billReminderLateAlert: Boolean = true,
    val themeMode: String = "DARK",
    val stickyNotesRail: String = "RIGHT",
    val goalsCount: Int = 0,
    val activeGoalTitle: String? = null,
    val activeGoalProgress: Int = 0,
    val topCategoryName: String? = null,
    val topCategorySpendMinor: Long = 0L,
    val todaySpendMinor: Long = 0L,
    val lastBackupTimestamp: Long? = null,
    val autoBackupEnabled: Boolean = true,
    val autoBackupSnapshots: List<AutoBackupSnapshot> = emptyList(),
    val liquidGlassEnabled: Boolean = false,
    val liquidGlassConfig: com.aditya.moneyish.core.design.LiquidGlassConfig = com.aditya.moneyish.core.design.LiquidGlassConfig(),
)

class SettingsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val recurringBillRepository: RecurringBillRepository,
    private val goalRepository: GoalRepository,
    private val autoBackupManager: AutoBackupManager? = null,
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
                settingsRepository.observeAppLockEnabled(),
            ) { capture, readText, reminders, hideWidgets, appLock ->
                _uiState.update {
                    it.copy(
                        autoCaptureEnabled = capture,
                        readTextEnabled = readText,
                        remindersEnabled = reminders,
                        hideAmountsWidgets = hideWidgets,
                        appLockEnabled = appLock,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            settingsRepository.observeLastBackupTimestamp().collect { ts ->
                _uiState.update { it.copy(lastBackupTimestamp = ts) }
            }
        }

        viewModelScope.launch {
            settingsRepository.observeAutoBackupEnabled().collect { enabled ->
                _uiState.update { it.copy(autoBackupEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.observeLiquidGlassConfig().collect { cfg ->
                _uiState.update {
                    it.copy(
                        liquidGlassEnabled = cfg.enabled,
                        liquidGlassConfig = cfg,
                    )
                }
            }
        }

        refreshSnapshots()

        viewModelScope.launch {
            settingsRepository.observeAppLockTimeoutSeconds().collect { timeout ->
                _uiState.update { it.copy(appLockTimeoutSeconds = timeout) }
            }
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
                categoryRepository.observeAll(),
            ) { count, cats ->
                _uiState.update {
                    it.copy(
                        totalTransactions = count,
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

        viewModelScope.launch {
            combine(
                settingsRepository.observeBillReminderDaysAhead(),
                settingsRepository.observeBillReminderLateAlert(),
                settingsRepository.observeThemeMode(),
                settingsRepository.observeStickyNotesRail(),
            ) { daysAhead, lateAlert, theme, rail ->
                _uiState.update {
                    it.copy(
                        billReminderDaysAhead = daysAhead,
                        billReminderLateAlert = lateAlert,
                        themeMode = theme,
                        stickyNotesRail = rail,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            goalRepository.observeGoals().collect { goals ->
                val activeGoal = goals.firstOrNull()
                val progress = activeGoal?.progressPercent ?: 0
                _uiState.update {
                    it.copy(
                        goalsCount = goals.size,
                        activeGoalTitle = activeGoal?.name,
                        activeGoalProgress = progress,
                    )
                }
            }
        }

        viewModelScope.launch {
            val range = Periods.monthRangeMillis(currentMonthKey)
            combine(
                transactionRepository.observeCategoryTotals(range.first, range.second),
                categoryRepository.observeAll(),
            ) { catTotals, cats ->
                val topSpend = catTotals.maxByOrNull { it.totalMinor }
                val topCatName = topSpend?.let { ts -> cats.find { it.id == ts.categoryId }?.name }
                _uiState.update {
                    it.copy(
                        topCategoryName = topCatName,
                        topCategorySpendMinor = topSpend?.totalMinor ?: 0L,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            val todayStart = Periods.toMillis(LocalDate.now())
            val todayEnd = todayStart + 86_399_999L
            transactionRepository.observeMonthTotal(TransactionType.EXPENSE, todayStart, todayEnd).collect { todaySpend ->
                _uiState.update { it.copy(todaySpendMinor = todaySpend) }
            }
        }
    }

    fun setBillReminderDaysAhead(days: Int) {
        viewModelScope.launch {
            settingsRepository.setBillReminderDaysAhead(days)
        }
    }

    fun setBillReminderLateAlert(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBillReminderLateAlert(enabled)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val updated = _uiState.value.liquidGlassConfig.copy(enabled = enabled).clamped()
            settingsRepository.setLiquidGlassConfig(updated)
            _uiState.update {
                it.copy(
                    liquidGlassEnabled = enabled,
                    liquidGlassConfig = updated,
                )
            }
        }
    }

    fun updateLiquidGlassConfig(
        transform: (com.aditya.moneyish.core.design.LiquidGlassConfig) -> com.aditya.moneyish.core.design.LiquidGlassConfig,
    ) {
        viewModelScope.launch {
            val updated = transform(_uiState.value.liquidGlassConfig).clamped()
            settingsRepository.setLiquidGlassConfig(updated)
            _uiState.update {
                it.copy(
                    liquidGlassEnabled = updated.enabled,
                    liquidGlassConfig = updated,
                )
            }
        }
    }

    fun applyLiquidGlassPreset(preset: com.aditya.moneyish.core.design.GlassPreset) {
        val current = _uiState.value.liquidGlassConfig
        val updated = com.aditya.moneyish.core.design.LiquidGlassConfig.forPreset(
            preset = preset,
            enabled = current.enabled,
            ambientMode = current.ambientMode,
            backdropStyle = current.backdropStyle,
        )
        viewModelScope.launch {
            settingsRepository.setLiquidGlassConfig(updated)
            _uiState.update { it.copy(liquidGlassConfig = updated) }
        }
    }

    fun resetLiquidGlassDefaults() {
        val updated = com.aditya.moneyish.core.design.LiquidGlassConfig(
            enabled = _uiState.value.liquidGlassEnabled,
        )
        viewModelScope.launch {
            settingsRepository.setLiquidGlassConfig(updated)
            _uiState.update { it.copy(liquidGlassConfig = updated) }
        }
    }

    fun setStickyNotesRail(side: String) {
        viewModelScope.launch {
            settingsRepository.setStickyNotesRail(side)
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

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAppLockEnabled(enabled)
        }
    }

    fun setAppLockTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.setAppLockTimeoutSeconds(seconds)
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

    fun cleanLegacyCapturedNotes(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = transactionRepository.cleanLegacyCapturedNotes { raw ->
                com.aditya.moneyish.core.notifications.PaymentNotificationParser.scrubCapturedNote(raw)
            }
            onDone(count)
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

    fun addUserCategory(name: String, type: TransactionType, icon: String?, onResult: (Long?) -> Unit) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                onResult(null)
                return@launch
            }
            val id = categoryRepository.addUserCategory(trimmed, type, icon)
            onResult(id.takeIf { it > 0 })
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
                settingsRepository.setLastBackupTimestamp(System.currentTimeMillis())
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

    fun refreshSnapshots() {
        val snapshots = autoBackupManager?.listSnapshots() ?: emptyList()
        _uiState.update { it.copy(autoBackupSnapshots = snapshots) }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoBackupEnabled(enabled)
            _uiState.update { it.copy(autoBackupEnabled = enabled) }
        }
    }

    fun createAutoBackupNow(onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val mgr = autoBackupManager ?: error("Auto-backup is not available")
                val result = mgr.performAutoBackup()
                result.fold(
                    onSuccess = { snapshot ->
                        refreshSnapshots()
                        onSuccess("Encrypted backup saved (${snapshot.transactionCount} entries)")
                    },
                    onFailure = { error ->
                        onError(error.localizedMessage ?: "Failed to create auto-backup")
                    },
                )
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to create auto-backup")
            }
        }
    }

    fun restoreAutoBackup(file: java.io.File, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val mgr = autoBackupManager ?: error("Auto-backup is not available")
                val result = mgr.restoreSnapshot(file)
                result.fold(
                    onSuccess = {
                        refreshSnapshots()
                        onSuccess()
                    },
                    onFailure = { error ->
                        onError(error.localizedMessage ?: "Failed to restore snapshot")
                    },
                )
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to restore snapshot")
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

