package com.aditya.moneyish.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.MoneyGauge
import com.aditya.moneyish.core.design.components.StatCard
import com.aditya.moneyish.core.design.components.TransactionRow
import com.aditya.moneyish.core.money.Money

/**
 * Home hub, v1 visual pass: animated left-to-spend gauge, TODAY/BALANCE
 * stat cards, recent transactions. The full Home V2 layout (corner cards
 * tethered to the ring) lands when the written spec arrives.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val colors = MoneyishTheme.colors
    val viewModel: HomeViewModel = org.koin.androidx.compose.koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // Brand lockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.aditya.moneyish.core.design.components.BrandMark(size = 22.dp)
                Text(
                    text = "Moneyish",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Text(
                    text = "· Your money, lowkey.",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.surface,
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onOpenSettings),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = state.monthTitle.ifBlank { "…" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (state.daysLeftInMonth > 0) "${state.daysLeftInMonth} days left" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            TextButton(onClick = { showBudgetDialog = true }) {
                Text(
                    text = if (state.budgetMinor == null) "Set budget" else "Budget",
                    color = colors.textSecondary,
                )
            }
        }

        // Gauge card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colors.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val left = state.leftToSpendMinor
                val fraction = state.budgetFraction
                if (left == null || fraction == null) {
                    MoneyGauge(fraction = 0f, modifier = Modifier.size(200.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("LEFT TO SPEND", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text("—", style = MaterialTheme.typography.displayLarge, color = colors.textTertiary)
                        }
                    }
                    Text(
                        text = "No budget yet — set one to see pace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                } else {
                    MoneyGauge(fraction = fraction, modifier = Modifier.size(200.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("LEFT TO SPEND", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(
                                text = Money.formatMinorCompact(left, state.homeCurrency),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (left < 0) colors.spend else colors.textPrimary,
                            )
                            Text(
                                text = if (fraction > 1f) "over budget" else "on pace",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Text(
                        text = "Spent " + Money.formatMinorCompact(state.spentMinor, state.homeCurrency) +
                            " of " + Money.formatMinorCompact(state.budgetMinor ?: 0L, state.homeCurrency),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        // Stat row: TODAY + BALANCE
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "TODAY",
                value = Money.formatMinorCompact(state.spentTodayMinor, state.homeCurrency),
                valueColor = colors.textPrimary,
                caption = "spent so far",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "BALANCE",
                value = Money.formatMinorCompact(state.balanceMinor, state.homeCurrency),
                valueColor = if (state.balanceMinor < 0) colors.spend else colors.income,
                caption = "opening + income − spend",
                modifier = Modifier.weight(1f),
            )
        }

        // Recent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("RECENT", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            AddPill(onClick = { showKeypad = true })
        }

        Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                if (state.recent.isEmpty() && !state.loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No transactions yet — tap + to log one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }
                }
                state.recent.take(12).forEachIndexed { index, item ->
                    TransactionRow(item = item, onClick = { editId = item.transaction.id; showAddSheet = true })
                    if (index < state.recent.take(12).lastIndex) {
                        androidx.compose.material3.HorizontalDivider(color = colors.surfaceHigh)
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = showKeypad,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            AmountKeypad(onDismiss = { showKeypad = false })
        }
    }

    if (showAddSheet) {
        AddEditSheet(editId = editId, onDismiss = { showAddSheet = false })
    }

    if (showBudgetDialog) {
        BudgetDialog(
            monthKey = state.monthKey,
            currencyCode = state.homeCurrency,
            existingMinor = state.budgetMinor,
            onDismiss = { showBudgetDialog = false },
            onSave = { minor ->
                viewModel.setBudget(state.monthKey, minor, state.homeCurrency) { showBudgetDialog = false }
            },
        )
    }
}

@Composable
private fun AddPill(onClick: () -> Unit) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.ctaCream,
        modifier = Modifier
            .size(height = 36.dp, width = 64.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("+ Add", style = MaterialTheme.typography.labelLarge, color = colors.onCtaCream)
        }
    }
}

@Composable
private fun BudgetDialog(
    monthKey: String,
    currencyCode: String,
    existingMinor: Long?,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var text by remember { mutableStateOf(existingMinor?.let { Money.formatMinorCompact(it, currencyCode) } ?: "") }
    val minor = Money.parseToMinor(text, currencyCode)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Monthly budget · $monthKey") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Amount") },
                prefix = { Text("₹") },
                singleLine = true,
                isError = text.isNotEmpty() && minor == null,
            )
        },
        confirmButton = {
            TextButton(enabled = (minor ?: 0L) > 0L, onClick = { minor?.let(onSave) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
