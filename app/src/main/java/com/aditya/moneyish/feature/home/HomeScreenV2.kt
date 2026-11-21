package com.aditya.moneyish.feature.home

import android.content.res.Configuration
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.BrandMark
import com.aditya.moneyish.core.design.components.CategoryArcSlice
import com.aditya.moneyish.core.design.components.CategoryChipsGrid
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryGridItem
import com.aditya.moneyish.core.design.components.DateHeader
import com.aditya.moneyish.core.design.components.DrainGauge
import com.aditya.moneyish.core.design.components.PaceChip
import com.aditya.moneyish.core.design.components.RimSlice
import com.aditya.moneyish.core.design.components.SafeSpendHeroCard
import com.aditya.moneyish.core.design.components.SplitBentoCard
import com.aditya.moneyish.core.design.components.TransactionRow
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.SafeToSpendCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * HomeScreenV2: Minimal, Apple-style premium dashboard.
 * - Single hero number with 240° segmented tachometer gauge.
 * - Position-based coloring (mint -> amber -> coral) + calendar pace notch.
 * - Reactive pace status pill (spent% / elapsed%).
 * - Category budget chip row (never colors gauge).
 * - Safe-to-spend-today hero card (turns amber/coral at ₹0).
 * - Calm secondary bento metrics (no alarming negative net worth).
 * - Date-grouped recent ledger without stray punctuation.
 * - Soft fade scrim behind the floating dock.
 */
