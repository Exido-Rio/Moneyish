package com.aditya.moneyish.feature.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.R
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.BrandMark
import com.aditya.moneyish.core.design.components.CategoryArcSlice
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.RadialFanGauge
import com.aditya.moneyish.core.design.components.RimSlice
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt

// Design Tokens
private val CardBorderWidth = 0.75.dp
private val MintAccent = Color(0xFF2ED8A3)
private val CoralAccent = Color(0xFFFF7A6B)
private val TealAccent = Color(0xFF2DD4BF)
private val AmberAccent = Color(0xFFF5A524)
private val VioletAccent = Color(0xFFB79CFF)
private val SkyAccent = Color(0xFF5AC8FA)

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

private fun currencySymbol(currencyCode: String): String =
    Money.currencySymbol(currencyCode)

/**
 * Category color resolution:
 * Miscellaneous #B79CFF, Bill #F5A524, Housing #2DD4BF, Food #5AC8FA
 */
private fun categoryChipColor(name: String, categoryId: Long): Color {
    val lower = name.lowercase(Locale.ROOT)
    return when {
        "misc" in lower -> VioletAccent
        "bill" in lower || "recharge" in lower || "util" in lower -> AmberAccent
        "hous" in lower || "rent" in lower -> TealAccent
        "food" in lower || "dine" in lower || "meal" in lower || "cafe" in lower -> SkyAccent
        else -> {
            val palette = listOf(VioletAccent, AmberAccent, TealAccent, SkyAccent)
            palette[(categoryId.hashCode().and(0x7fffffff)) % palette.size]
        }
    }
}

/**
 * HomeScreenV2:
 * 1. 180° radial fan of bars from left horizontal to right horizontal.
 * 2. Gauge center displays SPENT (₹7,338) with tabular figures.
 * 3. Left end: "98% spent", right end: "₹7,500 limit", center: "[dot] Over pace" pill.
 * 4. Merged Hero Card under category chips: "₹162 left until Nov 30", days left, per-day pace & today bar.
 * 5. Horizontally scrolling category chips row (32dp tall, 16dp radius).
 * 6. Top Spend and Next Bill compact cards side by side.
 * 7. Recent section with 40dp tiles (teal house for Rent, mint $ for Income).
 */
