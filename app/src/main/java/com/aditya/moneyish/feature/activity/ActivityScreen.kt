package com.aditya.moneyish.feature.activity

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

import com.aditya.moneyish.core.design.components.CategoryColors

private val DayHeaderFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

/**
 * Activity calendar page (pager page 0), styled on the reference:
 * spend days are sized bubbles with the day number at the top-right,
 * no-spend days are green rings, and each past day card shows
 * amount-sized payment bubbles with note/category labels.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    onEditTransaction: (Long) -> Unit = {},
    viewModel: ActivityViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Title
        Text(
            text = "Activity",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 20.dp),
        )

        // Calendar card
        Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Month header with total
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = viewModel::previousMonth) {
                        Text("‹", style = MaterialTheme.typography.headlineMedium, color = colors.textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.monthTitle.ifBlank { "Activity" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = Money.formatMinorCompact(state.monthTotalMinor, currency) + " spent",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                    TextButton(onClick = viewModel::nextMonth) {
                        Text("›", style = MaterialTheme.typography.headlineMedium, color = colors.textSecondary)
                    }
                }

                // Weekday header, Sunday-first
                Row(Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                            )
                        }
                    }
                }

                state.gridCells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { cell ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                if (cell != null) {
                                    DayCell(
                                        date = cell,
                                        isToday = cell == state.today,
                                        isSelected = cell == state.selectedDate,
                                        spent = state.spendByDay[cell] ?: 0L,
                                        maxSpend = state.maxDaySpendMinor,
                                        firstSpendDate = state.firstSpendDate,
                                        onClick = { viewModel.selectDay(cell) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Legend
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendBubble(color = colors.spend, label = "Spent")
                    LegendRing(color = colors.income, label = "No spending")
                }
            }
        }

        // No-spend banner
        if (state.noSpendDays > 0) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = colors.income.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RingDot(color = colors.income, size = 10.dp)
                    Text(
                        text = "${state.noSpendDays} days with no spending this month",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                }
            }
        }

        // Daily activity cards for the month
        val daysToShow = if (state.selectedDayRows.isNotEmpty()) {
            listOf(RecentDay(state.selectedDate, state.selectedDayTotalMinor, state.selectedDayRows)) +
                state.recentDays.filter { it.date != state.selectedDate }
        } else {
            state.recentDays
        }

        if (daysToShow.isEmpty()) {
            Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No spending recorded this month.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                    )
                }
            }
        } else {
            daysToShow.forEach { day ->
                RecentDayCard(day = day, currency = currency, onEdit = onEditTransaction)
            }
        }

        Spacer(Modifier.height(84.dp))
    }
}

@Composable
private fun RecentDayCard(day: RecentDay, currency: String, onEdit: (Long) -> Unit) {
    val colors = MoneyishTheme.colors
    Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = Money.formatMinorCompact(day.totalMinor, currency) +
                        " · " + day.rows.size +
                        if (day.rows.size == 1) " payment" else " payments",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                val maxAmount = day.rows.maxOf { it.transaction.amountMinor }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    day.rows.take(4).forEach { item ->
                        val bubbleLabel = item.transaction.note?.takeIf { it.isNotBlank() } ?: item.category.name
                        val bubbleColor = CategoryColors.tileColor(item.category.id, item.category.icon)
                        PaymentBubble(
                            amountText = Money.formatMinorCompact(item.transaction.amountMinor, item.transaction.currencyCode),
                            label = bubbleLabel,
                            bubbleColor = bubbleColor,
                            fraction = if (maxAmount > 0) {
                                item.transaction.amountMinor.toFloat() / maxAmount
                            } else {
                                0f
                            },
                            onClick = { onEdit(item.transaction.id) },
                        )
                    }
                    if (day.rows.size > 4) {
                        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "+${day.rows.size - 4}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Sized spend bubble for a calendar day; day number sits at the top-right. */
@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    spent: Long,
    maxSpend: Long,
    firstSpendDate: LocalDate?,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    // Green rings only AFTER the month's first spend (and not today/future).
    val isNoSpend = spent == 0L &&
        firstSpendDate != null &&
        date.isAfter(firstSpendDate) &&
        date.isBefore(LocalDate.now())
    val bubbleFraction = if (maxSpend > 0) (spent.toFloat() / maxSpend) else 0f

    Box(
        modifier = Modifier
            .size(44.dp)
            .then(if (isToday || isSelected) Modifier.border(1.dp, colors.textTertiary, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            spent > 0L -> {
                val bubbleSize = (30f + 14f * bubbleFraction).dp
                Box(
                    modifier = Modifier
                        .size(bubbleSize)
                        .background(colors.spend, CircleShape),
                )
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
            isNoSpend -> {
                RingDot(color = colors.income, size = 14.dp)
            }
            else -> {
                Box(
                    Modifier
                        .size(4.dp)
                        .background(colors.textTertiary.copy(alpha = 0.4f), CircleShape),
                )
            }
        }
    }
}

/** Amount-sized payment bubble in the day-detail card. */
@Composable
private fun PaymentBubble(
    amountText: String,
    label: String,
    bubbleColor: androidx.compose.ui.graphics.Color,
    fraction: Float,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val size = (46f + 42f * fraction.coerceIn(0f, 1f)).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .background(bubbleColor, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelMedium,
                color = CategoryColors.TileIconDark,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RingDot(color: androidx.compose.ui.graphics.Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .size(size)
            .border(width = 2.dp, color = color, shape = CircleShape),
    )
}

@Composable
private fun LegendBubble(color: androidx.compose.ui.graphics.Color, label: String) {
    val colors = MoneyishTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color.copy(alpha = 0.5f), CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
    }
}

@Composable
private fun LegendRing(color: androidx.compose.ui.graphics.Color, label: String) {
    val colors = MoneyishTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        RingDot(color = color, size = 10.dp)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
    }
}
