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
    val Teal = Color(0xFF14B8A6)       // Housing / Wifi
    val Amber = Color(0xFFF59E0B)      // Bill / Rent
    val Blue = Color(0xFF38BDF8)       // Food / Commudle
    val Lavender = Color(0xFFA78BFA)   // Miscellaneous / Transfer
    val Purple = Color(0xFFA855F7)     // Merchant
    val Grey = Color(0xFF7E7C8B)       // Other
    val Mint = Color(0xFF10B981)       // Income source

    /**
     * Sample dataset matching the reference design in media_1795335292060_43c2c80a.jpg.
     * Total Spent = ₹7,338 across 5 categories and top destinations.
     */
    fun createSample(currencySymbol: String = "₹"): MoneyFlowState {
        val nodes = listOf(
            // Column 0: Inflow Source
            FlowNode("src_income", "Income", 7338f, column = 0, color = Mint, showLabel = false),

            // Column 1: Category Groups
            FlowNode("cat_misc", "Miscellaneous", 2810f, column = 1, color = Lavender),
            FlowNode("cat_bill", "Bill", 1750f, column = 1, color = Amber),
            FlowNode("cat_housing", "Housing", 927f, column = 1, color = Teal),
            FlowNode("cat_food", "Food", 669f, column = 1, color = Blue),
            FlowNode("cat_other", "Other", 1182f, column = 1, color = Grey),

            // Column 2: Individual Expenses / Merchants
            FlowNode("exp_rent", "Rent", 1750f, column = 2, color = Amber),
            FlowNode("exp_wifi", "Wifi", 701f, column = 2, color = Teal),
            FlowNode("exp_commudle", "Commudle", 499f, column = 2, color = Blue),
            FlowNode("exp_transfer", "Transfer", 370f, column = 2, color = Lavender),
            FlowNode("exp_merchant", "Merchant", 320f, column = 2, color = Purple),
            FlowNode("exp_other", "Other", 3698f, column = 2, color = Grey),
        )

        val links = listOf(
            // Column 0 -> Column 1
            FlowLink("src_income", "cat_misc", 2810f),
            FlowLink("src_income", "cat_bill", 1750f),
            FlowLink("src_income", "cat_housing", 927f),
            FlowLink("src_income", "cat_food", 669f),
            FlowLink("src_income", "cat_other", 1182f),

            // Column 1 -> Column 2
            FlowLink("cat_bill", "exp_rent", 1750f),
            FlowLink("cat_housing", "exp_wifi", 701f),
            FlowLink("cat_food", "exp_commudle", 499f),
            FlowLink("cat_misc", "exp_transfer", 370f),
            FlowLink("cat_misc", "exp_merchant", 320f),
            FlowLink("cat_misc", "exp_other", 2120f),
            FlowLink("cat_housing", "exp_other", 226f),
            FlowLink("cat_food", "exp_other", 170f),
            FlowLink("cat_other", "exp_other", 1182f),
        )

        return MoneyFlowState(
            monthTitle = "November 2026",
            currencySymbol = currencySymbol,
            totalIncome = 7338f,
            totalExpense = 7338f,
            nodes = nodes,
            links = links,
            isPercentageMode = false,
            useSampleData = true,
        )
    }
}

