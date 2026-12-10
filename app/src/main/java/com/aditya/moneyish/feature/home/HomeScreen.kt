package com.aditya.moneyish.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.BrandMark
import com.aditya.moneyish.core.design.components.SafeSpendHeroCard
import com.aditya.moneyish.core.design.components.SplitBentoCard
import com.aditya.moneyish.core.design.components.TachometerArchGauge
import com.aditya.moneyish.core.design.components.TransactionRow
import com.aditya.moneyish.core.money.Money
import java.time.LocalDate
import java.time.YearMonth

/**
 * Home V2: Next-gen tachometer segmented arch gauge, hero daily pace horizon,
 * split bento metric cards, and clean recent activity feed.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
) {
    val colors = MoneyishTheme.colors
    val viewModel: HomeViewModel = org.koin.androidx.compose.koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }

    var budgetInput by remember(state.budgetMinor) {
        mutableStateOf(
            state.budgetMinor?.let { Money.formatDecimal(it, state.homeCurrency) } ?: "",
        )
    }

    val today = remember { LocalDate.now() }
    val ym = remember { YearMonth.of(today.year, today.month) }
    val daysInMonth = ym.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth

    val left = state.leftToSpendMinor
    val budget = state.budgetMinor
    val fraction = state.budgetFraction ?: 0f
    val isOverBudget = (left ?: 0L) < 0L

    val expectedSpent = (budget ?: 0L) * dayOfMonth / daysInMonth
    val statusText = when {
        budget == null -> "Tap to set monthly budget"
        isOverBudget -> "Over budget by ${Money.formatMinorCompact(-left!!, state.homeCurrency)}"
        state.spentMinor <= expectedSpent -> "• A little ahead of plan"
        else -> "• Slightly over pace"
    }

    val dailyAllowance = if (state.daysLeftInMonth > 0 && (left ?: 0L) > 0L) (left!! / state.daysLeftInMonth) else 0L
    val safeToday = (dailyAllowance - state.spentTodayMinor).coerceAtLeast(0L)
    val spentFractionToday = if (dailyAllowance > 0) (state.spentTodayMinor.toFloat() / dailyAllowance) else 0f

    val topCategory = remember(state.recent) {
        state.recent
            .filter { it.transaction.type == "EXPENSE" }
            .groupBy { it.category.name }
            .mapValues { entry -> entry.value.sumOf { it.transaction.amountMinor } }
            .maxByOrNull { it.value }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Brand bar & Settings launcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BrandMark(size = 24.dp)
                    Column {
                        Text(
                            text = "Moneyish",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = state.monthTitle.ifBlank { "November 2026" },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.surfaceHigh),
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onOpenSettings),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // 1. Tachometer Arch Gauge
            TachometerArchGauge(
                fraction = fraction,
                amountText = if (left != null) Money.formatMinorCompact(left, state.homeCurrency) else "—",
                budgetText = if (budget != null) "of ${Money.formatMinorCompact(budget, state.homeCurrency)} budget" else "Tap to set budget",
                statusText = statusText,
                isOverBudget = isOverBudget,
                modifier = Modifier.clickable { showBudgetDialog = true },
            )

            // 2. Safe-to-Spend-Today Hero Card
            SafeSpendHeroCard(
                safeTodayText = Money.formatMinorWhole(safeToday, state.homeCurrency),
                daysLeftText = "${state.daysLeftInMonth} ${if (state.daysLeftInMonth == 1) "day" else "days"} left",
                supportingText = "≈ ${Money.formatMinorWhole(dailyAllowance, state.homeCurrency)}/day for rest of month",
                spentFraction = spentFractionToday,
                onClick = { showKeypad = true },
            )

            // 3. Split Bento Metric Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SplitBentoCard(
                    tag = "TOP SPEND",
                    dotColor = colors.travel,
                    amountText = topCategory?.let { Money.formatMinorCompact(it.value, state.homeCurrency) }
                        ?: Money.formatMinorCompact(0L, state.homeCurrency),
                    captionText = topCategory?.let { "${it.key} · highest" } ?: "No spends yet",
                    modifier = Modifier.weight(1f),
                )

                SplitBentoCard(
                    tag = "NET WORTH",
                    dotColor = colors.accent,
                    amountText = Money.formatMinorCompact(state.balanceMinor, state.homeCurrency),
                    captionText = "Opening + Net income",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSettings,
                )
            }

            // 4. Recent Transactions Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                TextButton(onClick = onNavigateToActivity) {
                    Text("See all ›", style = MaterialTheme.typography.labelMedium, color = colors.income)
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.surfaceHigh),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    if (state.recent.isEmpty() && !state.loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No transactions yet — tap + to log one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                    }
                    state.recent.take(5).forEachIndexed { index, item ->
                        TransactionRow(
                            item = item,
                            onClick = {
                                editId = item.transaction.id
                                showAddSheet = true
                            },
                        )
                        if (index < state.recent.take(5).lastIndex) {
                            androidx.compose.material3.HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.surfaceHigh.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }

            // Bottom breathing space for FloatingNavDock
            Spacer(Modifier.height(84.dp))
        }

        // Animated flick-to-save keypad
        AnimatedVisibility(
            visible = showKeypad,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            AmountKeypad(onDismiss = { showKeypad = false })
        }
    }

    if (showAddSheet) {
        AddEditSheet(
            editId = editId,
            onDismiss = {
                showAddSheet = false
                editId = null
            },
        )
    }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Monthly budget (${state.homeCurrency})", color = colors.textPrimary) },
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
                        viewModel.setBudget(state.monthKey, minor, state.homeCurrency) {
                            showBudgetDialog = false
                        }
                    },
                ) { Text("Save", color = colors.income) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.surface,
        )
    }
}