@Composable
fun HomeScreenV2(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onEditTransaction: ((Long) -> Unit)? = null,
    onOpenKeypad: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors
    val viewModel: HomeViewModel = org.koin.androidx.compose.koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }
    var showBreakdownSheet by remember { mutableStateOf(false) }

    val handleOpenKeypad = onOpenKeypad ?: { showKeypad = true }

    HomeScreenV2Content(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenBreakdown = { showBreakdownSheet = true },
        onNavigateToActivity = onNavigateToActivity,
        onOpenBudgetDialog = { showBudgetDialog = true },
        onOpenKeypad = handleOpenKeypad,
        onEditTransaction = { id ->
            if (onEditTransaction != null) {
                onEditTransaction(id)
            } else {
                editId = id
                showAddSheet = true
            }
        },
        modifier = modifier,
    )

    if (showBreakdownSheet) {
        MonthBreakdownSheet(
            state = state,
            onDismiss = { showBreakdownSheet = false },
            onEditTransaction = { id ->
                showBreakdownSheet = false
                if (onEditTransaction != null) {
                    onEditTransaction(id)
                } else {
                    editId = id
                    showAddSheet = true
                }
            },
        )
    }

    if (showKeypad) {
        AnimatedVisibility(
            visible = true,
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
        var budgetInput by remember(state.budgetMinor) {
            mutableStateOf(
                state.budgetMinor?.let { Money.formatDecimal(it, state.homeCurrency) } ?: "",
            )
        }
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

@Composable
fun HomeScreenV2Content(
    state: HomeUiState,
    onOpenSettings: () -> Unit = {},
    onOpenBreakdown: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onOpenBudgetDialog: () -> Unit = {},
    onOpenKeypad: () -> Unit = {},
    onEditTransaction: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    val today = remember { LocalDate.now() }
    val ym = remember { YearMonth.of(today.year, today.month) }
    val daysInMonth = ym.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth

    val left = state.leftToSpendMinor
    val budget = state.budgetMinor
    val spentFraction = state.budgetFraction ?: 0f
    val elapsedFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.01f, 1f)
    val isOverBudget = (left ?: 0L) < 0L

    val remainingFraction = if (budget != null && budget > 0L) {
        ((budget - state.spentMinor).toFloat() / budget.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val overAmount = if (isOverBudget && left != null) -left else 0L

    val safeSpendResult = remember(left, state.spentTodayMinor, state.daysLeftInMonth, budget) {
        SafeToSpendCalculator.calculate(
            leftPaise = left,
            spentTodayPaise = state.spentTodayMinor,
            daysLeftInMonth = state.daysLeftInMonth,
            budgetPaise = budget,
        )
    }

    val safeTodayText = if (safeSpendResult.isOverToday) {
        Money.formatMinorWhole(0L, state.homeCurrency)
    } else {
        Money.formatMinorWhole(safeSpendResult.safeTodayPaise, state.homeCurrency)
    }

    val supportingText = if (!safeSpendResult.hasBudget) {
        "Set a monthly budget to unlock daily pace"
    } else if (safeSpendResult.isOverToday) {
        val overText = Money.formatMinorWhole(safeSpendResult.overTodayPaise, state.homeCurrency)
        val tomorrowText = Money.formatMinorWhole(safeSpendResult.tomorrowDailyPaise, state.homeCurrency)
        "$overText over today · ≈ $tomorrowText/day from tomorrow"
    } else {
        val dailyText = Money.formatMinorWhole(safeSpendResult.safeTodayPaise, state.homeCurrency)
        "≈ $dailyText/day for the rest of the month"
    }

    val spentFractionToday = if (safeSpendResult.allowancePaise > 0L) {
        (state.spentTodayMinor.toFloat() / safeSpendResult.allowancePaise.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    // Category slices for the fan gauge (derived from full month category summaries, not 50-item recent list)
    val categorySlices = remember(state.categorySummaries) {
        state.categorySummaries.map { summary ->
            val cat = summary.category
            val color = CategoryColors.tileColor(cat.id, cat.icon, cat.name)
            CategoryArcSlice(
                categoryId = cat.id,
                name = cat.name,
                amountMinor = summary.totalMinor,
                color = color,
            )
        }
    }

    // Category rim arc slices: top 4 (>=3% spend) + neutral grey "Other"
    val rimPalette = remember(colors) {
        listOf(
            colors.gaugeRimLavender,
            colors.gaugeRimTeal,
            colors.gaugeRimOrchid,
            colors.gaugeRimSky,
            colors.gaugeRimSand,
        )
    }
    val categoryRimSlices = remember(categorySlices, rimPalette, colors.gaugeRimOther) {
        buildCategoryRimSlices(categorySlices, rimPalette, colors.gaugeRimOther)
    }

    // Category chips for the 2-column wrapping FlowRow
    val categoryGridItems = remember(categorySlices) {
        categorySlices.map { slice ->
            CategoryGridItem(
                categoryId = slice.categoryId,
                name = slice.name,
                spentText = Money.formatMinorWhole(slice.amountMinor, state.homeCurrency),
                limitText = null,
                dotColor = slice.color,
            )
        }
    }

    // Top expense category
    val topCategory = categoryGridItems.firstOrNull()

    // Date-grouped transactions
    val groupedRecent = remember(state.recent) {
        state.recent.take(8).groupBy { item ->
            val itemDate = Instant.ofEpochMilli(item.transaction.timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            when {
                itemDate == today -> "Today"
                itemDate == today.minusDays(1) -> "Yesterday"
                else -> itemDate.format(DateTimeFormatter.ofPattern("d MMM, EEE", Money.DISPLAY_LOCALE))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Sleek single-row header (Settings button removed to free up space; already in dock)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrandMark(size = 24.dp)
                Text(
                    text = "Moneyish",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                )
                Text(
                    text = "•",
                    color = colors.textTertiary.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                )
                Text(
                    text = state.monthTitle.ifBlank { "November 2026" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    fontSize = 13.sp,
                )
            }

            val talkBackDesc = if (budget != null) {
                if (isOverBudget) {
                    "${Money.formatMinorWhole(overAmount, state.homeCurrency)} over budget of ${Money.formatMinorWhole(budget, state.homeCurrency)}, day $dayOfMonth of $daysInMonth, over pace"
                } else {
                    val remainPct = (remainingFraction * 100).toInt()
                    val paceRatio = if (elapsedFraction > 0.001f) spentFraction / elapsedFraction else 0f
                    val paceDesc = when {
                        paceRatio <= 1.0f -> "on pace"
                        paceRatio <= 1.25f -> "slightly over"
                        else -> "over pace"
                    }
                    "${Money.formatMinorWhole(left ?: 0L, state.homeCurrency)} left of ${Money.formatMinorWhole(budget, state.homeCurrency)}, $remainPct% remaining, day $dayOfMonth of $daysInMonth, $paceDesc"
                }
            } else "No budget set."

            // 1. Drain-style Tachometer Gauge (Remaining budget lights ticks, pace notch, category rim arc)
            DrainGauge(
                remainingFraction = remainingFraction,
                elapsedFraction = elapsedFraction,
                amountText = if (left != null) Money.formatMinorWhole(left, state.homeCurrency) else "—",
                budgetText = if (budget != null) "of ${Money.formatMinorWhole(budget, state.homeCurrency)} budget" else "Tap to set budget",
                isOverBudget = isOverBudget,
                overAmountText = Money.formatMinorWhole(overAmount, state.homeCurrency) + " over",
                categoryRimSlices = categoryRimSlices,
                selectedCategoryId = selectedCategoryId,
                talkBackDescription = talkBackDesc,
                onCenterClick = onOpenBudgetDialog,
                height = 185.dp,
                amountMinor = if (!isOverBudget) left else null,
                currencyCode = state.homeCurrency,
            )

            // 2. Pace Ratio Status Pill
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PaceChip(
                    spentFraction = if (budget != null) spentFraction else null,
                    elapsedFraction = elapsedFraction,
                )
            }

            // 3. Capped 2-Column Category Grid with interactive tick highlight & inline expansion
            if (categoryGridItems.isNotEmpty()) {
                CategoryChipsGrid(
                    items = categoryGridItems,
                    selectedCategoryId = selectedCategoryId,
                    onCategoryClick = { clickedId ->
                        selectedCategoryId = if (selectedCategoryId == clickedId) null else clickedId
                    },
                )
            }

            // 4. Safe-to-Spend Hero Card
            SafeSpendHeroCard(
                safeTodayText = safeTodayText,
                supportingText = supportingText,
                daysLeftText = "${state.daysLeftInMonth} ${if (state.daysLeftInMonth == 1) "day" else "days"} left",
                spentFraction = spentFractionToday,
                isOverToday = safeSpendResult.isOverToday,
                isOverMonthBudget = isOverBudget,
                onClick = onNavigateToActivity,
            )

            // 5. Compact Split Bento Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SplitBentoCard(
                    tag = "TOP SPEND",
                    dotColor = colors.travel,
                    amountText = topCategory?.spentText ?: Money.formatMinorWhole(0L, state.homeCurrency),
                    captionText = topCategory?.let { "${it.name} · highest" } ?: "No spends yet",
                    modifier = Modifier.weight(1f),
                )

                if (state.upcomingBill != null) {
                    val bill = state.upcomingBill
                    val daysLeft = state.upcomingBillDaysLeft
                    val isOverdue = daysLeft < 0
                    val overdueDays = if (isOverdue) -daysLeft else 0
                    val overdueUnit = if (overdueDays == 1) "day" else "days"

                    // Proper status text, tag and colors:
                    // Overdue: Red
                    // Due today (0) / Due tomorrow (1): Amber
                    // 2 to 7 days: Neutral/App theme teal
                    // > 7 days: Date + count by calendar
                    val (tag, daysText, statusColor) = when {
                        isOverdue -> Triple(
                            "OVERDUE",
                            "overdue by $overdueDays $overdueUnit",
                            colors.spend, // Vibrant Red
                        )
                        daysLeft == 0 -> Triple(
                            "DUE TODAY",
                            "due today",
                            Color(0xFFFFB300), // Amber
                        )
                        daysLeft == 1 -> Triple(
                            "DUE TOMORROW",
                            "due tomorrow",
                            Color(0xFFFFB300), // Amber
                        )
                        daysLeft in 2..7 -> Triple(
                            "NEXT BILL",
                            "in $daysLeft days",
                            colors.accent, // App Theme
                        )
                        else -> {
                            val targetDate = today.plusDays(daysLeft.toLong())
                            val dateStr = targetDate.format(DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE))
                            Triple(
                                "NEXT BILL",
                                "in $daysLeft days ($dateStr)",
                                colors.accent, // App Theme
                            )
                        }
                    }

                    SplitBentoCard(
                        tag = tag,
                        dotColor = statusColor,
                        tagColor = statusColor,
                        amountText = Money.formatMinorWhole(bill.amountMinor, state.homeCurrency),
                        captionText = "${bill.title} · $daysText",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings,
                    )
                } else {
                    SplitBentoCard(
                        tag = "MONTH SPENT",
                        dotColor = if (isOverBudget) colors.spend else colors.income,
                        amountText = Money.formatMinorWhole(state.spentMinor, state.homeCurrency),
                        captionText = if (budget != null) "${(spentFraction * 100).toInt()}% of budget" else "Total spent",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBudgetDialog,
                    )
                }
            }

            // 6. Recent Transactions Grouped by Date
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                TextButton(onClick = onOpenBreakdown) {
                    Text("See all ›", style = MaterialTheme.typography.labelMedium, color = colors.income)
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF23222D)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = Dimens.space14, vertical = Dimens.space6)) {
                    if (state.recent.isEmpty() && !state.loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.space24),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No transactions yet — tap + to log one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                    }

                    groupedRecent.forEach { (dateLabel, txns) ->
                        DateHeader(text = dateLabel)
                        txns.forEachIndexed { index, item ->
                            TransactionRow(
                                item = item,
                                showDate = false,
                                onClick = { onEditTransaction(item.transaction.id) },
                            )
                            if (index < txns.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.surfaceHigh.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom clearance so content scrolls completely above floating navigation dock
            Spacer(Modifier.height(115.dp))
        }

        // Soft gradient fade scrim behind floating dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.30f to colors.background.copy(alpha = 0.35f),
                            0.60f to colors.background.copy(alpha = 0.80f),
                            0.85f to colors.background.copy(alpha = 0.96f),
                            1.0f to colors.background,
                        ),
                    ),
                ),
        )
    }
}

