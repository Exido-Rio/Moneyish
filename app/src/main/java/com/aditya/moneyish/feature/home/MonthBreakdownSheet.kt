package com.aditya.moneyish.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.LiquidGlassSheetSurface
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val SheetBackground: Color @Composable get() = MoneyishTheme.colors.surface
private val CardBackground: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val BorderColor: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TextMuted: Color @Composable get() = MoneyishTheme.colors.textSecondary
private val AccentGold: Color @Composable get() = MoneyishTheme.colors.travel

/**
 * Dedicated Month Spending Breakdown Sheet matching reference image:
 * - Top drag handle
 * - "SPENT THIS MONTH" headline + large total + expense count
 * - 3-column metric card: PER DAY / BY [TODAY] / BUDGET USED
 * - Dynamic "left of budget" subtitle
 * - "BY CATEGORY" breakdown with jewel icons, names, amounts, counts, percentages, and progress bars
 * - "BIGGEST EXPENSES" list sorted descending with category icons, notes, and dates
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthBreakdownSheet(
    state: HomeUiState,
    onDismiss: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val today = remember { LocalDate.now() }
    val daysElapsed = remember(today) { today.dayOfMonth.coerceAtLeast(1) }

    val monthStartFormatted = remember(today) {
        val m = today.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        "$m 1, ${today.year}"
    }

    val perDayText = remember(state.spentMinor, daysElapsed, state.homeCurrency) {
        Money.formatMinorCompact(state.spentMinor / daysElapsed, state.homeCurrency)
    }

    val budgetUsedPercentText = remember(state.budgetFraction) {
        state.budgetFraction?.let { "${(it * 100).toInt()}%" } ?: "--"
    }

    val budgetRemainingText = remember(state.budgetMinor, state.leftToSpendMinor, state.homeCurrency) {
        if (state.budgetMinor != null) {
            val left = state.leftToSpendMinor?.coerceAtLeast(0L) ?: 0L
            "${Money.formatMinorCompact(left, state.homeCurrency)} left of ${Money.formatMinorCompact(state.budgetMinor, state.homeCurrency)}"
        } else {
            "No monthly budget set"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier,
    ) {
        LiquidGlassSheetSurface(
            solidBackground = SheetBackground,
            solidBorderColor = BorderColor,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .navigationBarsPadding(),
            ) {
            // 1. Headline: SPENT THIS MONTH
            Text(
                text = "SPENT THIS MONTH",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = Money.formatMinorCompact(state.spentMinor, state.homeCurrency),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            val expenseSummary = buildString {
                append("Since $monthStartFormatted · ${state.monthExpenses.size} expenses")
                if (state.oneOffSpendMinor > 0L) {
                    append(" (incl. ${Money.formatMinorWhole(state.oneOffSpendMinor, state.homeCurrency)} one-off)")
                }
            }
            Text(
                text = expenseSummary,
                fontSize = 13.sp,
                color = TextMuted,
            )

            // 2. Metric Capsule Card: PER DAY / BY [TODAY] / BUDGET USED
            val metricCardShape = RoundedCornerShape(18.dp)
            Surface(
                shape = metricCardShape,
                color = glassSurfaceColor(CardBackground),
                border = if (isGlass) null else BorderStroke(0.75.dp, BorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 10.dp)
                    .liquidGlass(metricCardShape, borderWidth = 0.75.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Column 1: PER DAY
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PER DAY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            letterSpacing = 0.5.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = perDayText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }

                    // Column 2: BY [TODAY]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val dayLabel = "${today.dayOfMonth} ${today.month.name.take(3).uppercase()}"
                        Text(
                            text = "BY $dayLabel",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            letterSpacing = 0.5.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Money.formatMinorCompact(state.spentTodayMinor, state.homeCurrency),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }

                    // Column 3: BUDGET USED
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "BUDGET USED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            letterSpacing = 0.5.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = budgetUsedPercentText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            // Budget remaining subtitle
            Text(
                text = budgetRemainingText,
                fontSize = 13.sp,
                color = TextMuted,
                modifier = Modifier.padding(start = 2.dp, bottom = 22.dp),
            )

            // 3. Section: BY CATEGORY
            Text(
                text = "BY CATEGORY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            if (state.categorySummaries.isEmpty()) {
                Text(
                    text = "No spending recorded in this month yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6E6E7A),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                state.categorySummaries.forEach { summary ->
                    val catColor = CategoryColors.tileColor(
                        summary.category.id,
                        summary.category.icon,
                        summary.category.name,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Category squircle icon
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(catColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryIcon(
                                categoryId = summary.category.id,
                                iconKey = summary.category.icon,
                                tint = catColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        // Right details
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp),
                        ) {
                            // Row 1: Name and Amount
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = summary.category.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = Money.formatMinorWhole(summary.totalMinor, state.homeCurrency),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            // Golden/Amber Progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .background(
                                        color = if (isDark) Color(0xFF2A2A31) else Color(0xFFE4E4EC),
                                        shape = CircleShape,
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(summary.fraction.coerceIn(0.01f, 1f))
                                        .height(3.5.dp)
                                        .background(AccentGold, CircleShape),
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            // Row 2: Expense count and percentage
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${summary.count} expenses",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                )
                                Text(
                                    text = "${(summary.fraction * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Section: BIGGEST EXPENSES
            Spacer(Modifier.height(18.dp))
            Text(
                text = "BIGGEST EXPENSES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            if (state.biggestExpenses.isEmpty()) {
                Text(
                    text = "No expenses to display.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6E6E7A),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                state.biggestExpenses.forEach { item ->
                    val catColor = CategoryColors.tileColor(
                        item.category.id,
                        item.category.icon,
                        item.category.name,
                    )

                    val dt = Instant.ofEpochMilli(item.transaction.timestamp)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    val dateStr = "${dt.dayOfMonth} ${dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}"
                    val displayTitle = item.transaction.note?.trim()?.ifEmpty { null } ?: item.category.name

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onEditTransaction(item.transaction.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Category squircle icon
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(catColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryIcon(
                                categoryId = item.category.id,
                                iconKey = item.category.icon,
                                tint = catColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        // Middle title & date
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp, end = 8.dp),
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${item.category.name} · $dateStr${if (item.transaction.isOneOff) " · One-off" else ""}",
                                fontSize = 12.sp,
                                color = TextMuted,
                            )
                        }

                        // Right amount
                        Text(
                            text = Money.formatMinorCompact(item.transaction.amountMinor, state.homeCurrency),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(36.dp))
        }
        }
    }
}

