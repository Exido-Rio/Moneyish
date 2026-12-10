package com.aditya.moneyish.feature.onboarding

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.database.BudgetDao
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.database.TransactionDao
import com.aditya.moneyish.core.export.BackupManager
import com.aditya.moneyish.core.money.Periods
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OnboardingUiState(
    val resolved: Boolean = false,
    val completed: Boolean = false,
    val homeCurrency: String = SettingKeys.DEFAULT_HOME_CURRENCY,
    val themeMode: String = "DARK",
    val liquidGlassEnabled: Boolean = false,
    val currentBudgetMinor: Long? = null,
    val openingBalanceMinor: Long = 0L,
    val isRestoring: Boolean = false,
)

class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val budgetRepository: BudgetRepository,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val currentMonthKey = Periods.currentMonthKey()
    private val _resolved = MutableStateFlow(false)
    private val _isRestoring = MutableStateFlow(false)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val alreadyFlagged = settingsRepository.isOnboardingCompletedOnce()
            if (!alreadyFlagged) {
                val hasExistingData = transactionDao.count() > 0 || budgetDao.all().isNotEmpty()
                if (hasExistingData) {
                    settingsRepository.setOnboardingCompleted(true)
                }
            }
            _resolved.value = true
        }
    }

    val uiState: StateFlow<OnboardingUiState> = combine(
        _resolved,
        settingsRepository.observeOnboardingCompleted(),
        settingsRepository.observeHomeCurrency(),
        settingsRepository.observeThemeMode(),
        settingsRepository.observeLiquidGlassEnabled(),
        budgetRepository.observeForMonth(currentMonthKey),
        settingsRepository.observeOpeningBalanceMinor(),
        _isRestoring,
    ) { values: Array<*> ->
        OnboardingUiState(
            resolved = values[0] as Boolean,
            completed = values[1] as Boolean,
            homeCurrency = values[2] as String,
            themeMode = values[3] as String,
            liquidGlassEnabled = values[4] as Boolean,
            currentBudgetMinor = (values[5] as com.aditya.moneyish.core.database.MonthlyBudgetEntity?)?.amountMinor,
            openingBalanceMinor = values[6] as Long,
            isRestoring = values[7] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = OnboardingUiState(),
    )

    fun setHomeCurrency(code: String) {
        viewModelScope.launch {
            settingsRepository.setHomeCurrency(code)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setLiquidGlassEnabled(enabled)
        }
    }

    fun skipOnboarding(isReplay: Boolean, onDone: () -> Unit) {
        if (isReplay) {
            onDone()
            return
        }
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            onDone()
        }
    }

    fun completeOnboarding(
        currencyCode: String,
        budgetMinor: Long?,
        openingBalanceMinor: Long?,
        isReplay: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            settingsRepository.setHomeCurrency(currencyCode)
            if (budgetMinor != null && budgetMinor > 0L) {
                budgetRepository.setBudget(currentMonthKey, budgetMinor, currencyCode)
            }
            if (openingBalanceMinor != null) {
                settingsRepository.setOpeningBalanceMinor(openingBalanceMinor)
            }
            if (!isReplay) {
                settingsRepository.setOnboardingCompleted(true)
            }
            onDone()
        }
    }

    fun restoreBackup(
        context: Context,
        uri: Uri,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _isRestoring.value = true
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.reader().readText()
                    } ?: error("Failed to open backup file")
                }
                backupManager.restore(json)
                settingsRepository.setOnboardingCompleted(true)
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to restore backup")
            } finally {
                _isRestoring.value = false
            }
        }
    }
}
