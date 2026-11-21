package com.aditya.moneyish.feature.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Premium Activity Calendar Screen matching the Apple-style reference:
 * - Compact top header with month/year & total spent
 * - Complete 1..31 day numbers with category jewel spend bubbles & green no-spend rings
 * - Visual streak banner for no-spending days
 * - Daily activity breakdown with coin-sized payment badges
 * - Dock clearance for the floating bottom navigation bar
 */
@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    onEditTransaction: (Long) -> Unit = {},
    viewModel: ActivityViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency
    var selectedTimelineDay by remember { mutableStateOf<RecentDay?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Calendar Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, Color(0xFF22212E)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Month Header: ‹ November 2026 › + spent total
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::previousMonth,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            fontSize = 22.sp,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.monthTitle.ifBlank { "November 2026" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = Money.formatMinorCompact(state.monthTotalMinor, currency) + " spent",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                        )
                    }

                    IconButton(
                        onClick = viewModel::nextMonth,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            fontSize = 22.sp,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Weekday Headers (Sunday-first, matching reference)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textTertiary,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Calendar Days Grid (7 cells per row guaranteed for perfect alignment)
                state.gridCells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in 0 until 7) {
                            val cell = week.getOrNull(i)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cell != null) {
                                    DayCell(
                                        date = cell,
                                        isToday = cell == state.today,
                                        isSelected = cell == state.selectedDate,
                                        spent = state.spendByDay[cell] ?: 0L,
                                        maxSpend = state.maxDaySpendMinor,
                                        dominantCategory = state.dominantCategoryByDay[cell],
                                        firstSpendDate = state.firstSpendDate,
                                        onClick = {
                                            if (cell == state.selectedDate && (state.spendByDay[cell] ?: 0L) > 0L) {
                                                val targetDay = state.recentDays.firstOrNull { it.date == cell }
                                                    ?: if (state.selectedDayRows.isNotEmpty()) RecentDay(cell, state.selectedDayTotalMinor, state.selectedDayRows) else null
                                                if (targetDay != null) {
                                                    selectedTimelineDay = targetDay
                                                }
                                            } else {
                                                viewModel.selectDay(cell)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Legend
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendItem(color = colors.accent, label = "Spending")
                    LegendRing(color = colors.income, label = "No spending")
                }
            }
        }

        // 2. No-Spend Streak Banner (Correct singular/plural: 1 day vs X days)
        if (state.noSpendDays > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.income.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, colors.income.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RingDot(color = colors.income, size = 11.dp)
                    Text(
                        text = "${state.noSpendDays} ${if (state.noSpendDays == 1) "day" else "days"} with no spending this month",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }

        // 3. Daily Activity Breakdown Cards
        val daysToShow = if (state.selectedDayRows.isNotEmpty()) {
            listOf(RecentDay(state.selectedDate, state.selectedDayTotalMinor, state.selectedDayRows)) +
                state.recentDays.filter { it.date != state.selectedDate }
        } else {
            state.recentDays
        }

        if (daysToShow.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, Color(0xFF22212E)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No spending recorded this month.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                    )
                }
            }
        } else {
            daysToShow.forEach { day ->
                RecentDayCard(
                    day = day,
                    currency = currency,
                    onEdit = onEditTransaction,
                    onOpenTimeline = { selectedTimelineDay = it },
                )
            }
        }

        // Bottom clearance for FloatingNavDock
        Spacer(Modifier.height(120.dp))
    }

    selectedTimelineDay?.let { day ->
        DayTimelineSheet(
            day = day,
            currency = currency,
            onDismiss = { selectedTimelineDay = null },
            onEditTransaction = { txnId ->
                selectedTimelineDay = null
                onEditTransaction(txnId)
            },
            onNavigateDay = { newDay ->
                selectedTimelineDay = newDay
            },
            allDays = state.recentDays.ifEmpty { listOf(day) },
        )
    }
}

/**
 * Calendar day cell with day numbers on all days:
 * - Spent days: Sized bubble in category jewel color with day number inside
 * - No-spend streak days: Day number above crisp green ring
 * - Other/future days: Day number with subtle dot
 * - Today: Surrounded by white circle border
 * - Selected: Surrounded by accent border
 */
