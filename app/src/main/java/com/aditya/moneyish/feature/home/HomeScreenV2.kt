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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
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
import com.aditya.moneyish.core.money.TransactionType
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class SafeSpendCardUi(
    val heroText: String,
    val heroColor: Color,
    val dotColor: Color,
    val showProgressBar: Boolean,
    val spentFraction: Float,
    val barColor: Color,
    val progressLabel: String?,
    val supportingText: String,
    val contentDescription: String,
)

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

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDate()
    }

    var showAddSheet by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }
    var showBreakdownSheet by remember { mutableStateOf(false) }

    val handleOpenKeypad = onOpenKeypad ?: { showKeypad = true }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    HomeScreenV2Content(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenBreakdown = { showBreakdownSheet = true },
        onNavigateToActivity = onNavigateToActivity,
        onOpenBudgetDialog = { showBudgetDialog = true },
        onOpenKeypad = handleOpenKeypad,
        onMarkBillPaid = { bill ->
            val prevKey = bill.lastPaidMonthKey
            viewModel.markBillPaid(bill) { txId ->
                if (txId > 0L) {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = "${bill.title} marked paid",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.unmarkBillPaid(bill.id, prevKey, txId)
                        }
                    }
                }
            }
        },
        snackbarHostState = snackbarHostState,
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
    onMarkBillPaid: (RecurringBillEntity) -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    onEditTransaction: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    val today = remember { LocalDate.now() }
    val ym = remember { YearMonth.of(today.year, today.month) }
    val daysInMonth = ym.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth

    val budget = state.budgetMinor
    val everydaySpend = state.everydaySpendMinor
    val left = state.leftToSpendMinor
    val elapsedFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.01f, 1f)
    val isOverBudget = (left ?: 0L) < 0L

    // R = (everyday budget - everyday spend) / everyday budget
    val rFraction = if (budget != null && budget > 0L) {
        (budget - everydaySpend).toFloat() / budget.toFloat()
    } else 0f
    val remainingFraction = rFraction.coerceIn(0f, 1f)
    val spentFraction = (1f - rFraction).coerceAtLeast(0f)

    val overAmount = if (isOverBudget && left != null) -left else 0L

    val calc = state.safeToSpendCalculation
    val daysUnit = if (state.daysLeftInMonth == 1) "day" else "days"
    val daysLeftText = "${state.daysLeftInMonth} $daysUnit left"
    val currency = state.homeCurrency

    val safeSpendUi = when {
        budget == null || calc == null -> {
            SafeSpendCardUi(
                heroText = "—",
                heroColor = colors.textPrimary,
                dotColor = colors.income,
                showProgressBar = false,
                spentFraction = 0f,
                barColor = colors.income,
                progressLabel = null,
                supportingText = "Set a monthly budget to unlock daily pace",
                contentDescription = "Safe to spend. Set a monthly budget to unlock daily pace. $daysLeftText.",
            )
        }
        calc.displayedAllowanceMinor == 0L -> {
            val msg = if (calc.billsCoverRemainder) {
                "Bills due (${Money.formatMinorWhole(calc.reservedBills0Minor, currency)}) cover what's left this month"
            } else {
                "Everyday budget used up"
            }
            SafeSpendCardUi(
                heroText = "${Money.formatMinorWhole(0L, currency)} safe today",
                heroColor = colors.textPrimary,
                dotColor = colors.travel,
                showProgressBar = false,
                spentFraction = 0f,
                barColor = colors.income,
                progressLabel = null,
                supportingText = msg,
                contentDescription = "${Money.formatMinorWhole(0L, currency)} safe today. $msg. $daysLeftText.",
            )
        }
        calc.isOverToday -> {
            val billsQuiet = if (calc.reservedBills0Minor > 0L) " · ${Money.formatMinorWhole(calc.reservedBills0Minor, currency)} of bills set aside" else ""
            val fromTomorrowPart = if (calc.fromTomorrowMinor != null) {
                "From tomorrow: ${Money.formatMinorWhole(calc.fromTomorrowMinor, currency)}/day"
            } else ""
            val supp = if (fromTomorrowPart.isNotEmpty()) {
                "$fromTomorrowPart$billsQuiet"
            } else if (billsQuiet.isNotEmpty()) {
                billsQuiet.removePrefix(" · ")
            } else ""

            val allowanceStr = Money.formatMinorWhole(calc.displayedAllowanceMinor, currency)
            val overStr = Money.formatMinorWhole(calc.overTodayMinor, currency)
            val fromTomorrowA11y = if (calc.fromTomorrowMinor != null) {
                "From tomorrow ${Money.formatMinorWhole(calc.fromTomorrowMinor, currency)} per day. "
            } else ""

            SafeSpendCardUi(
                heroText = "$overStr over today",
                heroColor = colors.travel, // Calm amber, never red!
                dotColor = colors.travel,
                showProgressBar = true,
                spentFraction = 1f, // Full in amber
                barColor = colors.travel,
                progressLabel = null,
                supportingText = supp,
                contentDescription = "$overStr over today's $allowanceStr. $fromTomorrowA11y$daysLeftText.",
            )
        }
        else -> {
            val leftStr = Money.formatMinorWhole(calc.leftTodayMinor, currency)
            val allowanceStr = Money.formatMinorWhole(calc.displayedAllowanceMinor, currency)
            val usedStr = Money.formatMinorWhole(calc.usedTodayMinor, currency)
            val fraction = if (calc.displayedAllowanceMinor > 0L) {
                (calc.usedTodayMinor.toFloat() / calc.displayedAllowanceMinor.toFloat()).coerceIn(0f, 1f)
            } else 0f

            val billsQuiet = if (calc.reservedBills0Minor > 0L) {
                "${Money.formatMinorWhole(calc.reservedBills0Minor, currency)} of bills set aside"
            } else ""

            SafeSpendCardUi(
                heroText = "$leftStr left today",
                heroColor = colors.textPrimary,
                dotColor = colors.income,
                showProgressBar = true,
                spentFraction = fraction,
                barColor = colors.income,
                progressLabel = "$usedStr of $allowanceStr used",
                supportingText = billsQuiet,
                contentDescription = "$leftStr left today of $allowanceStr. $daysLeftText.${if (billsQuiet.isNotEmpty()) " $billsQuiet." else ""}",
            )
        }
    }

    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    // Everyday expenses only (one-offs excluded from rim and everyday categories)
    val everydayCategorySlices = remember(state.monthExpenses) {
        val everyday = state.monthExpenses.filter { !it.transaction.isOneOff }
        everyday.groupBy { it.category.id }
            .map { (_, items) ->
                val sum = items.sumOf { it.transaction.amountMinor }
                val cat = items.first().category
                val color = CategoryColors.tileColor(cat.id, cat.icon, cat.name)
                CategoryArcSlice(
                    categoryId = cat.id,
                    name = cat.name,
                    amountMinor = sum,
                    color = color,
                )
            }
            .sortedByDescending { it.amountMinor }
    }

    // Category rim arc slices: top 4 (>=3% spend) + neutral grey "Other" (everyday spend only)
    val rimPalette = remember(colors) {
        listOf(
            colors.gaugeRimLavender,
            colors.gaugeRimTeal,
            colors.gaugeRimOrchid,
            colors.gaugeRimSky,
            colors.gaugeRimSand,
        )
    }
    val categoryRimSlices = remember(everydayCategorySlices, rimPalette, colors.gaugeRimOther) {
        buildCategoryRimSlices(everydayCategorySlices, rimPalette, colors.gaugeRimOther)
    }

    // Category chips for the 2-column wrapping FlowRow
    val categoryGridItems = remember(everydayCategorySlices, state.oneOffSpendMinor) {
        val items = everydayCategorySlices.map { slice ->
            CategoryGridItem(
                categoryId = slice.categoryId,
                name = slice.name,
                spentText = Money.formatMinorWhole(slice.amountMinor, state.homeCurrency),
                limitText = null,
                dotColor = slice.color,
            )
        }.toMutableList()

        if (state.oneOffSpendMinor > 0L) {
            items.add(
                CategoryGridItem(
                    categoryId = -999L,
                    name = "One-off",
                    spentText = Money.formatMinorWhole(state.oneOffSpendMinor, state.homeCurrency),
                    limitText = null,
                    dotColor = colors.textTertiary,
                ),
            )
        }
        items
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
                .padding(top = 8.dp, bottom = 88.dp),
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
                    "${Money.formatMinorWhole(overAmount, state.homeCurrency)} over everyday budget of ${Money.formatMinorWhole(budget, state.homeCurrency)}, day $dayOfMonth of $daysInMonth, over pace"
                } else {
                    val remainPct = (remainingFraction * 100).roundToInt()
                    val paceRatio = if (elapsedFraction > 0.001f) spentFraction / elapsedFraction else 0f
                    val paceDesc = when {
                        paceRatio <= 1.0f -> "on pace"
                        paceRatio <= 1.25f -> "slightly over"
                        else -> "over pace"
                    }
                    "${Money.formatMinorWhole(left ?: 0L, state.homeCurrency)} left of ${Money.formatMinorWhole(budget, state.homeCurrency)} everyday budget, $remainPct% remaining, day $dayOfMonth of $daysInMonth, $paceDesc"
                }
            } else "No budget set."

            // 1. Drain-style Tachometer Gauge (Remaining budget lights ticks, pace notch, category rim arc)
            DrainGauge(
                remainingFraction = remainingFraction,
                elapsedFraction = elapsedFraction,
                amountText = if (left != null) Money.formatMinorWhole(left, state.homeCurrency) else "—",
                budgetText = if (budget != null) "of ${Money.formatMinorWhole(budget, state.homeCurrency)} everyday budget" else "Tap to set budget",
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
                heroText = safeSpendUi.heroText,
                heroColor = safeSpendUi.heroColor,
                dotColor = safeSpendUi.dotColor,
                daysLeftText = daysLeftText,
                spentFraction = safeSpendUi.spentFraction,
                barColor = safeSpendUi.barColor,
                showProgressBar = safeSpendUi.showProgressBar,
                progressLabel = safeSpendUi.progressLabel,
                supportingText = safeSpendUi.supportingText,
                contentDescriptionText = safeSpendUi.contentDescription,
                onClick = onNavigateToActivity,
            )

            // 5. Compact Split Bento Metrics (Equal Card Heights)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SplitBentoCard(
                    tag = "TOP SPEND",
                    dotColor = colors.travel,
                    amountText = topCategory?.spentText ?: Money.formatMinorWhole(0L, state.homeCurrency),
                    captionText = topCategory?.let { "${it.name} · highest" } ?: "No spends yet",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                if (state.upcomingBill != null) {
                    val bill = state.upcomingBill
                    val daysLeft = state.upcomingBillDaysLeft
                    val isOverdue = daysLeft < 0
                    val overdueDays = if (isOverdue) -daysLeft else 0
                    val overdueUnit = if (overdueDays == 1) "day" else "days"

                    // Proper status text, tag and colors:
                    // Overdue: Red text only ("OVERDUE")
                    // Due today (0) / Due tomorrow (1): Amber ("NEXT BILL")
                    // Everything else: Neutral ("NEXT BILL")
                    val (tag, daysText, statusColor) = when {
                        isOverdue -> Triple(
                            "OVERDUE",
                            "Overdue by $overdueDays $overdueUnit",
                            colors.spend, // Vibrant Red
                        )
                        daysLeft == 0 -> Triple(
                            "NEXT BILL",
                            "Due today",
                            Color(0xFFFFB300), // Amber
                        )
                        daysLeft == 1 -> Triple(
                            "NEXT BILL",
                            "Due tomorrow",
                            Color(0xFFFFB300), // Amber
                        )
                        else -> Triple(
                            "NEXT BILL",
                            "Due in $daysLeft days",
                            colors.textSecondary, // Neutral
                        )
                    }

                    val canMarkPaid = isOverdue || daysLeft <= 7
                    var isMarkingBill by remember(bill.id, bill.lastPaidMonthKey) { mutableStateOf(false) }

                    SplitBentoCard(
                        tag = tag,
                        dotColor = statusColor,
                        tagColor = statusColor,
                        amountText = Money.formatMinorWhole(bill.amountMinor, state.homeCurrency),
                        captionText = "${bill.title} · $daysText",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = onOpenSettings,
                        actionButton = if (canMarkPaid) {
                            {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceHigh,
                                    border = BorderStroke(0.5.dp, colors.surfaceHigh),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isMarkingBill) {
                                            isMarkingBill = true
                                            onMarkBillPaid(bill)
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Mark paid",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.income,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                            }
                        } else null,
                    )
                } else {
                    SplitBentoCard(
                        tag = "MONTH SPENT",
                        dotColor = if (isOverBudget) colors.spend else colors.income,
                        amountText = Money.formatMinorWhole(state.spentMinor, state.homeCurrency),
                        captionText = if (budget != null) "${(spentFraction * 100).toInt()}% of budget" else "Total spent",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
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
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.surfaceHigh),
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

            // Bottom clearance handled by Column padding (88dp)
            Spacer(Modifier.height(0.dp))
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

        if (snackbarHostState != null) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
            ) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    containerColor = colors.surfaceHigh,
                    contentColor = colors.textPrimary,
                    actionColor = colors.income,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        }
    }
}

/**
 * Builds category rim arc segments:
 * - Exactly at most 5 segments: Top 4 categories for top 4 spending (using the first 4 pastel colors)
 *   and 1 segment for the rest of the other categories (using the 5th palette color).
 */
internal fun buildCategoryRimSlices(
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

    // Top 4 categories with >= 3% share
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
        val remainderIds = remainder.map { it.first.categoryId }.toSet()
        val fifthColor = if (palette.size >= 5) palette[4] else otherColor
        result.add(
            RimSlice(
                categoryId = null,
                name = "Other",
                fraction = remainderFraction,
                color = fifthColor,
                otherCategoryIds = remainderIds,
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

    val mockTx = listOf(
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
    )

    return HomeUiState(
        loading = false,
        monthKey = "2026-11",
        monthTitle = "November 2026",
        homeCurrency = "INR",
        budgetMinor = budget,
        spentMinor = spent,
        everydaySpendMinor = spent,
        spentTodayMinor = 350_00L,
        balanceMinor = 3_507_00L,
        daysLeftInMonth = 19,
        recent = mockTx,
        monthTransactions = mockTx,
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
