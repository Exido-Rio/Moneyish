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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MessageItem(
    val message: String,
    val categoryId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
)

data class AddEditUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val note: String = "",
    val originalTimestamp: Long? = null,
    val selectedDateTime: java.time.LocalDateTime = java.time.LocalDateTime.now(),
    val useCurrentDateTime: Boolean = true,
    val homeCurrency: String = "INR",
    val isOneOff: Boolean = false,
    val loaded: Boolean = true,
) {
    val date: LocalDate
        get() = selectedDateTime.toLocalDate()

    val amountMinor: Long?
        get() = Money.parseToMinor(amountText, homeCurrency)

    val isValid: Boolean
        get() = (amountMinor ?: 0L) > 0L
}

class AddEditViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
    budgetRepository: com.aditya.moneyish.core.data.BudgetRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState

    private val savedCategoryByType = mutableMapOf<TransactionType, Long?>()
    private val customMessages = MutableStateFlow<List<MessageItem>>(emptyList())

    private val defaultMessages = listOf(
        MessageItem("Wifi", categoryId = 6L, type = TransactionType.EXPENSE),
        MessageItem("Masala", categoryId = 1L, type = TransactionType.EXPENSE),
        MessageItem("Coffee", categoryId = 1L, type = TransactionType.EXPENSE),
        MessageItem("Groceries", categoryId = 1L, type = TransactionType.EXPENSE),
        MessageItem("Uber", categoryId = 3L, type = TransactionType.EXPENSE),
        MessageItem("Medicine", categoryId = 4L, type = TransactionType.EXPENSE),
        MessageItem("Salary", categoryId = 100L, type = TransactionType.INCOME),
        MessageItem("Freelance", categoryId = 100L, type = TransactionType.INCOME),
        MessageItem("Gift", categoryId = 100L, type = TransactionType.INCOME),
        MessageItem("Cashback", categoryId = 100L, type = TransactionType.INCOME),
    )

    fun messagesFor(type: TransactionType): Flow<List<MessageItem>> =
        combine(
            customMessages,
            transactionRepository.observeRecentNotes(),
        ) { customs, recents ->
            val result = mutableListOf<MessageItem>()
            val seen = mutableSetOf<String>()

            // 1. Manually added custom messages (most recent first)
            customs.filter { it.type == type }.reversed().forEach { item ->
                val key = item.message.lowercase().trim()
                if (seen.add(key)) result.add(item)
            }

            // 2. Historical transaction notes
            recents.filter { it.type == type.name }.forEach { note ->
                val key = note.note.lowercase().trim()
                if (seen.add(key)) {
                    result.add(
                        MessageItem(
                            message = note.note.trim(),
                            categoryId = note.categoryId,
                            type = type,
                        ),
                    )
                }
            }

            // 3. Fallback curated defaults
            defaultMessages.filter { it.type == type }.forEach { item ->
                val key = item.message.lowercase().trim()
                if (seen.add(key)) result.add(item)
            }

            result
        }

    fun selectMessage(item: MessageItem) {
        if (_uiState.value.note == item.message) {
            _uiState.value = _uiState.value.copy(note = "")
        } else {
            val nextCategory = item.categoryId ?: _uiState.value.categoryId
            savedCategoryByType[_uiState.value.type] = nextCategory
            _uiState.value = _uiState.value.copy(
                note = item.message,
                categoryId = nextCategory,
            )
        }
    }

    fun addCustomMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val currentType = _uiState.value.type
        val item = MessageItem(
            message = trimmed,
            categoryId = _uiState.value.categoryId,
            type = currentType,
        )
        customMessages.value = customMessages.value + item
        _uiState.value = _uiState.value.copy(note = trimmed)
    }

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

    val monthEverydayExpenseMinor: StateFlow<Long> = transactionRepository
        .observeBetween(monthRange.first, monthRange.second)
        .map { txs ->
            txs.filter { it.type == TransactionType.EXPENSE.name && !it.isOneOff && it.amountMinor > 0L }
                .sumOf { it.amountMinor }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val monthBudgetMinor: StateFlow<Long?> = budgetRepository
        .observeForMonth(monthKey)
        .map { it?.amountMinor }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Load home currency once; prefill for a new transaction. */
    fun startNew(defaultType: TransactionType) {
        savedCategoryByType.clear()
        viewModelScope.launch {
            val currency = settingsRepository.observeHomeCurrency().first()
            val now = java.time.LocalDateTime.now()
            _uiState.value = AddEditUiState(
                type = defaultType,
                categoryId = null,
                originalTimestamp = null,
                selectedDateTime = now,
                useCurrentDateTime = true,
                homeCurrency = currency,
            )
        }
    }

    /** Load an existing transaction for editing. Defaults to updating current date and time! */
    fun startEdit(id: Long) {
        savedCategoryByType.clear()
        viewModelScope.launch {
            val entity = transactionRepository.byId(id) ?: return@launch
            val txType = TransactionType.valueOf(entity.type)
            savedCategoryByType[txType] = entity.categoryId
            val now = java.time.LocalDateTime.now()
            _uiState.value = AddEditUiState(
                editingId = id,
                type = txType,
                amountText = formatForEdit(entity.amountMinor, entity.currencyCode),
                categoryId = entity.categoryId,
                note = entity.note.orEmpty(),
                originalTimestamp = entity.timestamp,
                selectedDateTime = now, // Defaults to current date and time
                useCurrentDateTime = true, // By default updates to now!
                homeCurrency = entity.currencyCode,
                isOneOff = entity.isOneOff,
            )
        }
    }

    fun onTypeChange(type: TransactionType) {
        val current = _uiState.value
        if (current.type != type) {
            savedCategoryByType[current.type] = current.categoryId
            val restoredCategoryId = savedCategoryByType[type]
            _uiState.value = current.copy(
                type = type,
                categoryId = restoredCategoryId,
            )
        }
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
        savedCategoryByType[_uiState.value.type] = categoryId
        _uiState.value = _uiState.value.copy(categoryId = categoryId)
    }

    /** Selects a category belonging to [categoryType] and aligns the active transaction side. */
    fun selectCategoryForType(categoryId: Long, categoryType: TransactionType) {
        val current = _uiState.value
        if (current.type != categoryType) {
            savedCategoryByType[current.type] = current.categoryId
        }
        savedCategoryByType[categoryType] = categoryId
        _uiState.value = current.copy(
            type = categoryType,
            categoryId = categoryId,
        )
    }

    /** Clears entered amount & note for rapid multi-entry while keeping currency & date. */
    fun resetForNextEntry(defaultType: TransactionType = _uiState.value.type) {
        val current = _uiState.value
        savedCategoryByType.clear()
        _uiState.value = AddEditUiState(
            type = defaultType,
            categoryId = null,
            note = "",
            amountText = "",
            originalTimestamp = null,
            selectedDateTime = current.selectedDateTime,
            useCurrentDateTime = current.useCurrentDateTime,
            homeCurrency = current.homeCurrency,
            isOneOff = false,
        )
    }

    /** Reverts a just-saved transaction (for inline Undo) and restores its card state. */
    fun undoSavedTransaction(savedId: Long, restoredState: AddEditUiState, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            transactionRepository.delete(savedId)
            savedCategoryByType[restoredState.type] = restoredState.categoryId
            _uiState.value = restoredState
            onRestored()
        }
    }

    fun onNoteChange(note: String) {
        _uiState.value = _uiState.value.copy(note = note.take(200))
    }

    fun setUseCurrentDateTime(useCurrent: Boolean) {
        if (useCurrent) {
            _uiState.value = _uiState.value.copy(
                useCurrentDateTime = true,
                selectedDateTime = java.time.LocalDateTime.now(),
            )
        } else {
            val orig = _uiState.value.originalTimestamp
            val restored = if (orig != null) {
                java.time.LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(orig),
                    java.time.ZoneId.systemDefault(),
                )
            } else {
                _uiState.value.selectedDateTime
            }
            _uiState.value = _uiState.value.copy(
                useCurrentDateTime = false,
                selectedDateTime = restored,
            )
        }
    }

    fun onDateChange(date: LocalDate) {
        val current = _uiState.value.selectedDateTime
        _uiState.value = _uiState.value.copy(
            useCurrentDateTime = false,
            selectedDateTime = current.withYear(date.year).withMonth(date.monthValue).withDayOfMonth(date.dayOfMonth),
        )
    }

    fun onTimeChange(hour: Int, minute: Int) {
        val current = _uiState.value.selectedDateTime
        _uiState.value = _uiState.value.copy(
            useCurrentDateTime = false,
            selectedDateTime = current.withHour(hour).withMinute(minute),
        )
    }

    fun onDateTimeChange(dateTime: java.time.LocalDateTime) {
        _uiState.value = _uiState.value.copy(
            useCurrentDateTime = false,
            selectedDateTime = dateTime,
        )
    }

    fun addNudgeAmount(deltaRupees: Long) {
        val currentMinor = _uiState.value.amountMinor ?: 0L
        val newMinor = currentMinor + (deltaRupees * 100L)
        _uiState.value = _uiState.value.copy(
            amountText = formatForEdit(newMinor, _uiState.value.homeCurrency),
        )
    }

    fun save(overrideType: TransactionType? = null, onSaved: (Long) -> Unit = {}) {
        val state = _uiState.value
        val amount = state.amountMinor
        if (amount == null || amount <= 0L) return
        val finalType = overrideType ?: state.type
        val resolvedCategoryId = if (overrideType != null && overrideType != state.type) {
            savedCategoryByType[finalType]
        } else {
            state.categoryId
        }
        val categoryId = resolvedCategoryId ?: defaultCategoryId(finalType)
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = state.editingId?.let { transactionRepository.byId(it) }

            // By default use current date & time (now); if editing an old record and user kept original or custom, use that.
            val effectiveTimestamp = if (state.useCurrentDateTime) {
                now
            } else {
                state.selectedDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            }

            val savedId = transactionRepository.save(
                TransactionEntity(
                    id = state.editingId ?: 0,
                    type = finalType.name,
                    amountMinor = amount,
                    currencyCode = state.homeCurrency,
                    fxRate = existing?.fxRate,
                    categoryId = categoryId,
                    note = state.note.ifBlank { null },
                    timestamp = effectiveTimestamp,
                    source = existing?.source ?: "MANUAL",
                    externalRef = existing?.externalRef,
                    utrRef = existing?.utrRef,
                    captureFlag = null,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    isOneOff = if (finalType == TransactionType.EXPENSE) state.isOneOff else false,
                ),
            )
            onSaved(savedId)
        }
    }

    fun setOneOff(isOneOff: Boolean) {
        _uiState.value = _uiState.value.copy(isOneOff = isOneOff)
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

    /** Creates a user category; null result = duplicate name, keep sheet open. */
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

    companion object {
        // Stable seeded IDs used as flick-safe defaults.
        const val DEFAULT_EXPENSE_CATEGORY = 8L // Miscellaneous
        const val DEFAULT_INCOME_CATEGORY = 100L // Income

        fun defaultCategoryId(type: TransactionType): Long = when (type) {
            TransactionType.EXPENSE -> DEFAULT_EXPENSE_CATEGORY
            TransactionType.INCOME -> DEFAULT_INCOME_CATEGORY
        }
    }
}
