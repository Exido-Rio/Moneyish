package com.aditya.moneyish.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.money.Money

private val POPULAR_CURRENCIES = listOf(
    "INR" to "Indian Rupee (₹)",
    "USD" to "US Dollar ($)",
    "EUR" to "Euro (€)",
    "GBP" to "British Pound (£)",
    "JPY" to "Japanese Yen (¥)",
    "CAD" to "Canadian Dollar ($)",
    "AUD" to "Australian Dollar ($)",
    "SGD" to "Singapore Dollar ($)",
    "AED" to "UAE Dirham (د.إ)",
    "CHF" to "Swiss Franc (Fr.)",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YourMoneyScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showCurrencySheet by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showOpeningDialog by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }

    var budgetInput by remember(state.budgetMinor) {
        mutableStateOf(
            state.budgetMinor?.let { Money.formatDecimal(it, state.homeCurrency) } ?: "",
        )
    }
    var openingInput by remember(state.openingBalanceMinor) {
        mutableStateOf(
            if (state.openingBalanceMinor > 0) {
                Money.formatDecimal(state.openingBalanceMinor, state.homeCurrency)
            } else "",
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        SettingTopBar(title = "Your money", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingSectionCard {
                SettingRow(
                    title = "Currency",
                    subtitle = "Home currency for all calculations",
                    icon = Icons.Rounded.CurrencyExchange,
                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.2f),
                    iconTint = Color(0xFFA5B4FC),
                    trailingText = state.homeCurrency,
                    onClick = { showCurrencySheet = true },
                )
                SettingDivider()
                SettingRow(
                    title = "Monthly budget",
                    subtitle = "Spending target for current month",
                    icon = Icons.Rounded.TrendingUp,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = state.budgetMinor?.let { Money.formatMinor(it, state.homeCurrency) } ?: "Not set",
                    onClick = { showBudgetDialog = true },
                )
                SettingDivider()
                SettingRow(
                    title = "Opening balance",
                    subtitle = "Starting balance across accounts",
                    icon = Icons.Rounded.AccountBalance,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.2f),
                    iconTint = Color(0xFF67E8F9),
                    trailingText = Money.formatMinor(state.openingBalanceMinor, state.homeCurrency),
                    onClick = { showOpeningDialog = true },
                )
                SettingDivider()
                SettingRow(
                    title = "Categories",
                    subtitle = "Manage expense and income tags",
                    icon = Icons.Rounded.Category,
                    iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFCD34D),
                    trailingText = "${state.categories.size}",
                    onClick = { showCategorySheet = true },
                )
                SettingDivider()
                SettingRow(
                    title = "Net worth",
                    subtitle = "What you have, less what you owe",
                    icon = Icons.Rounded.BarChart,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    iconTint = Color(0xFFC4B5FD),
                    trailingText = Money.formatMinor(state.openingBalanceMinor, state.homeCurrency),
                    showChevron = false,
                    onClick = null,
                )
            }
        }
    }

    // Currency Bottom Sheet
    if (showCurrencySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCurrencySheet = false },
            containerColor = colors.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Select Home Currency",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(POPULAR_CURRENCIES) { (code, name) ->
                        val selected = state.homeCurrency.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.surfaceHigh else Color.Transparent)
                                .clickable {
                                    viewModel.setHomeCurrency(code)
                                    showCurrencySheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Budget Dialog
    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Monthly Budget (${state.homeCurrency})", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = Money.parseToMinor(budgetInput, state.homeCurrency) ?: 0L
                        viewModel.setMonthlyBudget(minor)
                        showBudgetDialog = false
                    },
                ) { Text("Save", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.surface,
        )
    }

    // Opening Balance Dialog
    if (showOpeningDialog) {
        AlertDialog(
            onDismissRequest = { showOpeningDialog = false },
            title = { Text("Opening Balance (${state.homeCurrency})", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = openingInput,
                    onValueChange = { openingInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = Money.parseToMinor(openingInput, state.homeCurrency) ?: 0L
                        viewModel.setOpeningBalance(minor)
                        showOpeningDialog = false
                    },
                ) { Text("Save", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showOpeningDialog = false }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.surface,
        )
    }

    // Categories Sheet
    if (showCategorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            containerColor = colors.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Categories (${state.categories.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(380.dp),
                ) {
                    items(state.categories) { cat ->
                        val tileBg = CategoryColors.tileColor(cat.id, cat.icon)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceHigh)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tileBg,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CategoryIcon(
                                        categoryId = cat.id,
                                        iconKey = cat.icon,
                                        tint = CategoryColors.TileIconDark,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = cat.type,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

