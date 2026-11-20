package com.aditya.moneyish.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyType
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
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showOpeningSheet by remember { mutableStateOf(false) }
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
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Group 1: Monthly Targets (2 items)
            Column {
                SettingSectionHeader("Monthly Targets")
                SettingSectionCard {
                    val budgetText = state.budgetMinor?.let {
                        Money.formatMinor(it, state.homeCurrency)
                    } ?: "Not set"

                    SettingRow(
                        title = "Monthly budget",
                        subtitle = "Spending target for current month",
                        icon = Icons.Rounded.TrendingUp,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.22f),
                        iconTint = Color(0xFF6EE7B7),
                        trailingText = budgetText,
                        onClick = {
                            budgetInput = state.budgetMinor?.let {
                                Money.formatDecimal(it, state.homeCurrency)
                            } ?: ""
                            showBudgetSheet = true
                        },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Opening balance",
                        subtitle = "Starting balance across accounts",
                        icon = Icons.Rounded.AccountBalance,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.22f),
                        iconTint = Color(0xFF67E8F9),
                        trailingText = Money.formatMinor(state.openingBalanceMinor, state.homeCurrency),
                        onClick = {
                            openingInput = if (state.openingBalanceMinor > 0) {
                                Money.formatDecimal(state.openingBalanceMinor, state.homeCurrency)
                            } else ""
                            showOpeningSheet = true
                        },
                    )
                }
            }

            // Group 2: Currency & Categories (2 items)
            Column {
                SettingSectionHeader("Preferences & Tags")
                SettingSectionCard {
                    SettingRow(
                        title = "Currency",
                        subtitle = "Home currency for all calculations",
                        icon = Icons.Rounded.CurrencyExchange,
                        iconBgColor = Color(0xFF6366F1).copy(alpha = 0.22f),
                        iconTint = Color(0xFFA5B4FC),
                        trailingText = state.homeCurrency,
                        onClick = { showCurrencySheet = true },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Categories",
                        subtitle = "Manage expense and income tags",
                        icon = Icons.Rounded.Category,
                        iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.22f),
                        iconTint = Color(0xFFFCD34D),
                        trailingText = "${state.categories.size} tags",
                        onClick = { showCategorySheet = true },
                    )
                }
            }

            // Group 3: Financial Overview (1 hero item)
            Column {
                SettingSectionHeader("Financial Overview")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "NET WORTH",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Text(
                            text = Money.formatMinor(state.netWorthMinor, state.homeCurrency),
                            style = MaterialTheme.typography.displaySmall,
                            color = if (state.netWorthMinor >= 0) colors.textPrimary else colors.spend,
                        )

                        Text(
                            text = "Opening Balance + Total Income − Total Expenses",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(115.dp))
        }
    }

    // Modal Bottom Sheet: Monthly Budget (Apple-style, no popups)
    if (showBudgetSheet) {
        AmountInputBottomSheet(
            title = "Monthly Budget",
            subtitle = "Target spending limit for this month",
            currencySymbol = if (state.homeCurrency.equals("INR", ignoreCase = true)) "₹" else state.homeCurrency,
            currencyCode = state.homeCurrency,
            value = budgetInput,
            onValueChange = { budgetInput = it },
            quickPresets = listOf(50000L, 100000L, 150000L, 300000L),
            onSave = {
                val minor = Money.parseToMinor(budgetInput, state.homeCurrency) ?: 0L
                viewModel.setMonthlyBudget(minor)
                showBudgetSheet = false
            },
            onDismiss = { showBudgetSheet = false },
        )
    }

    // Modal Bottom Sheet: Opening Balance (Apple-style, no popups)
    if (showOpeningSheet) {
        AmountInputBottomSheet(
            title = "Opening Balance",
            subtitle = "Starting capital across your bank accounts & cash",
            currencySymbol = if (state.homeCurrency.equals("INR", ignoreCase = true)) "₹" else state.homeCurrency,
            currencyCode = state.homeCurrency,
            value = openingInput,
            onValueChange = { openingInput = it },
            quickPresets = listOf(0L, 25000L, 50000L, 100000L),
            onSave = {
                val minor = Money.parseToMinor(openingInput, state.homeCurrency) ?: 0L
                viewModel.setOpeningBalance(minor)
                showOpeningSheet = false
            },
            onDismiss = { showOpeningSheet = false },
        )
    }

    // Modal Bottom Sheet: Currency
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
                                .clip(RoundedCornerShape(14.dp))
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
                                    tint = colors.income,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Categories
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceHigh)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tileBg,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CategoryIcon(
                                        categoryId = cat.id,
                                        iconKey = cat.icon,
                                        tint = CategoryColors.TileIconDark,
                                        modifier = Modifier.size(19.dp),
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AmountInputBottomSheet(
    title: String,
    subtitle: String,
    currencySymbol: String,
    currencyCode: String,
    value: String,
    onValueChange: (String) -> Unit,
    quickPresets: List<Long>,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MoneyishTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )

            Spacer(Modifier.height(28.dp))

            // Big centered amount input with currency symbol
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = colors.textTertiary,
                    ),
                    modifier = Modifier.padding(end = 6.dp),
                )
                BasicTextField(
                    value = value,
                    onValueChange = { newVal ->
                        val filtered = newVal.filter { c -> c.isDigit() || c == '.' }
                        onValueChange(filtered)
                    },
                    textStyle = MoneyType.display.copy(
                        fontSize = 38.sp,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Start,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Quick Preset Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickPresets.forEach { amount ->
                    val label = if (amount == 0L) "₹0" else {
                        Money.formatMinorCompact(amount * 100L, currencyCode)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceHigh,
                        modifier = Modifier.clickable {
                            onValueChange(amount.toString())
                        },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceHigh.copy(alpha = 0.5f),
                    modifier = Modifier.clickable { onValueChange("") },
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.spend,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // Primary Apple-style 52dp CTA Button
            Button(
                onClick = onSave,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