@Composable
fun HomeScreenV2(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onOpenReminders: () -> Unit = onOpenSettings,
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
    var showAddBillSheet by remember { mutableStateOf(false) }

    val handleOpenKeypad = onOpenKeypad ?: { showKeypad = true }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    HomeScreenV2Content(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenReminders = onOpenReminders,
        onOpenAddBill = { showAddBillSheet = true },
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
        onClearCaptureFlag = viewModel::clearCaptureFlag,
        onExcludeSelfTransfer = viewModel::excludeSelfTransfer,
        onDeleteTransaction = { id -> viewModel.deleteTransaction(id) },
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

    if (showAddBillSheet) {
        com.aditya.moneyish.feature.settings.AddRecurringBillSheet(
            currencyCode = state.homeCurrency,
            onDismiss = { showAddBillSheet = false },
            onSave = { title, amountMinor, dueDay, countForCurrentMonth ->
                viewModel.addRecurringBill(
                    title = title,
                    amountMinor = amountMinor,
                    dueDay = dueDay,
                    countForCurrentMonth = countForCurrentMonth,
                )
                showAddBillSheet = false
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
    onOpenReminders: () -> Unit = onOpenSettings,
    onOpenAddBill: () -> Unit = onOpenReminders,
    onOpenBreakdown: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onOpenBudgetDialog: () -> Unit = {},
    onOpenKeypad: () -> Unit = {},
    onMarkBillPaid: (RecurringBillEntity) -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    onClearCaptureFlag: (Long) -> Unit = {},
    onExcludeSelfTransfer: (Long) -> Unit = {},
    onDeleteTransaction: (Long) -> Unit = {},
    onEditTransaction: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    val isDark = colors.background.luminance() < 0.5f

    // Theme-adaptive surfaces & tokens:
    // In Dark: Card is #141418, border is #26262C, background is #0B0B0D
    // In Light: Card is #FFFFFF, border is #E5E5EA, background is #F2F2F7
    // In Liquid Glass: Cards use .liquidGlass() with transparent surface and specular border
    val screenBg = if (isGlass) Color.Transparent else if (isDark) Color(0xFF0B0B0D) else colors.background
    val cardBg = if (isGlass) Color.Transparent else if (isDark) Color(0xFF141418) else colors.surface
    val cardBorderColor = if (isDark) Color(0xFF26262C) else colors.surfaceHigh
    val cardBorder = if (isGlass) null else BorderStroke(CardBorderWidth, cardBorderColor)
    val hairlineColor = if (isDark) Color(0xFF23232A) else colors.surfaceHigh
    val textPrimary = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary
    val textMuted = if (isDark) Color(0xFF8A8A93) else colors.textSecondary
    val textSubtle = if (isDark) Color(0xFFB4B4BC) else colors.textTertiary

    val today = remember { LocalDate.now() }
    val daysInMonth = today.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth
    val daysLeft = (daysInMonth - dayOfMonth).coerceAtLeast(1)

    val monthShort = today.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    val lastDayStr = "$monthShort $daysInMonth"

    val budget = state.budgetMinor
    val spent = state.everydaySpendMinor
    val limitMinor = budget ?: 0L
    val currency = state.homeCurrency
    val currSym = currencySymbol(currency)

    // Gauge calculation
    val spentFraction = if (limitMinor > 0L) spent.toFloat() / limitMinor.toFloat() else 0f
    val elapsedFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.01f, 1f)
    val isOverBudget = limitMinor > 0L && spent > limitMinor
    val overAmount = if (isOverBudget) spent - limitMinor else 0L

    // Pace logic: spent/limit > dayOfMonth/daysInMonth
    val isOverPace = if (limitMinor > 0L) spentFraction > elapsedFraction else false

    // Hero card data: left = budget - spent. perDay = left / daysLeft
    val leftMinor = if (budget != null) (budget - spent).coerceAtLeast(0L) else 0L
    val perDayMinor = if (daysLeft > 0) leftMinor / daysLeft else leftMinor
    val calc = state.safeToSpendCalculation
    val todayUsedMinor = calc?.usedTodayMinor ?: 0L
    val todayBarFraction = if (perDayMinor > 0L) {
        (todayUsedMinor.toFloat() / perDayMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val leftStr = Money.formatMinorWhole(leftMinor, currency)
    val perDayStr = Money.formatMinorWhole(perDayMinor, currency)
    val todayUsedStr = Money.formatMinorWhole(todayUsedMinor, currency)

    // Category chips calculation (everyday expenses grouped by category)
    val everydayCategorySlices = remember(state.monthExpenses) {
        state.monthExpenses.filter { !it.transaction.isOneOff }
            .groupBy { it.category.id }
            .map { (_, items) ->
                val sum = items.sumOf { it.transaction.amountMinor }
                val cat = items.first().category
                val color = categoryChipColor(cat.name, cat.id)
                cat to Pair(sum, color)
            }
            .sortedByDescending { it.second.first }
    }

    val topCategoryPair = everydayCategorySlices.firstOrNull()

    // Date-grouped transactions
    val groupedRecent = remember(state.recent) {
        state.recent.take(8).groupBy { item ->
            val itemDate = Instant.ofEpochMilli(item.transaction.timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            when {
                itemDate == today -> "TODAY"
                itemDate == today.minusDays(1) -> "YESTERDAY"
                else -> itemDate.format(DateTimeFormatter.ofPattern("d MMM, EEE", Money.DISPLAY_LOCALE)).uppercase()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 10.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Header: BrandMark + "Moneyish · Month Year" + top-right Settings gear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrandMark(size = 24.dp)
                    Text(
                        text = "Moneyish",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        fontSize = 20.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = "·",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        color = textMuted,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = state.monthTitle.ifBlank { "November 2026" },
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        color = textMuted,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = cardBg,
                    border = cardBorder,
                    modifier = Modifier
                        .size(38.dp)
                        .then(if (isGlass) Modifier.liquidGlass(CircleShape, borderWidth = CardBorderWidth) else Modifier)
                        .semantics { contentDescription = "Settings" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_nav_settings_apple),
                            contentDescription = null,
                            tint = textMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // 2. New 180° Radial Fan Gauge (Outer radius 148dp, 34 bars, center shows SPENT)
            val spentNumberOnly = Money.formatMinorWhole(spent, currency).removePrefix(currSym).trim()
            RadialFanGauge(
                spentMinor = spent,
                limitMinor = limitMinor,
                currencySymbol = currSym,
                spentText = spentNumberOnly,
                limitText = Money.formatMinorWhole(limitMinor, currency),
                isOverPace = isOverPace,
                isOverBudget = isOverBudget,
                overAmountText = if (isOverBudget) "${Money.formatMinorWhole(overAmount, currency)} over limit" else "",
                onCenterClick = onOpenBudgetDialog,
                outerRadius = 148.dp,
            )

            // 3. Category Chips Row (y=294, height 32, 16dp radius, horizontal scrolling, 20dp start, 8dp gaps)
            val chipShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val displayChips = everydayCategorySlices.take(4)
                displayChips.forEach { (cat, info) ->
                    val (amountMinor, dotColor) = info
                    val chipModifier = Modifier
                        .height(32.dp)
                        .then(if (isGlass) Modifier.liquidGlass(chipShape, borderWidth = CardBorderWidth) else Modifier)

                    Surface(
                        shape = chipShape,
                        color = cardBg,
                        border = cardBorder,
                        modifier = chipModifier,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Text(
                                text = cat.name,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary,
                                fontSize = 12.5.sp,
                            )
                            Text(
                                text = Money.formatMinorWhole(amountMinor, currency),
                                style = tabularStyle(
                                    weight = FontWeight.Normal,
                                    size = 12.5.sp,
                                    color = textMuted,
                                ),
                            )
                        }
                    }
                }

                // Final "+N more" chip if more than 4 categories exist
                if (everydayCategorySlices.size > 4) {
                    val moreCount = everydayCategorySlices.size - 4
                    val moreModifier = Modifier
                        .height(32.dp)
                        .then(if (isGlass) Modifier.liquidGlass(chipShape, borderWidth = CardBorderWidth) else Modifier)
                        .clickable(onClick = onOpenBreakdown)

                    Surface(
                        shape = chipShape,
                        color = cardBg,
                        border = cardBorder,
                        modifier = moreModifier,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+$moreCount more",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }

            // 4. Hero Card (y=340, height ~136, radius 26, mint gradient overlay 13% -> 1.5%)
            val heroShape = RoundedCornerShape(26.dp)
            val heroModifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .then(if (isGlass) Modifier.liquidGlass(heroShape, borderWidth = CardBorderWidth) else Modifier)
                .clickable(onClick = onNavigateToActivity)

            Surface(
                shape = heroShape,
                color = cardBg,
                border = cardBorder,
                modifier = heroModifier,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MintAccent.copy(alpha = if (isDark) 0.13f else 0.08f),
                                    MintAccent.copy(alpha = 0.015f),
                                ),
                            ),
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Line 1: "₹162" 34sp SemiBold, then "left until Nov 30" 15sp Medium on same baseline
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = leftStr,
                                style = tabularStyle(
                                    weight = FontWeight.SemiBold,
                                    size = 34.sp,
                                    color = textPrimary,
                                ),
                            )
                            Text(
                                text = "left until $lastDayStr",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = textSubtle,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = hairlineColor)

                        // Row: "9 days left" 13sp Medium on left, "₹18 / day" 15sp SemiBold on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$daysLeft days left",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = textMuted,
                            )
                            Text(
                                text = "$perDayStr / day",
                                style = tabularStyle(
                                    weight = FontWeight.SemiBold,
                                    size = 15.sp,
                                    color = textPrimary,
                                ),
                            )
                        }

                        // Today bar: 6dp tall, track hairlineColor, mint fill = todayUsed / perDay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(hairlineColor),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = todayBarFraction.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(MintAccent),
                            )
                        }

                        // Caption under the bar: "₹0 of ₹18 used today" 12.5sp
                        Text(
                            text = "$todayUsedStr of $perDayStr used today",
                            style = tabularStyle(
                                weight = FontWeight.Normal,
                                size = 12.5.sp,
                                color = textMuted,
                            ),
                        )
                    }
                }
            }

            // 5. Top spend and Next bill cards (height 90dp, radius 22)
            val bentoShape = RoundedCornerShape(22.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Card 1: TOP SPEND
                val bentoModifier1 = Modifier
                    .weight(1f)
                    .height(94.dp)
                    .then(if (isGlass) Modifier.liquidGlass(bentoShape, borderWidth = CardBorderWidth) else Modifier)

                Surface(
                    shape = bentoShape,
                    color = cardBg,
                    border = cardBorder,
                    modifier = bentoModifier1,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.8.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent),
                            )
                            Text(
                                text = "TOP SPEND",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = AmberAccent,
                                letterSpacing = 0.8.sp,
                            )
                        }

                        val topSpentStr = topCategoryPair?.second?.first?.let { Money.formatMinorWhole(it, currency) }
                            ?: Money.formatMinorWhole(0L, currency)
                        Text(
                            text = topSpentStr,
                            style = tabularStyle(
                                weight = FontWeight.SemiBold,
                                size = 20.sp,
                                color = textPrimary,
                            ),
                            maxLines = 1,
                        )

                        val topSubtitle = topCategoryPair?.first?.name?.let { "$it · highest" } ?: "No spends yet"
                        Text(
                            text = topSubtitle,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            color = textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Card 2: NEXT BILL
                val hasBills = state.allBills.isNotEmpty()
                val bill = state.upcomingBill
                val daysLeftBill = state.upcomingBillDaysLeft
                val billStatusColor = if (bill != null && daysLeftBill < 0) CoralAccent else TealAccent
                val billTag = if (bill != null && daysLeftBill < 0) "OVERDUE" else "NEXT BILL"

                val bentoModifier2 = Modifier
                    .weight(1f)
                    .height(94.dp)
                    .then(if (isGlass) Modifier.liquidGlass(bentoShape, borderWidth = CardBorderWidth) else Modifier)
                    .clip(bentoShape)
                    .clickable(onClick = if (hasBills) onOpenReminders else onOpenAddBill)

                Surface(
                    shape = bentoShape,
                    color = cardBg,
                    border = cardBorder,
                    modifier = bentoModifier2,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.8.dp)
                                    .clip(CircleShape)
                                    .background(billStatusColor),
                            )
                            Text(
                                text = billTag,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = billStatusColor,
                                letterSpacing = 0.8.sp,
                            )
                        }

                        if (!hasBills) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "No bills yet",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "+ Tap to add",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = TealAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            val billAmountStr = if (bill != null) Money.formatMinorWhole(bill.amountMinor, currency) else "—"
                            Text(
                                text = billAmountStr,
                                style = tabularStyle(
                                    weight = FontWeight.SemiBold,
                                    size = 20.sp,
                                    color = textPrimary,
                                ),
                                maxLines = 1,
                            )

                            val billSubtitle = when {
                                bill == null -> "All clear"
                                daysLeftBill < 0 -> "${bill.title} · Overdue"
                                daysLeftBill == 0 -> "${bill.title} · Due today"
                                else -> "${bill.title} · Due in ${daysLeftBill}d"
                            }
                            Text(
                                text = billSubtitle,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                color = textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 6. Recent Section: Title at y=598, Card starts at y=610 and runs under nav
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary,
                    fontSize = 18.sp,
                )
                Text(
                    text = "See all ›",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    color = MintAccent,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onOpenBreakdown),
                )
            }

            // Recent Card (radius 22, runs under the nav)
            val recentShape = RoundedCornerShape(22.dp)
            val recentModifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .then(if (isGlass) Modifier.liquidGlass(recentShape, borderWidth = CardBorderWidth) else Modifier)

            Surface(
                shape = recentShape,
                color = cardBg,
                border = cardBorder,
                modifier = recentModifier,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.recent.isEmpty() && !state.loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No transactions yet — tap + to log one.",
                                fontFamily = InterFontFamily,
                                color = textMuted,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    groupedRecent.forEach { (dateLabel, txns) ->
                        // Date header (e.g. YESTERDAY, TODAY)
                        Text(
                            text = dateLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = textMuted,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                        )

                        txns.forEachIndexed { index, item ->
                            val isIncome = item.transaction.type == TransactionType.INCOME.name
                            val catName = item.category.name.lowercase(Locale.ROOT)
                            val isRent = "rent" in catName || "hous" in catName

                            val tileBg = when {
                                isIncome -> MintAccent.copy(alpha = if (isDark) 0.15f else 0.12f)
                                isRent -> TealAccent.copy(alpha = if (isDark) 0.15f else 0.12f)
                                else -> categoryChipColor(item.category.name, item.category.id).copy(alpha = if (isDark) 0.15f else 0.12f)
                            }
                            val tileIconTint = when {
                                isIncome -> MintAccent
                                isRent -> TealAccent
                                else -> categoryChipColor(item.category.name, item.category.id)
                            }

                            val timeStr = remember(item.transaction.timestamp) {
                                val dt = Instant.ofEpochMilli(item.transaction.timestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalTime()
                                dt.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)).lowercase()
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditTransaction(item.transaction.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                // 40dp tile with radius 12
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tileBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isRent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = null,
                                            tint = tileIconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else if (isIncome) {
                                        Icon(
                                            imageVector = Icons.Rounded.AttachMoney,
                                            contentDescription = null,
                                            tint = tileIconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        CategoryIcon(
                                            categoryId = item.category.id,
                                            iconKey = item.category.icon,
                                            tint = tileIconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                // Middle: Title (note or category) + Subtitle (category or note)
                                Column(modifier = Modifier.weight(1f)) {
                                    val title = item.transaction.note?.trim()?.ifBlank { null }
                                        ?: (if (isIncome) "Income" else item.category.name)
                                    Text(
                                        text = title,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp,
                                        color = textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (item.transaction.isOneOff) {
                                            "${item.category.name} · One-off"
                                        } else {
                                            item.category.name
                                        },
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        color = textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                // Right: Amount (16.5sp SemiBold, income mint with +, expense textPrimary with -) + Time
                                Column(horizontalAlignment = Alignment.End) {
                                    val prefix = if (isIncome) "+$currSym" else "-$currSym"
                                    val amountText = prefix + Money.formatMinorWhole(item.transaction.amountMinor, currency).removePrefix(currSym).trim()
                                    Text(
                                        text = amountText,
                                        style = tabularStyle(
                                            weight = FontWeight.SemiBold,
                                            size = 16.5.sp,
                                            color = if (isIncome) MintAccent else textPrimary,
                                            align = TextAlign.End,
                                        ),
                                    )
                                    Text(
                                        text = timeStr,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = textMuted,
                                    )
                                }
                            }

                            when (item.transaction.captureFlag) {
                                "DUPLICATE" -> {
                                    CaptureFlagReviewRow(
                                        label = "Possible duplicate",
                                        accentColor = AmberAccent,
                                        primaryActionLabel = "Keep both",
                                        onPrimaryAction = { onClearCaptureFlag(item.transaction.id) },
                                        secondaryActionLabel = "Remove",
                                        secondaryColor = colors.spend,
                                        onSecondaryAction = { onDeleteTransaction(item.transaction.id) },
                                        chipSurfaceColor = if (isDark) Color(0xFF1F1F26) else colors.surfaceHigh,
                                    )
                                }
                                "SELF_TRANSFER" -> {
                                    CaptureFlagReviewRow(
                                        label = "Self-transfer?",
                                        accentColor = VioletAccent,
                                        primaryActionLabel = "Exclude",
                                        onPrimaryAction = { onExcludeSelfTransfer(item.transaction.id) },
                                        secondaryActionLabel = "Keep",
                                        secondaryColor = textSubtle,
                                        onSecondaryAction = { onClearCaptureFlag(item.transaction.id) },
                                        chipSurfaceColor = if (isDark) Color(0xFF1F1F26) else colors.surfaceHigh,
                                    )
                                }
                                "NEEDS_CATEGORY" -> {
                                    CaptureFlagReviewRow(
                                        label = "Needs category",
                                        accentColor = SkyAccent,
                                        primaryActionLabel = "Review",
                                        onPrimaryAction = { onEditTransaction(item.transaction.id) },
                                        secondaryActionLabel = "Dismiss",
                                        secondaryColor = textMuted,
                                        onSecondaryAction = { onClearCaptureFlag(item.transaction.id) },
                                        chipSurfaceColor = if (isDark) Color(0xFF1F1F26) else colors.surfaceHigh,
                                    )
                                }
                            }

                            if (index < txns.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = hairlineColor)
                            }
                        }
                    }
                }
            }

            // Bottom clearance so Recent card runs under the nav bar and can be scrolled up
            Spacer(Modifier.height(110.dp))
        }

        // Soft gradient fade scrim behind floating dock (non-glass only so glass dock refracts live scroll content)
        if (!isGlass) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.30f to screenBg.copy(alpha = 0.35f),
                                0.60f to screenBg.copy(alpha = 0.80f),
                                0.85f to screenBg.copy(alpha = 0.96f),
                                1.0f to screenBg,
                            ),
                        ),
                    ),
            )
        }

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

@Composable
private fun CaptureFlagReviewRow(
    label: String,
    accentColor: Color,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String,
    secondaryColor: Color,
    onSecondaryAction: () -> Unit,
    chipSurfaceColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 54.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            color = accentColor,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.14f),
            modifier = Modifier.clickable(onClick = onPrimaryAction),
        ) {
            Text(
                text = primaryActionLabel,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = chipSurfaceColor,
            modifier = Modifier.clickable(onClick = onSecondaryAction),
        ) {
            Text(
                text = secondaryActionLabel,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = secondaryColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