/**
 * Builds category rim arc segments:
 * - Top 4 categories with at least 3% share of total spend.
 * - Group the rest (including any category under 3%) into a neutral grey "Other".
 */
private fun buildCategoryRimSlices(
    expenses: List<CategoryArcSlice>,
    palette: List<Color>,
    otherColor: Color,
): List<RimSlice> {
    val totalSpend = expenses.sumOf { it.amountMinor }
    if (totalSpend <= 0L) return emptyList()

    val totalFloat = totalSpend.toFloat()
    val withFractions = expenses.map { slice ->
        slice to (slice.amountMinor.toFloat() / totalFloat)
    }.sortedByDescending { it.second }

    // Slices with >= 3% share
    val qualified = withFractions.filter { it.second >= 0.03f }
    val top4 = qualified.take(4)
    val top4Ids = top4.map { it.first.categoryId }.toSet()

    val remainder = withFractions.filter { it.first.categoryId !in top4Ids }
    val remainderFraction = remainder.sumOf { it.second.toDouble() }.toFloat()

    val result = mutableListOf<RimSlice>()
    top4.forEachIndexed { index, (slice, fraction) ->
        val color = palette[index % palette.size]
        result.add(
            RimSlice(
                categoryId = slice.categoryId,
                name = slice.name,
                fraction = fraction,
                color = color,
            ),
        )
    }

    if (remainderFraction > 0f) {
        result.add(
            RimSlice(
                categoryId = null,
                name = "Other",
                fraction = remainderFraction,
                color = otherColor,
            ),
        )
    }

    return result
}

