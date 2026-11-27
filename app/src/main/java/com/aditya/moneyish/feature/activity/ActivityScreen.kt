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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.sqrt

// Dedicated Surface & Styling Constants for Calendar Screen
private val ScreenBgDark = Color(0xFF0B0B0D)
private val CardBgDark = Color(0xFF141418)
private val CardBorderDark = Color(0xFF26262C)
private val CardBorderWidth = 0.75.dp

// Typography Colors
private val TextMutedGray = Color(0xFF8A8A93)
private val TextSubtleGray = Color(0xFF6B6B74)
private val TextFutureGray = Color(0xFF38383F)
private val DotPastGray = Color(0xFF3A3A42)
private val DotFutureGray = Color(0xFF26262D)

// Brand Mint & Dark Number Colors
private val MintColor = Color(0xFF2ED8A3)
private val DarkNumberColor = Color(0xFF0B0B0D)

// Softer Spending Day Palette
private val SoftSky = Color(0xFF5AC8FA)     // food/sky
private val SoftViolet = Color(0xFFB79CFF)  // violet
private val SoftLime = Color(0xFF9FE05A)    // lime
private val SoftPink = Color(0xFFF25C9A)    // pink
private val DeepViolet = Color(0xFF9B6DFF)  // highest-spend day

private fun tabularStyle(
    weight: FontWeight = FontWeight.Normal,
    size: TextUnit = 13.sp,
    color: Color = Color.Unspecified,
    align: TextAlign = TextAlign.Unspecified,
): androidx.compose.ui.text.TextStyle = androidx.compose.ui.text.TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = weight,
    fontSize = size,
    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    color = color,
    textAlign = align,
)

/**
 * Resolves category colors to the calmer 4-color palette requested for the Calendar:
 * food/sky #5AC8FA, violet #B79CFF, lime #9FE05A, pink #F25C9A.
 */
private fun calendarCategoryColor(categoryId: Long, iconKey: String? = null, categoryName: String? = null): Color {
    val name = categoryName?.lowercase(Locale.ROOT) ?: ""
    val key = iconKey?.lowercase(Locale.ROOT) ?: ""
    return when {
        categoryId == 1L || "food" in name || "dine" in name || "meal" in name || "cafe" in name || "restaurant" in name || "cyan" in key || "sky" in key || "blue" in key -> SoftSky
        categoryId in listOf(3L, 4L, 6L) || "transport" in name || "health" in name || "bill" in name || "fuel" in name || "green" in key || "lime" in key || "teal" in key -> SoftLime
        categoryId in listOf(2L, 5L) || "shop" in name || "movie" in name || "fun" in name || "pink" in key || "rose" in key || "red" in key || "coral" in key -> SoftPink
        else -> {
            val palette = listOf(SoftSky, SoftViolet, SoftLime, SoftPink)
            palette[(categoryId.hashCode().and(0x7fffffff)) % palette.size]
        }
    }
}

/**
 * Premium Activity Calendar Screen:
 * - Surfaces: #141418 with 0.75dp #26262C border, radius 28 (calendar) and 24 (day cards). Screen background #0B0B0D.
 * - Typography: Inter Regular, Medium, SemiBold. Tabular figures for amounts.
 * - Softer spending bubbles and mint streak accents.
 */