@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    spent: Long,
    maxSpend: Long,
    dominantCategory: CategoryEntity?,
    firstSpendDate: LocalDate?,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val today = LocalDate.now()

    val isNoSpend = spent == 0L &&
        firstSpendDate != null &&
        date.isAfter(firstSpendDate) &&
        date.isBefore(today)

    val bubbleFraction = if (maxSpend > 0) (spent.toFloat() / maxSpend).coerceIn(0f, 1f) else 0f

    val bubbleColor = if (dominantCategory != null) {
        CategoryColors.tileColor(dominantCategory.id, dominantCategory.icon, dominantCategory.name)
    } else {
        Color(0xFFF87171)
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .then(
                when {
                    isSelected -> Modifier.border(1.5.dp, colors.income, CircleShape)
                    isToday -> Modifier.border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    else -> Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            spent > 0L -> {
                // Sized spend bubble in category jewel color with day number centered inside
                val bubbleSize = (26f + 9f * bubbleFraction).dp
                Box(
                    modifier = Modifier
                        .size(bubbleSize)
                        .clip(CircleShape)
                        .background(bubbleColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CategoryColors.TileIconDark,
                        fontSize = 11.5.sp,
                    )
                }
            }

            isNoSpend -> {
                // Day number above crisp green ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(1.dp))
                    RingDot(color = colors.income, size = 8.dp)
                }
            }

            else -> {
                // Regular/future day number with subtle dot
                val isFuture = date.isAfter(today)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = if (isFuture) colors.textTertiary.copy(alpha = 0.40f) else colors.textTertiary,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .background(colors.textTertiary.copy(alpha = 0.25f), CircleShape),
                    )
                }
            }
        }
    }
}

/**
 * Activity day card matching the reference:
 * - Bold day number and day-of-week header
 * - Currency total + payment count
 * - Sized coin badges in category colors with compact labels below
 */
@Composable
private fun RecentDayCard(
    day: RecentDay,
    currency: String,
    onEdit: (Long) -> Unit,
    onOpenTimeline: (RecentDay) -> Unit,
) {
    val colors = MoneyishTheme.colors

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, Color(0xFF22212E)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Day number + Day of week (Clickable to open Day Timeline Sheet)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenTimeline(day) },
            ) {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                )
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                )
            }

            // Right side: Payment summary and badges
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${Money.formatMinorWhole(day.totalMinor, currency)} · ${day.rows.size} ${if (day.rows.size == 1) "payment" else "payments"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    modifier = Modifier.clickable { onOpenTimeline(day) },
                )

                val maxAmount = day.rows.maxOf { it.transaction.amountMinor }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    day.rows.take(4).forEach { item ->
                        val bubbleColor = CategoryColors.tileColor(item.category.id, item.category.icon, item.category.name)

                        PaymentBubble(
                            amountText = Money.formatMinorWhole(item.transaction.amountMinor, item.transaction.currencyCode),
                            category = item.category,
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.width(56.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceHigh)
                                    .clickable { onOpenTimeline(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+${day.rows.size - 4}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                )
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Amount-sized payment coin badge with category icon badge below it. */
@Composable
private fun PaymentBubble(
    amountText: String,
    category: CategoryEntity,
    bubbleColor: Color,
    fraction: Float,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val size = (42f + 12f * fraction.coerceIn(0f, 1f)).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.width(56.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bubbleColor)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = CategoryColors.TileIconDark,
                textAlign = TextAlign.Center,
                fontSize = 11.5.sp,
                maxLines = 1,
            )
        }

        // Category icon badge (replaces truncated text like "panner...")
        Surface(
            shape = CircleShape,
            color = bubbleColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, bubbleColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CategoryIcon(
                    categoryId = category.id,
                    iconKey = category.icon,
                    tint = bubbleColor,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun RingDot(color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .border(width = 1.6.dp, color = color, shape = CircleShape),
    )
}

@Composable
private fun LegendItem(color: Color, label: String) {
    val colors = MoneyishTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            fontSize = 11.5.sp,
        )
    }
}

@Composable
private fun LegendRing(color: Color, label: String) {
    val colors = MoneyishTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RingDot(color = color, size = 9.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            fontSize = 11.5.sp,
        )
    }
}
