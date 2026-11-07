package com.aditya.moneyish.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AddEditUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val note: String = "",
    val date: LocalDate = LocalDate.now(),
    val homeCurrency: String = "INR",
    val loaded: Boolean = true,
) {
    val amountMinor: Long?
        get() = Money.parseToMinor(amountText, homeCurrency)

    val isValid: Boolean
        get() = (amountMinor ?: 0L) > 0L && categoryId != null
}

class AddEditViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
    budgetRepository: com.aditya.moneyish.core.data.BudgetRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState

    /** Live category list for the sheet's chip row (stable seeded IDs from DB). */
    fun categoriesFor(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryRepository.observeByType(type)

    // Keypad card captions: "Income · ₹X this month" / "Spend · ₹Y left".
    private val monthKey = Periods.currentMonthKey()
    private val monthRange = Periods.monthRangeMillis(monthKey)

    val monthIncomeMinor: StateFlow<Long> = transactionRepository
        .observeMonthTotal(TransactionType.INCOME, monthRange.first, monthRange.second)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val monthExpenseMinor: StateFlow<Long> = transactionRepository
        .observeMonthTotal(TransactionType.EXPENSE, monthRange.first, monthRange.second)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val monthBudgetMinor: StateFlow<Long?> = budgetRepository
        .observeForMonth(monthKey)
        .map { it?.amountMinor }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Load home currency once; prefill for a new transaction. */
    fun startNew(defaultType: TransactionType) {
        viewModelScope.launch {
            val currency = settingsRepository.observeHomeCurrency().first()
            _uiState.value = AddEditUiState(
                type = defaultType,
                categoryId = defaultCategoryId(defaultType),
                homeCurrency = currency,
            )
        }
    }

    /** Load an existing transaction for editing. */
    fun startEdit(id: Long) {
        viewModelScope.launch {
            val entity = transactionRepository.byId(id) ?: return@launch
            _uiState.value = AddEditUiState(
                editingId = id,
                type = TransactionType.valueOf(entity.type),
                amountText = formatForEdit(entity.amountMinor, entity.currencyCode),
                categoryId = entity.categoryId,
                note = entity.note.orEmpty(),
                date = Periods.toLocalDate(entity.timestamp),
                homeCurrency = entity.currencyCode,
            )
        }
    }

    fun onTypeChange(type: TransactionType) {
        // Mode switches always carry a sensible default category so a flick
        // can save immediately ("Other" / "Other income"); chips override it.
        _uiState.value = _uiState.value.copy(type = type, categoryId = defaultCategoryId(type))
    }

    fun onAmountChange(text: String) {
        // Keep input sane: digits, one dot, up to fraction digits.
        val currency = _uiState.value.homeCurrency
        val digits = Money.defaultFractionDigits(currency)
        val cleaned = text.filter { it.isDigit() || it == '.' }
        val dotCount = cleaned.count { it == '.' }
        val normalized = if (dotCount > 1) cleaned.dropLast(1) else cleaned
        _uiState.value = _uiState.value.copy(amountText = normalized.take(15 + digits))
    }

    fun onCategoryChange(categoryId: Long) {
        _uiState.value = _uiState.value.copy(categoryId = categoryId)
    }

    fun onNoteChange(note: String) {
        _uiState.value = _uiState.value.copy(note = note.take(200))
    }

    fun onDateChange(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val amount = state.amountMinor
        val categoryId = state.categoryId
        if (amount == null || amount <= 0L || categoryId == null) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = state.editingId?.let { transactionRepository.byId(it) }
            transactionRepository.save(
                TransactionEntity(
                    id = state.editingId ?: 0,
                    type = state.type.name,
                    amountMinor = amount,
                    currencyCode = state.homeCurrency,
                    fxRate = existing?.fxRate,
                    categoryId = categoryId,
                    note = state.note.ifBlank { null },
                    timestamp = Periods.toMillis(state.date),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
            )
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = _uiState.value.editingId ?: return
        viewModelScope.launch {
            transactionRepository.delete(id)
            onDeleted()
        }
    }

    private fun formatForEdit(amountMinor: Long, currencyCode: String): String {
        val digits = Money.defaultFractionDigits(currencyCode)
        val decimal = java.math.BigDecimal(amountMinor).movePointLeft(digits).stripTrailingZeros()
        return decimal.toPlainString().removeSuffix(".")
    }

    /** Creates a user category; null result = duplicate name, keep dialog open. */
    fun addUserCategory(name: String, type: TransactionType, onResult: (Long?) -> Unit) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                onResult(null)
                return@launch
            }
            val id = categoryRepository.addUserCategory(trimmed, type)
            onResult(id.takeIf { it > 0 })
        }
    }

    companion object {
        // Stable seeded IDs used as flick-safe defaults.
        const val DEFAULT_EXPENSE_CATEGORY = 15L // Other
        const val DEFAULT_INCOME_CATEGORY = 101L // Other income

        fun defaultCategoryId(type: TransactionType): Long = when (type) {
            TransactionType.EXPENSE -> DEFAULT_EXPENSE_CATEGORY
            TransactionType.INCOME -> DEFAULT_INCOME_CATEGORY
        }
    }
}