@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
    onEditTransaction: (Long) -> Unit = {},
    viewModel: ActivityViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    val screenBg = glassScreenBackground(if (isDark) ScreenBgDark else colors.background)
    val cardBg = glassSurfaceColor(if (isDark) CardBgDark else colors.surface)
    val cardBorder = if (isDark) CardBorderDark else colors.surfaceHigh
    val surfaceBorder = if (isGlass) null else BorderStroke(CardBorderWidth, cardBorder)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency
    var selectedTimelineDay by remember { mutableStateOf<RecentDay?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Calendar Card (radius 28dp, background #141418, 0.75dp border #26262C)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = surfaceBorder,
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(RoundedCornerShape(28.dp), borderWidth = CardBorderWidth),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Month Header: < Month Year > + "₹X spent"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::previousMonth,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = TextMutedGray,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.monthTitle.ifBlank { "November 2026" },
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color.White else colors.textPrimary,
                            fontSize = 18.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Money.formatMinorWhole(state.monthTotalMinor, currency) + " spent",
                            style = tabularStyle(
                                weight = FontWeight.Normal,
                                size = 13.sp,
                                color = TextMutedGray,
                            ),
                        )
                    }

                    IconButton(
                        onClick = viewModel::nextMonth,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next Month",
                            tint = TextMutedGray,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Weekday Headers (12sp Medium #8A8A93)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = TextMutedGray,
                                fontSize = 12.sp,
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
                                        isDark = isDark,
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

                Spacer(Modifier.height(6.dp))

                // Legend: violet dot "Spending", mint ring "No spending". 13sp Medium #8A8A93.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(SoftViolet, CircleShape),
                        )
                        Text(
                            text = "Spending",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = TextMutedGray,
                            fontSize = 13.sp,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RingDot(color = MintColor, size = 9.dp, strokeWidth = 1.6.dp)
                        Text(
                            text = "No spending",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = TextMutedGray,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        // 2. Banner ("1 day with no spending this month")
        // 40dp tall, fully rounded. Fill: mint at ~9%. Border: mint at ~32%. Mint ring icon, 14.5sp Medium white text.
        if (state.noSpendDays > 0) {
            Surface(
                shape = CircleShape,
                color = if (isGlass) Color.Transparent else if (isDark) MintColor.copy(alpha = 0.09f) else MintColor.copy(alpha = 0.12f),
                border = if (isGlass) null else BorderStroke(1.dp, MintColor.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        borderWidth = 1.dp,
                        tintOverride = MintColor.copy(alpha = 0.24f),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RingDot(color = MintColor, size = 12.dp, strokeWidth = 1.6.dp)
                    Text(
                        text = "${state.noSpendDays} ${if (state.noSpendDays == 1) "day" else "days"} with no spending this month",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color.White else colors.textPrimary,
                        fontSize = 14.5.sp,
                    )
                }
            }
        }

        // 3. Daily Activity Breakdown Cards (radius 24dp, background #141418, 0.75dp border #26262C)
        val daysToShow = if (state.selectedDayRows.isNotEmpty()) {
            listOf(RecentDay(state.selectedDate, state.selectedDayTotalMinor, state.selectedDayRows)) +
                state.recentDays.filter { it.date != state.selectedDate }
        } else {
            state.recentDays
        }

        if (daysToShow.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = surfaceBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(24.dp), borderWidth = CardBorderWidth),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No spending recorded this month.",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        color = TextMutedGray,
                        fontSize = 14.sp,
                    )
                }
            }
        } else {
            daysToShow.forEach { day ->
                RecentDayCard(
                    day = day,
                    currency = currency,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    isDark = isDark,
                    onEdit = onEditTransaction,
                    onOpenTimeline = { selectedTimelineDay = it },
                )
            }
        }

        // Bottom clearance: next card peeks out under the bottom nav and fades into the background
        Spacer(Modifier.height(110.dp))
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
 * Calendar day cell:
 * - Date numbers: 14.5sp Medium
 * - Past days with no data: #6B6B74 with a small #3A3A42 dot below
 * - Future days: #38383F with a dimmer dot
 * - Spending days: 35dp filled circles with dark #0B0B0D numbers in softer colours:
 *     food/sky #5AC8FA, violet #B79CFF, lime #9FE05A, pink #F25C9A
 *     highest-spend day uses deeper violet #9B6DFF with white number
 * - No-spending day: white number, small 1.6dp mint #2ED8A3 ring below it
 * - Today: 38dp circle outline, 1.6dp mint stroke, white number, small gray dot below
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
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val today = LocalDate.now()

    val isNoSpend = spent == 0L &&
        firstSpendDate != null &&
        date.isAfter(firstSpendDate) &&
        date.isBefore(today)

    val isFuture = date.isAfter(today)

    Box(
        modifier = Modifier
            .size(38.dp)
            .then(
                when {
                    isToday -> Modifier.border(1.6.dp, MintColor, CircleShape)
                    isSelected -> Modifier.border(1.6.dp, MintColor.copy(alpha = 0.55f), CircleShape)
                    else -> Modifier
                }
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            spent > 0L -> {
                // Spending days: 35dp filled circles with dark #0B0B0D numbers
                val isHighestSpend = maxSpend > 0L && spent == maxSpend
                val bubbleColor = if (isHighestSpend) {
                    DeepViolet
                } else {
                    calendarCategoryColor(dominantCategory?.id ?: 0L, dominantCategory?.icon, dominantCategory?.name)
                }
                val numberColor = if (isHighestSpend) Color.White else DarkNumberColor

                Box(
                    modifier = Modifier
                        .size(35.dp)
                        .clip(CircleShape)
                        .background(bubbleColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = tabularStyle(
                            weight = FontWeight.Medium,
                            size = 14.5.sp,
                            color = numberColor,
                            align = TextAlign.Center,
                        ),
                    )
                }
            }

            isToday -> {
                // Today (no spending): 38dp circle outline, 1.6dp mint stroke, white number, small gray dot below
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = tabularStyle(
                            weight = FontWeight.Medium,
                            size = 14.5.sp,
                            color = if (isDark) Color.White else DarkNumberColor,
                            align = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(1.5.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .background(TextMutedGray, CircleShape),
                    )
                }
            }

            isNoSpend -> {
                // No-spending day: white number, small 1.6dp mint #2ED8A3 ring below it
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = tabularStyle(
                            weight = FontWeight.Medium,
                            size = 14.5.sp,
                            color = if (isDark) Color.White else DarkNumberColor,
                            align = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(1.5.dp))
                    RingDot(color = MintColor, size = 6.dp, strokeWidth = 1.6.dp)
                }
            }

            isFuture -> {
                // Future days: #38383F with a dimmer dot
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = tabularStyle(
                            weight = FontWeight.Medium,
                            size = 14.5.sp,
                            color = TextFutureGray,
                            align = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(2.5.dp)
                            .background(DotFutureGray, CircleShape),
                    )
                }
            }

            else -> {
                // Past days with no data: #6B6B74 with a small #3A3A42 dot below
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = tabularStyle(
                            weight = FontWeight.Medium,
                            size = 14.5.sp,
                            color = TextSubtleGray,
                            align = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .background(DotPastGray, CircleShape),
                    )
                }
            }
        }
    }
}