// ── PREVIEWS ───────────────────────────────────────────────────

private fun mockState(
    budget: Long? = 7_000_00L,
    spent: Long = 2_500_00L,
    safeToday: Long = 140_00L,
): HomeUiState {
    val catFood = CategoryEntity(id = 1, name = "Food", type = "EXPENSE", isUserCreated = false)
    val catWifi = CategoryEntity(id = 6, name = "Housing", type = "EXPENSE", isUserCreated = false)

    return HomeUiState(
        loading = false,
        monthKey = "2026-11",
        monthTitle = "November 2026",
        homeCurrency = "INR",
        budgetMinor = budget,
        spentMinor = spent,
        spentTodayMinor = 350_00L,
        balanceMinor = 3_507_00L,
        daysLeftInMonth = 19,
        recent = listOf(
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 1,
                    type = "EXPENSE",
                    amountMinor = 350_00L,
                    currencyCode = "INR",
                    categoryId = 1,
                    note = "Dinner at Olive",
                    timestamp = System.currentTimeMillis(),
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                ),
                category = catFood,
            ),
            TransactionWithCategory(
                transaction = TransactionEntity(
                    id = 2,
                    type = "EXPENSE",
                    amountMinor = 746_00L,
                    currencyCode = "INR",
                    categoryId = 6,
                    note = "Wifi Fiber",
                    timestamp = System.currentTimeMillis() - 86_400_000L,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                ),
                category = catWifi,
            ),
        ),
    )
}

@Preview(name = "1. On Pace", showBackground = true, backgroundColor = 0xFF08080A)
@Composable
fun OnPacePreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = mockState(budget = 10_000_00L, spent = 2_500_00L))
    }
}

@Preview(name = "2. Slightly Over Pace", showBackground = true, backgroundColor = 0xFF08080A)
@Composable
fun SlightlyOverPreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = mockState(budget = 7_000_00L, spent = 3_500_00L))
    }
}

@Preview(name = "3. Over Budget", showBackground = true, backgroundColor = 0xFF08080A)
@Composable
fun OverBudgetPreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = mockState(budget = 5_000_00L, spent = 5_800_00L))
    }
}

@Preview(name = "4. Empty State", showBackground = true, backgroundColor = 0xFF08080A)
@Composable
fun EmptyStatePreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = HomeUiState(loading = false, budgetMinor = null, recent = emptyList()))
    }
}

@Preview(
    name = "5. Large Font Accessibility",
    showBackground = true,
    backgroundColor = 0xFF08080A,
    fontScale = 1.5f,
)
@Composable
fun LargeFontAccessibilityPreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = mockState(budget = 7_000_00L, spent = 2_800_00L))
    }
}

@Preview(name = "6. Extreme Values", showBackground = true, backgroundColor = 0xFF08080A)
@Composable
fun ExtremeValuesPreview() {
    MoneyishTheme {
        HomeScreenV2Content(state = mockState(budget = 300_000_00L, spent = 149_784_00L))
    }
}
