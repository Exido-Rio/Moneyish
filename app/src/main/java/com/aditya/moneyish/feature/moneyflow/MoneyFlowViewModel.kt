package com.aditya.moneyish.feature.moneyflow

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import java.time.ZoneId
import java.util.Currency

private data class FlowOptions(
    val isPercentage: Boolean = false,
    val selectedId: String? = null,
    val isDemoMode: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MoneyFlowViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val currentMonth = MutableStateFlow(YearMonth.now(zone))
    private val isPercentageMode = MutableStateFlow(false)
    private val selectedNodeId = MutableStateFlow<String?>(null)
    private val isDemoMode = MutableStateFlow(false)

    private val flowOptions = combine(
        isPercentageMode,
        selectedNodeId,
        isDemoMode,
    ) { isPercent, selectedId, demo ->
        FlowOptions(isPercent, selectedId, demo)
    }

    val uiState: StateFlow<MoneyFlowState> = currentMonth.flatMapLatest { ym ->
        val monthKey = ym.toString()
        val (start, end) = Periods.monthRangeMillis(monthKey, zone)

        combine(
            transactionRepository.observeBetween(start, end),
            categoryRepository.observeAll(),
            settingsRepository.observeHomeCurrency(),
            flowOptions,
        ) { transactions, categories, currencyCode, options ->
            val currencySymbol = try {
                Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE)
            } catch (_: Exception) {
                "₹"
            }
            val monthTitle = Periods.formatMonthTitle(monthKey)

            val expenses = transactions.filter { it.type == TransactionType.EXPENSE.name && it.amountMinor > 0 }
            val incomes = transactions.filter { it.type == TransactionType.INCOME.name && it.amountMinor > 0 }

            if (options.isDemoMode) {
                SampleMoneyFlow.createSample(currencySymbol = currencySymbol).copy(
                    monthTitle = monthTitle,
                    isPercentageMode = options.isPercentage,
                    selectedNodeId = options.selectedId,
                    useSampleData = true,
                )
            } else {
                buildRealFlowState(
                    monthTitle = monthTitle,
                    currencySymbol = currencySymbol,
                    expenses = expenses,
                    incomes = incomes,
                    categories = categories,
                    isPercentageMode = options.isPercentage,
                    selectedNodeId = options.selectedId,
                )
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        MoneyFlowState(
            monthTitle = Periods.formatMonthTitle(YearMonth.now(zone).toString()),
            currencySymbol = "₹",
            totalIncome = 0f,
            totalExpense = 0f,
            nodes = emptyList(),
            links = emptyList(),
            useSampleData = false,
        ),
    )

    private fun buildRealFlowState(
        monthTitle: String,
        currencySymbol: String,
        expenses: List<TransactionEntity>,
        incomes: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        isPercentageMode: Boolean,
        selectedNodeId: String?,
    ): MoneyFlowState {
        val totalExpenseMinor = expenses.sumOf { it.amountMinor }
        val totalIncomeMinor = incomes.sumOf { it.amountMinor }

        val totalExpenseFloat = (totalExpenseMinor / 100.0).toFloat()
        val totalIncomeFloat = if (totalIncomeMinor > 0) (totalIncomeMinor / 100.0).toFloat() else totalExpenseFloat

        if (expenses.isEmpty()) {
            return MoneyFlowState(
                monthTitle = monthTitle,
                currencySymbol = currencySymbol,
                totalIncome = totalIncomeFloat,
                totalExpense = 0f,
                nodes = emptyList(),
                links = emptyList(),
                isPercentageMode = isPercentageMode,
                useSampleData = false,
                selectedNodeId = null,
            )
        }

        val catMap = categories.associateBy { it.id }

        val nodes = mutableListOf<FlowNode>()
        val links = mutableListOf<FlowLink>()

        // Column 0: Inflow source
        nodes.add(
            FlowNode(
                id = "src_income",
                label = "Income",
                amount = totalIncomeFloat,
                column = 0,
                color = SampleMoneyFlow.Mint,
                showLabel = false,
            ),
        )

        // Column 1: Category groups (limit to top 5 categories + overflow group if needed)
        val allExpensesByCategory = expenses.groupBy { it.categoryId }
            .mapNotNull { (catId, txs) ->
                val cat = catMap[catId]
                val sumMinor = txs.sumOf { it.amountMinor }
                if (sumMinor > 0) {
                    Triple(cat, txs, (sumMinor / 100.0).toFloat())
                } else {
                    null
                }
            }
            .sortedByDescending { it.third }

        val maxCatNodes = 5
        val displayCategories: List<Triple<CategoryEntity?, List<TransactionEntity>, Float>>
        val overflowCategoryAmount: Float

        if (allExpensesByCategory.size > maxCatNodes) {
            displayCategories = allExpensesByCategory.take(maxCatNodes - 1)
            val overflowList = allExpensesByCategory.drop(maxCatNodes - 1)
            overflowCategoryAmount = overflowList.sumOf { it.third.toDouble() }.toFloat()
        } else {
            displayCategories = allExpensesByCategory
            overflowCategoryAmount = 0f
        }

        val categoryNodeMap = mutableMapOf<Long, String>()

        displayCategories.forEach { (cat, _, catAmount) ->
            val catId = cat?.id ?: 0L
            val catIdStr = "cat_$catId"
            val catName = cat?.name ?: "Other"
            val catColor = CategoryColors.tileColor(cat?.id ?: 0L, cat?.icon, cat?.name)

            categoryNodeMap[catId] = catIdStr

            nodes.add(
                FlowNode(
                    id = catIdStr,
                    label = catName,
                    amount = catAmount,
                    column = 1,
                    color = catColor,
                ),
            )

            links.add(
                FlowLink(
                    sourceId = "src_income",
                    targetId = catIdStr,
                    value = catAmount,
                ),
            )
        }

        // Add overflow category node if there were more than maxCatNodes categories
        val overflowCatIdStr = "cat_other_group"
        if (overflowCategoryAmount > 0f) {
            val otherColor = SampleMoneyFlow.Grey
            nodes.add(
                FlowNode(
                    id = overflowCatIdStr,
                    label = "Other",
                    amount = overflowCategoryAmount,
                    column = 1,
                    color = otherColor,
                ),
            )
            links.add(
                FlowLink(
                    sourceId = "src_income",
                    targetId = overflowCatIdStr,
                    value = overflowCategoryAmount,
                ),
            )
        }

        // Column 2: Top 5 Spends across all expenses + 1 consolidated "Other" node
        val sortedTransactions = expenses.sortedByDescending { it.amountMinor }
        val topSpends = sortedTransactions.take(5)

        // Track how much of each category has been routed to top spends
        val categoryUsedAmount = mutableMapOf<String, Float>()
        val usedDestColors = mutableSetOf<Color>()
        val destPalette = listOf(
            SampleMoneyFlow.Amber,
            SampleMoneyFlow.Teal,
            SampleMoneyFlow.Blue,
            SampleMoneyFlow.Lavender,
            SampleMoneyFlow.Purple,
            Color(0xFFF43F5E),
            Color(0xFF10B981),
        )

        topSpends.forEachIndexed { index, tx ->
            val cat = catMap[tx.categoryId]
            val catName = cat?.name ?: "Other"
            val catNodeId = categoryNodeMap[tx.categoryId] ?: overflowCatIdStr
            val baseCatColor = if (cat != null) CategoryColors.tileColor(cat.id, cat.icon, cat.name) else SampleMoneyFlow.Grey
            val destColor = if (usedDestColors.add(baseCatColor)) {
                baseCatColor
            } else {
                destPalette.firstOrNull { it !in usedDestColors }?.also { usedDestColors.add(it) } ?: baseCatColor
            }

            val destAmount = (tx.amountMinor / 100.0).toFloat()
            val destLabel = cleanPayeeLabel(tx.note, catName)
            val destId = "dest_top_$index"

            nodes.add(
                FlowNode(
                    id = destId,
                    label = destLabel,
                    amount = destAmount,
                    column = 2,
                    color = destColor,
                ),
            )

            links.add(
                FlowLink(
                    sourceId = catNodeId,
                    targetId = destId,
                    value = destAmount,
                ),
            )

            categoryUsedAmount[catNodeId] = (categoryUsedAmount[catNodeId] ?: 0f) + destAmount
        }

        // For each category, compute any remainder not covered by the top 5 spends
        val otherCategoryRemainders = mutableMapOf<String, Float>()
        displayCategories.forEach { (cat, _, catAmount) ->
            val catNodeId = categoryNodeMap[cat?.id ?: 0L] ?: overflowCatIdStr
            val used = categoryUsedAmount[catNodeId] ?: 0f
            val rem = (catAmount - used).coerceAtLeast(0f)
            if (rem > 0.01f) {
                otherCategoryRemainders[catNodeId] = rem
            }
        }
        if (overflowCategoryAmount > 0f) {
            val used = categoryUsedAmount[overflowCatIdStr] ?: 0f
            val rem = (overflowCategoryAmount - used).coerceAtLeast(0f)
            if (rem > 0.01f) {
                otherCategoryRemainders[overflowCatIdStr] = rem
            }
        }

        val totalOtherRemaining = otherCategoryRemainders.values.sum()
        if (totalOtherRemaining > 0.01f) {
            val otherDestId = "dest_other_spends"
            nodes.add(
                FlowNode(
                    id = otherDestId,
                    label = "Other",
                    amount = totalOtherRemaining,
                    column = 2,
                    color = SampleMoneyFlow.Grey,
                ),
            )
            otherCategoryRemainders.forEach { (sourceCatId, remAmount) ->
                links.add(
                    FlowLink(
                        sourceId = sourceCatId,
                        targetId = otherDestId,
                        value = remAmount,
                    ),
                )
            }
        }

        return MoneyFlowState(
            monthTitle = monthTitle,
            currencySymbol = currencySymbol,
            totalIncome = totalIncomeFloat,
            totalExpense = totalExpenseFloat,
            nodes = nodes,
            links = links,
            isPercentageMode = isPercentageMode,
            useSampleData = false,
            selectedNodeId = selectedNodeId,
        )
    }

    private fun cleanPayeeLabel(rawNote: String?, fallback: String): String {
        val note = rawNote?.trim() ?: return fallback
        if (note.isEmpty()) return fallback

        var cleaned = note
        val prefixes = listOf(
            "[Possible duplicate]",
            "Amount Debited to",
            "Amount Debited",
            "Paid to",
            "Sent to",
            "UPI/",
            "UPI-",
            "Transfer to",
        )
        for (prefix in prefixes) {
            if (cleaned.startsWith(prefix, ignoreCase = true)) {
                cleaned = cleaned.substring(prefix.length).trim()
            }
        }
        cleaned = cleaned
            .replace(Regex("\\s+(Amount(\\s+Debited|\\s+Paid|\\s+Sent)?|Debited|Paid)$", RegexOption.IGNORE_CASE), "")
            .trimStart('-', ':', '/', ' ', ',')
            .trim()
        if (cleaned.isEmpty()) return fallback

        return if (cleaned.length > 15) cleaned.take(14).trimEnd() + "…" else cleaned
    }

    fun togglePercentageMode() {
        isPercentageMode.value = !isPercentageMode.value
    }

    fun selectNode(id: String?) {
        selectedNodeId.value = id
    }

    fun toggleSampleData() {
        isDemoMode.value = !isDemoMode.value
    }

    fun setDemoMode(enabled: Boolean) {
        isDemoMode.value = enabled
    }

    fun previousMonth() {
        currentMonth.value = currentMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        currentMonth.value = currentMonth.value.plusMonths(1)
    }
}