/**
 * Activity day card:
 * - Left: date 30sp SemiBold white with weekday 11.5sp Medium #8A8A93 under it.
 * - Summary line: 16sp SemiBold.
 * - Payment bubbles: radius = 19 + 8*sqrt(amount)/sqrt(250) dp, 10dp gap, amount 13.5sp SemiBold dark text.
 * - Category icon under each bubble: 21dp circle, fill = category colour at 18%, 1dp border at 55%, icon in category colour.
 * - "+N" overflow chip: 30dp wide, rounded, fill #1D1D23, text #8A8A93.
 */
@Composable
private fun RecentDayCard(
    day: RecentDay,
    currency: String,
    cardBg: Color,
    cardBorder: Color,
    isDark: Boolean,
    onEdit: (Long) -> Unit,
    onOpenTimeline: (RecentDay) -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = if (isGlass) null else BorderStroke(CardBorderWidth, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp), borderWidth = CardBorderWidth),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Left: date 30sp SemiBold white with weekday 11.5sp Medium #8A8A93 under it
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenTimeline(day) },
            ) {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = tabularStyle(
                        weight = FontWeight.SemiBold,
                        size = 30.sp,
                        color = if (isDark) Color.White else DarkNumberColor,
                        align = TextAlign.Center,
                    ),
                )
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    color = TextMutedGray,
                    fontSize = 11.5.sp,
                )
            }

            // Right: Summary line and payment bubbles
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Summary line (e.g. "₹2,185 · 6 payments"): 16sp SemiBold
                Text(
                    text = "${Money.formatMinorWhole(day.totalMinor, currency)} · ${day.rows.size} ${if (day.rows.size == 1) "payment" else "payments"}",
                    style = tabularStyle(
                        weight = FontWeight.SemiBold,
                        size = 16.sp,
                        color = if (isDark) Color.White else DarkNumberColor,
                    ),
                    modifier = Modifier.clickable { onOpenTimeline(day) },
                )

                // Row of payment bubbles (10dp gap)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    day.rows.take(4).forEach { item ->
                        val bubbleColor = calendarCategoryColor(item.category.id, item.category.icon, item.category.name)
                        // radius = 19 + 8 * sqrt(amount) / sqrt(250) dp
                        val amountWhole = (item.transaction.amountMinor / 100.0).coerceAtLeast(1.0)
                        val sqrtRatio = (sqrt(amountWhole) / sqrt(250.0)).toFloat()
                        val radius = (19f + 8f * sqrtRatio).coerceIn(19f, 29f).dp
                        val diameter = radius * 2

                        PaymentBubble(
                            amountText = Money.formatMinorWhole(item.transaction.amountMinor, item.transaction.currencyCode),
                            category = item.category,
                            bubbleColor = bubbleColor,
                            diameter = diameter,
                            onClick = { onEdit(item.transaction.id) },
                        )
                    }

                    // "+N" overflow chip: 30dp wide, rounded, fill #1D1D23, text #8A8A93
                    if (day.rows.size > 4) {
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1D1D23))
                                .clickable { onOpenTimeline(day) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${day.rows.size - 4}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = TextMutedGray,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Payment bubble:
 * - Sized circle with amount in 13.5sp SemiBold dark text
 * - Category icon under bubble: 21dp circle, fill = category colour at 18%, 1dp border at 55%, icon in category colour
 */
@Composable
private fun PaymentBubble(
    amountText: String,
    category: CategoryEntity,
    bubbleColor: Color,
    diameter: Dp,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .background(bubbleColor)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = amountText,
                style = tabularStyle(
                    weight = FontWeight.SemiBold,
                    size = 13.5.sp,
                    color = DarkNumberColor,
                    align = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }

        // Category icon under each bubble: 21dp circle, fill = category colour at 18%, 1dp border at 55%, icon in the category colour
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(CircleShape)
                .background(bubbleColor.copy(alpha = 0.18f))
                .border(1.dp, bubbleColor.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            CategoryIcon(
                categoryId = category.id,
                iconKey = category.icon,
                tint = bubbleColor,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

@Composable
private fun RingDot(
    color: Color,
    size: Dp,
    strokeWidth: Dp = 1.6.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .border(width = strokeWidth, color = color, shape = CircleShape),
    )
}
