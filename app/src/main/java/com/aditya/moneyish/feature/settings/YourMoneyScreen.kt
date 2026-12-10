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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Savings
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
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.feature.home.NewCategorySheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YourMoneyScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showSpacesSheet by remember { mutableStateOf(false) }
    var showAccountsSheet by remember { mutableStateOf(false) }
    var showGoalsSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showNewCategorySheet by remember { mutableStateOf(false) }
    var showRecurringSheet by remember { mutableStateOf(false) }
    var showSavingPotsSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showNetWorthSheet by remember { mutableStateOf(false) }
    var showOpeningBalanceSheet by remember { mutableStateOf(false) }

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
            .background(glassScreenBackground(colors.background)),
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
            // Grouped Apple-style Inset Card for money settings
            SettingSectionCard {
                // 1. Spaces
                SettingRow(
                    title = "Spaces",
                    subtitle = "Personal · Multi-space support upcoming",
                    icon = Icons.Rounded.Layers,
                    iconBgColor = Color(0xFFF43F5E).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFDA4AF),
                    trailingBadge = "Upcoming",
                    showChevron = false,
                    onClick = { showSpacesSheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 2. Accounts
                val accountsTrailing = Money.formatMinorWhole(state.netWorthMinor, state.homeCurrency)
                SettingRow(
                    title = "Accounts",
                    subtitle = "1 account · what you owe taken off",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = accountsTrailing,
                    onClick = { showAccountsSheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 3. Goals
                val goalSubtitle = if (state.activeGoalTitle != null) {
                    "${state.activeGoalTitle} · ${state.activeGoalProgress}% there"
                } else {
                    "Set target goals for savings"
                }
                val goalTrailing = "${state.goalsCount} ${if (state.goalsCount == 1) "goal" else "goals"}"
                SettingRow(
                    title = "Goals",
                    subtitle = goalSubtitle,
                    icon = Icons.Rounded.Flag,
                    iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFCD34D),
                    trailingText = goalTrailing,
                    onClick = { showGoalsSheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 4. Categories
                val catSubtitle = if (state.topCategoryName != null && state.topCategorySpendMinor > 0) {
                    "${state.topCategoryName} the most · ${Money.formatMinorWhole(state.topCategorySpendMinor, state.homeCurrency)}"
                } else {
                    "${state.categories.size} tags configured"
                }
                SettingRow(
                    title = "Categories",
                    subtitle = catSubtitle,
                    icon = Icons.Rounded.Category,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    iconTint = Color(0xFFC4B5FD),
                    trailingText = "${state.categories.size}",
                    onClick = { showCategorySheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 5. Recurring
                val totalRecurringMinor = state.recurringBills.sumOf { it.amountMinor }
                val recSubtitle = "${state.recurringBills.size} ${if (state.recurringBills.size == 1) "bill" else "bills"} a month"
                val recTrailing = if (totalRecurringMinor > 0) {
                    Money.formatMinorWhole(totalRecurringMinor, state.homeCurrency)
                } else {
                    Money.formatMinorWhole(0L, state.homeCurrency)
                }
                SettingRow(
                    title = "Recurring",
                    subtitle = recSubtitle,
                    icon = Icons.Rounded.Autorenew,
                    iconBgColor = Color(0xFFE11D48).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFB7185),
                    trailingText = recTrailing,
                    onClick = { showRecurringSheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 6. Saving pots
                SettingRow(
                    title = "Saving pots",
                    subtitle = "For costs that come now and then",
                    icon = Icons.Rounded.Savings,
                    iconBgColor = Color(0xFFD97706).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFBBF24),
                    trailingBadge = "Upcoming",
                    showChevron = false,
                    onClick = { showSavingPotsSheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                // 7. Budget from income
                val budgetTrailing = state.budgetMinor?.let {
                    Money.formatMinorWhole(it, state.homeCurrency)
                } ?: "Off"
                SettingRow(
                    title = "Budget from income",
                    subtitle = "Spending target for current month",
                    icon = Icons.Rounded.TrendingUp,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = budgetTrailing,
                    onClick = {
                        budgetInput = state.budgetMinor?.let {
                            Money.formatDecimal(it, state.homeCurrency)
                        } ?: ""
                        showBudgetSheet = true
                    },
                )
                SettingDivider(startIndent = 66.dp)

                // 8. Net worth
                val netWorthTrailing = Money.formatMinorWhole(state.netWorthMinor, state.homeCurrency)
                SettingRow(
                    title = "Net worth",
                    subtitle = "What you have, less what you owe",
                    icon = Icons.Rounded.BarChart,
                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.2f),
                    iconTint = Color(0xFFA5B4FC),
                    trailingText = netWorthTrailing,
                    onClick = { showNetWorthSheet = true },
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Modal Bottom Sheet: Spaces Info (Upcoming feature)
    if (showSpacesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpacesSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF43F5E).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = Color(0xFFFDA4AF),
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Money Spaces",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Separate Personal, Shared, and Business expenses cleanly without mixing your personal daily budget.\n\nMulti-space management with independent pacing is planned for the upcoming release.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { showSpacesSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Got it", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Accounts Manager & Opening Balance
    if (showAccountsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountsSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Accounts",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Single account active · Multi-account tracking is upcoming",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(18.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceHigh,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Bank & Liquid Cash",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Default capture account: ${state.defaultCaptureAccount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }

                        Text(
                            text = Money.formatMinorWhole(state.netWorthMinor, state.homeCurrency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.income,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            openingInput = if (state.openingBalanceMinor > 0) {
                                Money.formatDecimal(state.openingBalanceMinor, state.homeCurrency)
                            } else ""
                            showAccountsSheet = false
                            showOpeningBalanceSheet = true
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceHigh,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Opening Balance",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Tap to adjust your starting balance",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }

                        Text(
                            text = Money.formatMinorWhole(state.openingBalanceMinor, state.homeCurrency),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.income,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = { showAccountsSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Done", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Goals
    if (showGoalsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGoalsSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Savings Goals (${state.goalsCount})",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Targets tracked on Focus and Insights",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(18.dp))

                if (state.activeGoalTitle != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceHigh,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = state.activeGoalTitle!!,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "${state.activeGoalProgress}% completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.income,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No savings goals created yet. Head to the Focus tab to add your first goal ticket!",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = { showGoalsSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Close", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Recurring Bills
    if (showRecurringSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecurringSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Recurring Bills (${state.recurringBills.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Tracked regular payments and subscriptions",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(16.dp))

                if (state.recurringBills.isEmpty()) {
                    Text(
                        text = "No recurring bills yet. Add and schedule them under Settings → Reminders & widgets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(300.dp),
                    ) {
                        items(state.recurringBills) { bill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceHigh)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = bill.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Due day ${bill.dueDayOfMonth} of month",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                    )
                                }
                                Text(
                                    text = Money.formatMinorWhole(bill.amountMinor, state.homeCurrency),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.income,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { showRecurringSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Close", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Saving Pots (Upcoming feature)
    if (showSavingPotsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavingPotsSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFD97706).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Saving Pots",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Saving pots let you tuck away money for infrequent or lumpy expenses — such as annual car insurance, festival shopping, or medical contingencies — without distorting your monthly spend pace.\n\nComing soon in the next release!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { showSavingPotsSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Got it", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Net Worth Breakdown
    if (showNetWorthSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNetWorthSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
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
                    text = "Net Worth",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = Money.formatMinorWhole(state.netWorthMinor, state.homeCurrency),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (state.netWorthMinor >= 0) colors.textPrimary else colors.spend,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Opening Balance + Total Income − Total Expenses",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { showNetWorthSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(text = "Done", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Modal Bottom Sheet: Monthly Budget (Apple-style, no popups)
    if (showBudgetSheet) {
        AmountInputBottomSheet(
            title = "Monthly Budget",
            subtitle = "Target spending limit for this month",
            currencySymbol = Money.currencySymbol(state.homeCurrency),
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

    if (showOpeningBalanceSheet) {
        AmountInputBottomSheet(
            title = "Opening Balance",
            subtitle = "Starting balance across your account",
            currencySymbol = Money.currencySymbol(state.homeCurrency),
            currencyCode = state.homeCurrency,
            value = openingInput,
            onValueChange = { openingInput = it },
            quickPresets = listOf(0L, 10000L, 50000L, 100000L),
            onSave = {
                val minor = Money.parseToMinor(openingInput, state.homeCurrency) ?: 0L
                viewModel.setOpeningBalance(minor)
                showOpeningBalanceSheet = false
            },
            onDismiss = { showOpeningBalanceSheet = false },
        )
    }

    // Modal Bottom Sheet: Categories (Existing)
    if (showCategorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Categories (${state.categories.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.ctaCream.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showNewCategorySheet = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New category",
                                tint = colors.ctaCream,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ctaCream,
                            )
                        }
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(380.dp),
                ) {
                    items(state.categories) { cat ->
                        val tileBg = CategoryColors.tileColor(cat.id, cat.icon, cat.name)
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

    if (showNewCategorySheet) {
        NewCategorySheet(
            initialType = TransactionType.EXPENSE,
            existingCategories = state.categories,
            onCreateCategory = viewModel::addUserCategory,
            onDismiss = { showNewCategorySheet = false },
            onCreated = { _, _ -> showNewCategorySheet = false },
        )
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
        containerColor = liquidGlassSheetContainerColor(colors.surface),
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
                    val label = Money.formatMinorCompact(amount * 100L, currencyCode)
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
