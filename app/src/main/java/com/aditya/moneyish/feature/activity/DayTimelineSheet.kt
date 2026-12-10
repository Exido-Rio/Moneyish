package com.aditya.moneyish.feature.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.LiquidGlassSheetSurface
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val SheetBackground: Color @Composable get() = MoneyishTheme.colors.surface
private val CloseBtnBg: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val PillBadgeBg: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TimelineTrackColor: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TextMuted: Color @Composable get() = MoneyishTheme.colors.textSecondary
private val TextSubMuted: Color @Composable get() = MoneyishTheme.colors.textTertiary

/**
 * Detailed Day Spending Timeline Modal Bottom Sheet matching reference image:
 * - Top drag handle
 * - Bold day title (e.g. "Friday, November 6") + circular X button
 * - Subheader pill badge (e.g. "₹987 out") + day navigators (< >)
 * - Continuous vertical timeline connecting all transactions with category-colored jewel dots
 * - Transaction item: Time | Dot | Merchant/Note & Category · Account | -Amount
 * - Tap to edit transaction
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayTimelineSheet(
    day: RecentDay,
    currency: String,
    onDismiss: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onNavigateDay: (RecentDay) -> Unit,
    allDays: List<RecentDay>,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val zone = remember { ZoneId.systemDefault() }
    val coroutineScope = rememberCoroutineScope()

    // Chronological ordering: older dates on left, newer dates on right
    val chronologicalDays = remember(allDays, day) {
        val list = if (allDays.any { it.date == day.date }) allDays else allDays + day
        list.sortedBy { it.date }
    }

    val initialPage = remember(day, chronologicalDays) {
        chronologicalDays.indexOfFirst { it.date == day.date }.coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { chronologicalDays.size },
    )

    val currentDay = chronologicalDays.getOrNull(pagerState.currentPage) ?: day

    val formattedDateTitle = remember(currentDay.date) {
        val dayOfWeek = currentDay.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val monthName = currentDay.date.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        "$dayOfWeek, $monthName ${currentDay.date.dayOfMonth}"
    }

    val hasPrevious = pagerState.currentPage > 0 // older day (<)
    val hasNext = pagerState.currentPage < chronologicalDays.size - 1 // newer day (>)

    LaunchedEffect(pagerState.currentPage) {
        chronologicalDays.getOrNull(pagerState.currentPage)?.let {
            onNavigateDay(it)
        }
    }

    val sheetColors = MoneyishTheme.colors
    val isDarkSheet = sheetColors.background.luminance() < 0.5f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDarkSheet) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier,
    ) {
        val colors = MoneyishTheme.colors
        LiquidGlassSheetSurface(
            solidBackground = SheetBackground,
            solidBorderColor = colors.surfaceHigh,
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // 1. Header: Date Title & Close (X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formattedDateTitle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .background(CloseBtnBg, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 2. Sub-header: Total Out Pill Badge & Day Navigation Chevrons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Outflow badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PillBadgeBg)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${Money.formatMinorWhole(currentDay.totalMinor, currency)} out",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                }

                // Previous (<) / Next (>) day chevrons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (hasPrevious) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = hasPrevious,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous Day",
                            tint = if (hasPrevious) colors.textPrimary else colors.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            if (hasNext) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = hasNext,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next Day",
                            tint = if (hasNext) colors.textPrimary else colors.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // 3. Transactions Timeline Pager (Swipe left & right between days!)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 560.dp),
            ) { page ->
                val pageDay = chronologicalDays.getOrNull(page) ?: day
                val sortedRows = remember(pageDay.rows) {
                    pageDay.rows.sortedBy { it.transaction.timestamp }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 36.dp),
                ) {
                val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }
                // Sort transactions chronologically (or reverse as preferred)
                val sortedRows = remember(day.rows) {
                    day.rows.sortedBy { it.transaction.timestamp }
                }

                sortedRows.forEachIndexed { index, item ->
                    val isFirst = index == 0
                    val isLast = index == sortedRows.size - 1

                    val dt = remember(item.transaction.timestamp) {
                        Instant.ofEpochMilli(item.transaction.timestamp).atZone(zone)
                    }
                    val timeStr = remember(dt) { timeFormatter.format(dt) }

                    val catColor = CategoryColors.tileColor(
                        item.category.id,
                        item.category.icon,
                        item.category.name,
                    )

                    val titleText = item.transaction.note?.trim()?.ifEmpty { null }
                        ?: item.category.name
                    val accountSource = item.transaction.source.ifBlank { "Bank" }
                        .replace("AUTO_", "")
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

                    TimelineRowItem(
                        time = timeStr,
                        categoryColor = catColor,
                        title = titleText,
                        categoryName = item.category.name,
                        accountSource = accountSource,
                        captureFlag = item.transaction.captureFlag,
                        amountMinor = item.transaction.amountMinor,
                        currencyCode = item.transaction.currencyCode,
                        isExpense = item.transaction.type == TransactionType.EXPENSE.name,
                        isFirst = isFirst,
                        isLast = isLast,
                        onClick = { onEditTransaction(item.transaction.id) },
                    )
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
        }
    }
}

@Composable
private fun TimelineRowItem(
    time: String,
    categoryColor: Color,
    title: String,
    categoryName: String,
    accountSource: String,
    captureFlag: String?,
    amountMinor: Long,
    currencyCode: String,
    isExpense: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Column: Time (e.g. "12:18 AM")
        Text(
            text = time,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.width(64.dp),
        )

        Spacer(Modifier.width(12.dp))

        // Center Column: Timeline Track Line & Category Jewel Dot
        Box(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            // Track line connecting top and bottom
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(if (isFirst) Color.Transparent else TimelineTrackColor),
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(if (isLast) Color.Transparent else TimelineTrackColor),
                )
            }

            // Category Jewel Dot
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(categoryColor),
            )
        }

        Spacer(Modifier.width(12.dp))

        // Right Column: Title + Subtitle
        val colors = MoneyishTheme.colors
        val flagLabel = when (captureFlag) {
            "DUPLICATE" -> "Duplicate?"
            "SELF_TRANSFER" -> "Self-transfer?"
            "NEEDS_CATEGORY" -> "Needs category"
            else -> null
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOfNotNull("$categoryName · $accountSource", flagLabel).joinToString(" · "),
                fontSize = 12.sp,
                color = if (flagLabel != null) Color(0xFFF5A524) else TextSubMuted,
            )
        }

        // Far Right Column: -₹Amount
        val amountPrefix = if (isExpense) "-${Money.formatMinorCompact(amountMinor, currencyCode)}" else "+${Money.formatMinorCompact(amountMinor, currencyCode)}"
        Text(
            text = amountPrefix,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (isExpense) colors.textPrimary else Color(0xFF34D399),
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

