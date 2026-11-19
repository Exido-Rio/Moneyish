package com.aditya.moneyish.feature.moneyflow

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

        // Column 1: Category groups
        val expensesByCategory = expenses.groupBy { it.categoryId }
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

        expensesByCategory.forEach { (cat, catTxs, catAmount) ->
            val catIdStr = "cat_${cat?.id ?: 0L}"
            val catName = cat?.name ?: "Other"
            val catColor = CategoryColors.tileColor(cat?.id ?: 0L, cat?.icon, cat?.name)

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

            // Column 2: Individual Destinations
            val dests = catTxs.groupBy { it.note?.trim()?.ifEmpty { null } ?: catName }
                .map { (label, txList) ->
                    label to (txList.sumOf { it.amountMinor } / 100.0).toFloat()
                }
                .sortedByDescending { it.second }

            dests.take(4).forEachIndexed { index, (destLabel, destAmount) ->
                val destId = "dest_${cat?.id}_$index"
                nodes.add(
                    FlowNode(
                        id = destId,
                        label = destLabel,
                        amount = destAmount,
                        column = 2,
                        color = catColor,
                    ),
                )
                links.add(
                    FlowLink(
                        sourceId = catIdStr,
                        targetId = destId,
                        value = destAmount,
                    ),
                )
            }
            if (dests.size > 4) {
                val remAmount = dests.drop(4).sumOf { it.second.toDouble() }.toFloat()
                if (remAmount > 0f) {
                    val remId = "dest_${cat?.id}_rem"
                    nodes.add(
                        FlowNode(
                            id = remId,
                            label = "+ Other $catName",
                            amount = remAmount,
                            column = 2,
                            color = catColor,
                        ),
                    )
                    links.add(
                        FlowLink(
                            sourceId = catIdStr,
                            targetId = remId,
                            value = remAmount,
                        ),
                    )
                }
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
