package com.aditya.moneyish.feature.moneyflow

import androidx.compose.ui.graphics.Color

/**
 * Node in the 3-column Sankey flow diagram:
 * Column 0: Income / Inflow Source
 * Column 1: Category Groups (Housing, Savings, Transport, Food, etc.)
 * Column 2: Individual Destinations / Payees (Rent, Internet, Dining, etc.)
 */
data class FlowNode(
    val id: String,
    val label: String,
    val amount: Float,
    val column: Int,
    val color: Color,
    val showLabel: Boolean = true,
)

/**
 * Directed flow ribbon connecting source node to target node with a flow volume value.
 */
data class FlowLink(
    val sourceId: String,
    val targetId: String,
    val value: Float,
)

data class MoneyFlowState(
    val monthTitle: String = "November 2026",
    val currencySymbol: String = "₹",
    val totalIncome: Float = 0f,
    val totalExpense: Float = 0f,
    val nodes: List<FlowNode> = emptyList(),
    val links: List<FlowLink> = emptyList(),
    val isPercentageMode: Boolean = false,
    val useSampleData: Boolean = false,
    val selectedNodeId: String? = null,
)

object SampleMoneyFlow {
    val Teal = Color(0xFF20B2AA)       // Housing
    val WarmAmber = Color(0xFFE69D45)  // Savings & Investments
    val Blue = Color(0xFF38BDF8)       // Transportation
    val Purple = Color(0xFFA855F7)     // Food & Dining
    val Coral = Color(0xFFF43F5E)      // Entertainment
    val Mint = Color(0xFF34D399)       // Income source

    /**
     * Sample dataset matching the reference design in sanky.md.
     * Total Income = 2,168.00
     */
    fun createSample(currencySymbol: String = "₹"): MoneyFlowState {
        val nodes = listOf(
            // Column 0: Inflow Source
            FlowNode("src_income", "Income", 2168f, column = 0, color = Mint, showLabel = false),

            // Column 1: Category Groups
            FlowNode("cat_housing", "Housing", 1100f, column = 1, color = Teal),
            FlowNode("cat_savings", "Savings", 760f, column = 1, color = WarmAmber),
            FlowNode("cat_transport", "Transportation", 260f, column = 1, color = Blue),
            FlowNode("cat_food", "Food & Drink", 48f, column = 1, color = Purple),

            // Column 2: Individual Expenses
            FlowNode("exp_rent", "Rent", 900f, column = 2, color = Teal),
            FlowNode("exp_retire", "Retirement Savings", 350f, column = 2, color = WarmAmber),
            FlowNode("exp_savings_acc", "Savings Account", 300f, column = 2, color = WarmAmber),
            FlowNode("exp_car_loan", "Car Loan", 230f, column = 2, color = Blue),
            FlowNode("exp_invest", "Investments", 110f, column = 2, color = WarmAmber),
            FlowNode("exp_utilities", "Utilities", 100f, column = 2, color = Teal),
            FlowNode("exp_internet", "Internet", 50f, column = 2, color = Teal),
            FlowNode("exp_phone", "Phone Bill", 50f, column = 2, color = Teal),
            FlowNode("exp_gas", "Gas", 30f, column = 2, color = Blue),
            FlowNode("exp_dining", "Dining Out", 22.5f, column = 2, color = Purple),
            FlowNode("exp_coffee", "Coffee Shops", 13.5f, column = 2, color = Purple),
            FlowNode("exp_lunch", "Lunch", 12f, column = 2, color = Purple),
        )

        val links = listOf(
            // Column 0 -> Column 1
            FlowLink("src_income", "cat_housing", 1100f),
            FlowLink("src_income", "cat_savings", 760f),
            FlowLink("src_income", "cat_transport", 260f),
            FlowLink("src_income", "cat_food", 48f),

            // Column 1 (Housing) -> Column 2
            FlowLink("cat_housing", "exp_rent", 900f),
            FlowLink("cat_housing", "exp_utilities", 100f),
            FlowLink("cat_housing", "exp_internet", 50f),
            FlowLink("cat_housing", "exp_phone", 50f),

            // Column 1 (Savings) -> Column 2
            FlowLink("cat_savings", "exp_retire", 350f),
            FlowLink("cat_savings", "exp_savings_acc", 300f),
            FlowLink("cat_savings", "exp_invest", 110f),

            // Column 1 (Transport) -> Column 2
            FlowLink("cat_transport", "exp_car_loan", 230f),
            FlowLink("cat_transport", "exp_gas", 30f),

            // Column 1 (Food) -> Column 2
            FlowLink("cat_food", "exp_dining", 22.5f),
            FlowLink("cat_food", "exp_coffee", 13.5f),
            FlowLink("cat_food", "exp_lunch", 12f),
        )

        return MoneyFlowState(
            monthTitle = "November 2026",
            currencySymbol = currencySymbol,
            totalIncome = 2168f,
            totalExpense = 2168f,
            nodes = nodes,
            links = links,
            isPercentageMode = false,
            useSampleData = true,
        )
    }
}

