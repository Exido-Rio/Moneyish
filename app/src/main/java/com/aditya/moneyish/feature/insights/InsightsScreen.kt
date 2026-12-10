package com.aditya.moneyish.feature.insights

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryTotal
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.control.CapDetailBottomSheet
import com.aditya.moneyish.feature.control.GoalDetailBottomSheet
import com.aditya.moneyish.feature.control.HabitDetailBottomSheet
import com.aditya.moneyish.feature.control.QuitDetailBottomSheet
import org.koin.androidx.compose.koinViewModel
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
private data class InsightsPalette(
    val isDark: Boolean,
    val isGlass: Boolean,
    val screenBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val pillBg: Color,
    val trackBg: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textTertiary: Color,
    val income: Color,
    val incomeSoftBg: Color,
    val spend: Color,
    val spendSoftBg: Color,
    val goalPurple: Color,
    val capAmber: Color,
    val capAmberSoftBg: Color,
    val quitEmerald: Color,
    val habitGold: Color,
    val switchThumbChecked: Color,
    val switchThumbUnchecked: Color,
    val switchTrackOff: Color,
)

@Composable
private fun rememberInsightsPalette(): InsightsPalette {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    return remember(colors, isDark, isGlass) {
        if (isDark) {
            InsightsPalette(
                isDark = true,
                isGlass = isGlass,
                screenBg = Color(0xFF0B0B0D),
                cardBg = Color(0xFF141418),
                cardBorder = Color(0xFF26262C),
                pillBg = if (isGlass) Color.White.copy(alpha = 0.16f) else Color(0xFF24242B),
                trackBg = if (isGlass) Color.White.copy(alpha = 0.12f) else Color(0xFF24242B),
                hairline = if (isGlass) Color.White.copy(alpha = 0.12f) else Color(0xFF222229),
                textPrimary = Color(0xFFF3F3F5),
                textMuted = Color(0xFF8E8E98),
                textTertiary = Color(0xFF60606A),
                income = Color(0xFF2ED8A3),
                incomeSoftBg = Color(0xFF2ED8A3).copy(alpha = 0.16f),
                spend = Color(0xFFF26E63),
                spendSoftBg = Color(0xFFF26E63).copy(alpha = 0.16f),
                goalPurple = Color(0xFFB79CFF),
                capAmber = Color(0xFFFBBF24),
                capAmberSoftBg = Color(0xFFFBBF24).copy(alpha = 0.16f),
                quitEmerald = Color(0xFF2ED8A3),
                habitGold = Color(0xFFE5B85C),
                switchThumbChecked = Color(0xFFFFFFFF),
                switchThumbUnchecked = Color(0xFFF3F3F5),
                switchTrackOff = if (isGlass) Color.White.copy(alpha = 0.14f) else Color(0xFF2B2B34),
            )
        } else {
            InsightsPalette(
                isDark = false,
                isGlass = isGlass,
                screenBg = colors.background,
                cardBg = colors.surface,
                cardBorder = Color(0xFFE5E5EC),
                pillBg = if (isGlass) Color.White.copy(alpha = 0.62f) else Color(0xFFEAEAF1),
                trackBg = if (isGlass) Color.Black.copy(alpha = 0.09f) else Color(0xFFE5E6EE),
                hairline = if (isGlass) Color.Black.copy(alpha = 0.08f) else Color(0xFFE8E8F0),
                textPrimary = colors.textPrimary,
                textMuted = colors.textSecondary,
                textTertiary = colors.textTertiary,
                income = Color(0xFF059669),
                incomeSoftBg = Color(0xFF059669).copy(alpha = 0.12f),
                spend = Color(0xFFDC2626),
                spendSoftBg = Color(0xFFDC2626).copy(alpha = 0.12f),
                goalPurple = Color(0xFF7C3AED),
                capAmber = Color(0xFFD97706),
                capAmberSoftBg = Color(0xFFD97706).copy(alpha = 0.12f),
                quitEmerald = Color(0xFF059669),
                habitGold = Color(0xFFB45309),
                switchThumbChecked = Color(0xFFFFFFFF),
                switchThumbUnchecked = Color(0xFFFFFFFF),
                switchTrackOff = if (isGlass) Color.Black.copy(alpha = 0.16f) else Color(0xFFD1D5DB),
            )
        }
    }
}

private fun insightsTabularStyle(
    size: TextUnit,
    weight: FontWeight = FontWeight.SemiBold,
    color: Color = Color.Unspecified,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontSize = size,
    fontWeight = weight,
    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    color = color,
    textAlign = align,
)

private sealed interface InsightsFocusRingItem {
    val stableKey: String
    val type: String
    val id: String
    val title: String
    val subtitle: String
    val centerLabel: String
    val progress: Float
    val ringColor: Color

    data class GoalItem(
        val goal: SavingsGoal,
        override val title: String,
        override val subtitle: String,
        override val centerLabel: String,
        override val progress: Float,
        override val ringColor: Color,
    ) : InsightsFocusRingItem {
        override val stableKey: String = "GOAL:${goal.id}"
        override val type: String = "GOAL"
        override val id: String = goal.id
    }

    data class CapItem(
        val cap: CategoryCap,
        override val title: String,
        override val subtitle: String,
        override val centerLabel: String,
        override val progress: Float,
        override val ringColor: Color,
    ) : InsightsFocusRingItem {
        override val stableKey: String = "CAP:${cap.id}"
        override val type: String = "CAP"
        override val id: String = cap.id
    }

    data class QuitItem(
        val tracker: QuitTracker,
        override val title: String,
        override val subtitle: String,
        override val centerLabel: String,
        override val progress: Float,
        override val ringColor: Color,
    ) : InsightsFocusRingItem {
        override val stableKey: String = "QUIT:${tracker.id}"
        override val type: String = "QUIT"
        override val id: String = tracker.id
    }

    data class HabitItem(
        val habit: FinancialHabit,
        override val title: String,
        override val subtitle: String,
        override val centerLabel: String,
        override val progress: Float,
        override val ringColor: Color,
    ) : InsightsFocusRingItem {
        override val stableKey: String = "HABIT:${habit.id}"
        override val type: String = "HABIT"
        override val id: String = habit.id
    }
}

private enum class SelectedFocusSheet { GOAL, CAP, QUIT, HABIT }

@Composable
fun InsightsScreen(
    modifier: Modifier = Modifier,
    onOpenMoneyFlow: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenCashFlow: () -> Unit = {},
    onOpenYourMoney: () -> Unit = {},
    viewModel: InsightsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = rememberInsightsPalette()

    var selectedFocusType by remember { mutableStateOf<SelectedFocusSheet?>(null) }
    var selectedFocusId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(palette.screenBg)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // 1. Title & Period Selector Row
            Text(
                text = "Insights",
                fontFamily = InterFontFamily,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = palette.textPrimary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PeriodStepperPill(
                        title = state.monthTitle,
                        canGoNext = state.canGoNext,
                        palette = palette,
                        onPrevious = viewModel::previousPeriod,
                        onNext = viewModel::nextPeriod,
                    )
                    PeriodSegmentedToggle(
                        selectedPeriod = state.period,
                        palette = palette,
                        onSelectPeriod = viewModel::selectPeriod,
                    )
                }

                Text(
                    text = state.dateRangeSubtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textMuted,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            // 2. CASH FLOW Card
            CashFlowCard(
                spentMinor = state.spentMinor,
                incomeMinor = state.incomeMinor,
                balanceMinor = state.balanceMinor,
                currency = state.currency,
                palette = palette,
                onClick = onOpenCashFlow,
            )

            // 3. FOCUS 3-Ring Summary Card
            FocusSummaryCard(
                state = state,
                palette = palette,
                onSeeAll = onOpenFocus,
                onSelectItem = { item ->
                    selectedFocusId = item.id
                    selectedFocusType = when (item) {
                        is InsightsFocusRingItem.GoalItem -> SelectedFocusSheet.GOAL
                        is InsightsFocusRingItem.CapItem -> SelectedFocusSheet.CAP
                        is InsightsFocusRingItem.QuitItem -> SelectedFocusSheet.QUIT
                        is InsightsFocusRingItem.HabitItem -> SelectedFocusSheet.HABIT
                    }
                },
            )

            // 4. WHERE IT WENT Card (with real isOneOff filtering via "Hide one-offs" switch)
            WhereItWentCard(
                spentMinor = state.spentMinor,
                regularSpentMinor = state.regularSpentMinor,
                oneOffSpentMinor = state.oneOffSpentMinor,
                currency = state.currency,
                categoryTotals = state.categoryTotals,
                regularCategoryTotals = state.regularCategoryTotals,
                availableCategories = state.availableCategories,
                period = state.period,
                palette = palette,
                onOpenMoneyFlow = onOpenMoneyFlow,
            )

            // 5. NET WORTH Card (merged Sparkline + Runway row)
            NetWorthCard(
                netWorthMinor = state.netWorthMinor,
                historyMinor = state.netWorthHistory,
                runwayMonths = state.runwayMonths,
                runwayStatus = state.runwayStatus,
                periodEndLabel = if (state.canGoNext) "Period end" else "Today",
                spentZero = state.spentMinor == 0L,
                currency = state.currency,
                palette = palette,
                onClick = onOpenYourMoney,
            )

            Spacer(Modifier.height(104.dp))
        }
    }

    // Live Detail Sheets when tapping any Focus ring inside the Insights Focus card
    val activeId = selectedFocusId
    when (selectedFocusType) {
        SelectedFocusSheet.GOAL -> state.goals.firstOrNull { it.id == activeId }?.let { goal ->
            GoalDetailBottomSheet(
                goal = goal,
                currency = state.currency,
                onDismiss = { selectedFocusType = null },
                onTogglePin = { viewModel.togglePinGoal(goal.id) },
                onAddMoney = { amount -> viewModel.addMoneyToGoal(goal.id, amount) },
                onDelete = {
                    viewModel.deleteGoal(goal.id)
                    selectedFocusType = null
                },
            )
        }
        SelectedFocusSheet.CAP -> state.caps.firstOrNull { it.id == activeId }?.let { cap ->
            CapDetailBottomSheet(
                cap = cap,
                currency = state.currency,
                onDismiss = { selectedFocusType = null },
                onTogglePin = { viewModel.togglePinCap(cap.id) },
                onDelete = {
                    viewModel.deleteCategoryCap(cap.id)
                    selectedFocusType = null
                },
            )
        }
        SelectedFocusSheet.QUIT -> state.quitTrackers.firstOrNull { it.id == activeId }?.let { tracker ->
            QuitDetailBottomSheet(
                tracker = tracker,
                currency = state.currency,
                onDismiss = { selectedFocusType = null },
                onTogglePin = { viewModel.togglePinQuit(tracker.id) },
                onResetStreak = { viewModel.resetQuitTracker(tracker.id) },
                onDelete = {
                    viewModel.deleteQuitTracker(tracker.id)
                    selectedFocusType = null
                },
            )
        }
        SelectedFocusSheet.HABIT -> state.habits.firstOrNull { it.id == activeId }?.let { habit ->
            HabitDetailBottomSheet(
                habit = habit,
                currency = state.currency,
                onDismiss = { selectedFocusType = null },
                onTogglePin = { viewModel.togglePinHabit(habit.id) },
                onToggleToday = { viewModel.toggleHabitToday(habit.id) },
                onDelete = {
                    viewModel.deleteHabit(habit.id)
                    selectedFocusType = null
                },
            )
        }
        null -> Unit
    }
}

@Composable
private fun InsightsCard(
    palette: InsightsPalette,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = glassSurfaceColor(palette.cardBg),
        border = if (palette.isGlass) null else BorderStroke(0.75.dp, palette.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(shape, borderWidth = 0.75.dp)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun InsightsSectionHeader(
    label: String,
    palette: InsightsPalette,
    actionText: String? = null,
    actionColor: Color = palette.textMuted,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.0.sp,
            color = palette.textMuted,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .then(if (onActionClick != null) Modifier.clickable(onClick = onActionClick) else Modifier)
                .padding(horizontal = 2.dp, vertical = 2.dp),
        ) {
            if (!actionText.isNullOrEmpty()) {
                Text(
                    text = actionText,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = actionColor,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = actionText ?: label,
                tint = actionColor,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun PeriodStepperPill(
    title: String,
    canGoNext: Boolean,
    palette: InsightsPalette,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = glassSurfaceColor(palette.cardBg),
        border = if (palette.isGlass) null else BorderStroke(0.75.dp, palette.cardBorder),
        modifier = Modifier
            .height(42.dp)
            .liquidGlass(shape, borderWidth = 0.75.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous period",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }

            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canGoNext, onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next period",
                    tint = palette.textPrimary.copy(alpha = if (canGoNext) 1f else 0.30f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun PeriodSegmentedToggle(
    selectedPeriod: InsightsPeriod,
    palette: InsightsPalette,
    onSelectPeriod: (InsightsPeriod) -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = glassSurfaceColor(palette.cardBg),
        border = if (palette.isGlass) null else BorderStroke(0.75.dp, palette.cardBorder),
        modifier = Modifier
            .height(42.dp)
            .liquidGlass(shape, borderWidth = 0.75.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            InsightsPeriod.entries.forEach { p ->
                val isSelected = p == selectedPeriod
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) palette.pillBg else Color.Transparent,
                    animationSpec = tween(180),
                    label = "periodPillBg",
                )
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { onSelectPeriod(p) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = p.label,
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) palette.textPrimary else palette.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CashFlowCard(
    spentMinor: Long,
    incomeMinor: Long,
    balanceMinor: Long,
    currency: String,
    palette: InsightsPalette,
    onClick: () -> Unit,
) {
    val isOver = spentMinor > incomeMinor
    val hasFlow = spentMinor > 0L || incomeMinor > 0L
    val heroAmountText = when {
        !hasFlow -> Money.formatMinorWhole(0L, currency)
        isOver -> Money.formatMinorWhole(abs(balanceMinor), currency)
        else -> Money.formatMinorWhole(balanceMinor, currency)
    }
    val heroColor = when {
        !hasFlow -> palette.textMuted
        isOver -> palette.spend
        else -> palette.income
    }
    val heroSuffix = when {
        !hasFlow -> "no activity yet"
        isOver -> "over income"
        else -> "saved"
    }

    val maxFlow = maxOf(incomeMinor, spentMinor, 1L)
    val inFraction = if (incomeMinor > 0L) (incomeMinor.toFloat() / maxFlow).coerceIn(0.03f, 1f) else 0f
    val outFraction = if (spentMinor > 0L) (spentMinor.toFloat() / maxFlow).coerceIn(0.03f, 1f) else 0f

    InsightsCard(palette = palette, onClick = onClick) {
        InsightsSectionHeader(
            label = "CASH FLOW",
            palette = palette,
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = heroAmountText,
                style = insightsTabularStyle(size = 32.sp, weight = FontWeight.Bold, color = heroColor),
            )
            Text(
                text = heroSuffix,
                fontFamily = InterFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textMuted,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowComparisonRow(
                label = "In",
                fraction = inFraction,
                barColor = palette.income,
                amountText = Money.formatMinorWhole(incomeMinor, currency),
                palette = palette,
            )
            FlowComparisonRow(
                label = "Out",
                fraction = outFraction,
                barColor = palette.spend,
                amountText = Money.formatMinorWhole(spentMinor, currency),
                palette = palette,
            )
        }
    }
}

@Composable
private fun FlowComparisonRow(
    label: String,
    fraction: Float,
    barColor: Color,
    amountText: String,
    palette: InsightsPalette,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "flowBar_$label",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textMuted,
            modifier = Modifier.width(32.dp),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.5.dp)
                .clip(CircleShape)
                .background(palette.trackBg),
        ) {
            if (animatedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }

        Text(
            text = amountText,
            style = insightsTabularStyle(
                size = 14.5.sp,
                weight = FontWeight.SemiBold,
                color = palette.textPrimary,
                align = TextAlign.End,
            ),
            modifier = Modifier.widthIn(min = 56.dp),
        )
    }
}

@Composable
private fun FocusSummaryCard(
    state: InsightsUiState,
    palette: InsightsPalette,
    onSeeAll: () -> Unit,
    onSelectItem: (InsightsFocusRingItem) -> Unit,
) {
    val displayItems = remember(
        state.goals,
        state.caps,
        state.quitTrackers,
        state.habits,
        state.boardOrder,
        state.currency,
        palette,
    ) {
        buildInsightsFocusItems(state, palette)
    }

    InsightsCard(palette = palette) {
        InsightsSectionHeader(
            label = "FOCUS",
            palette = palette,
            actionText = "See all",
            actionColor = palette.textMuted,
            onActionClick = onSeeAll,
        )

        if (displayItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Track savings goals, caps & streaks",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Open Focus to pin up to 3 targets here",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = palette.textMuted,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                displayItems.forEach { item ->
                    FocusRingColumn(
                        item = item,
                        palette = palette,
                        onClick = { onSelectItem(item) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun buildInsightsFocusItems(
    state: InsightsUiState,
    palette: InsightsPalette,
): List<InsightsFocusRingItem> {
    val all = buildList {
        state.goals.forEach { goal ->
            add(
                goal.isPinned to InsightsFocusRingItem.GoalItem(
                    goal = goal,
                    title = goal.name,
                    subtitle = "${Money.formatMinorWhole(goal.savedAmountMinor, state.currency)} saved",
                    centerLabel = "${goal.progressPercent}%",
                    progress = (goal.progressPercent / 100f).coerceIn(0f, 1f),
                    ringColor = palette.goalPurple,
                ),
            )
        }
        state.caps.forEach { cap ->
            val rawRatio = if (cap.limitMinor > 0L) {
                cap.spentMinor.toFloat() / cap.limitMinor.toFloat()
            } else 0f
            val pct = (rawRatio * 100f).roundToInt().coerceAtLeast(0)
            val isOver = cap.spentMinor > cap.limitMinor
            val subtitle = if (isOver) {
                "${Money.formatMinorWhole(cap.spentMinor - cap.limitMinor, state.currency)} over"
            } else {
                "${Money.formatMinorWhole((cap.limitMinor - cap.spentMinor).coerceAtLeast(0L), state.currency)} left"
            }
            add(
                cap.isPinned to InsightsFocusRingItem.CapItem(
                    cap = cap,
                    title = "${cap.categoryName} Cap",
                    subtitle = subtitle,
                    centerLabel = "$pct%",
                    progress = rawRatio.coerceIn(0f, 1f),
                    ringColor = if (isOver) palette.spend else palette.capAmber,
                ),
            )
        }
        state.quitTrackers.forEach { tracker ->
            val days = tracker.daysClean
            add(
                tracker.isPinned to InsightsFocusRingItem.QuitItem(
                    tracker = tracker,
                    title = tracker.title,
                    subtitle = if (days == 1) "day clean" else "days clean",
                    centerLabel = days.toString(),
                    progress = 1f,
                    ringColor = palette.quitEmerald,
                ),
            )
        }
        state.habits.forEach { habit ->
            add(
                habit.isPinned to InsightsFocusRingItem.HabitItem(
                    habit = habit,
                    title = habit.title,
                    subtitle = if (habit.streakDays == 1) "day streak" else "days streak",
                    centerLabel = habit.streakDays.toString(),
                    progress = (habit.streakDays / 30f).coerceIn(0.12f, 1f),
                    ringColor = palette.habitGold,
                ),
            )
        }
    }

    val orderIndex = state.boardOrder.withIndex().associate { (i, key) -> key to i }
    val pinned = all
        .filter { it.first }
        .map { it.second }
        .sortedBy { orderIndex[it.stableKey] ?: Int.MAX_VALUE }

    if (pinned.size >= 3) return pinned.take(3)
    val unpinned = all.filter { !it.first }.map { it.second }
    return (pinned + unpinned).take(3)
}

@Composable
private fun FocusRingColumn(
    item: InsightsFocusRingItem,
    palette: InsightsPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedSweep by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "focusRing_${item.stableKey}",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 6.5.dp.toPx()
                val ringColor = if (item is InsightsFocusRingItem.QuitItem) {
                    item.ringColor.copy(alpha = 0.78f)
                } else {
                    item.ringColor
                }
                drawArc(
                    color = palette.trackBg,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                if (animatedSweep > 0f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedSweep,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = item.centerLabel,
                style = insightsTabularStyle(
                    size = 15.5.sp,
                    weight = FontWeight.Bold,
                    color = palette.textPrimary,
                    align = TextAlign.Center,
                ),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = item.title,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = item.subtitle,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WhereItWentCard(
    spentMinor: Long,
    regularSpentMinor: Long,
    oneOffSpentMinor: Long,
    currency: String,
    categoryTotals: List<CategoryTotal>,
    regularCategoryTotals: List<CategoryTotal>,
    availableCategories: List<com.aditya.moneyish.core.database.CategoryEntity>,
    period: InsightsPeriod,
    palette: InsightsPalette,
    onOpenMoneyFlow: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var hideOneOffs by rememberSaveable { mutableStateOf(false) }
    var showAllCategories by rememberSaveable { mutableStateOf(false) }

    val activeSpentMinor = if (hideOneOffs) regularSpentMinor else spentMinor
    val activeCategories = if (hideOneOffs) regularCategoryTotals else categoryTotals

    // Assign distinct, vibrant non-colliding colors for each category in the active breakdown
    val categoryColorsById = remember(activeCategories, availableCategories) {
        val iconById = availableCategories.associate { it.id to it.icon }
        val used = mutableSetOf<Color>()
        val result = LinkedHashMap<Long, Color>(activeCategories.size)
        for (item in activeCategories) {
            val preferred = CategoryColors.tileColor(item.categoryId, iconById[item.categoryId], item.categoryName)
            val chosen = if (used.add(preferred)) {
                preferred
            } else {
                CategoryColors.Palette.firstOrNull { used.add(it) } ?: preferred
            }
            result[item.categoryId] = chosen
        }
        result
    }

    val periodSuffix = when (period) {
        InsightsPeriod.WEEK -> "this week"
        InsightsPeriod.MONTH -> "this month"
        InsightsPeriod.YEAR -> "this year"
    }

    InsightsCard(palette = palette) {
        InsightsSectionHeader(
            label = "WHERE IT WENT",
            palette = palette,
            actionText = "Money Flow",
            actionColor = palette.income,
            onActionClick = onOpenMoneyFlow,
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = Money.formatMinorWhole(activeSpentMinor, currency),
                    style = insightsTabularStyle(size = 32.sp, weight = FontWeight.Bold, color = palette.textPrimary),
                )
                Text(
                    text = "out $periodSuffix",
                    fontFamily = InterFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textMuted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            if (hideOneOffs) {
                val hint = if (oneOffSpentMinor > 0L) {
                    "Excluding ${Money.formatMinorWhole(oneOffSpentMinor, currency)} in one-off expenses"
                } else {
                    "No one-off expenses marked in this period"
                }
                Text(
                    text = hint,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = if (oneOffSpentMinor > 0L) palette.capAmber else palette.textMuted,
                )
            }
        }

        MultiColorCategoryBar(
            categoryTotals = activeCategories,
            categoryColors = categoryColorsById,
            totalMinor = activeSpentMinor,
            trackColor = palette.trackBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(11.dp),
        )

        // Category breakdown rows
        if (activeCategories.isEmpty()) {
            Text(
                text = if (hideOneOffs && oneOffSpentMinor > 0L) {
                    "All expenses this period are marked as one-offs"
                } else {
                    "No expenses recorded yet"
                },
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                color = palette.textMuted,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        } else {
            val safeTotal = activeSpentMinor.coerceAtLeast(1L).toFloat()
            val visibleCategories = if (showAllCategories) activeCategories else activeCategories.take(2)
            val remainingCategories = if (showAllCategories) emptyList() else activeCategories.drop(2)

            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                visibleCategories.forEach { item ->
                    val dotColor = categoryColorsById[item.categoryId]
                        ?: CategoryColors.tileColor(item.categoryId, null, item.categoryName)
                    val pct = ((item.totalMinor.toFloat() / safeTotal) * 100f).roundToInt().coerceIn(0, 100)
                    CategoryBreakdownRow(
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        },
                        title = item.categoryName,
                        titleColor = palette.textPrimary,
                        amountText = Money.formatMinorWhole(item.totalMinor, currency),
                        percentText = "$pct%",
                        palette = palette,
                    )
                }

                if (remainingCategories.isNotEmpty()) {
                    val otherMinor = remainingCategories.sumOf { it.totalMinor }
                    val otherPct = ((otherMinor.toFloat() / safeTotal) * 100f).roundToInt().coerceIn(0, 100)
                    val otherCount = remainingCategories.size
                    CategoryBreakdownRow(
                        leading = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((-2.5).dp),
                            ) {
                                remainingCategories.take(3).forEach { cat ->
                                    val c = categoryColorsById[cat.categoryId]
                                        ?: CategoryColors.tileColor(cat.categoryId, null, cat.categoryName)
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(1.dp, palette.cardBg, CircleShape),
                                    )
                                }
                            }
                        },
                        title = "$otherCount ${if (otherCount == 1) "other category" else "other categories"}",
                        titleColor = palette.textMuted,
                        amountText = Money.formatMinorWhole(otherMinor, currency),
                        percentText = "$otherPct%",
                        palette = palette,
                        onClick = { showAllCategories = true },
                    )
                } else if (showAllCategories && activeCategories.size > 2) {
                    Text(
                        text = "Show fewer categories",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.income,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showAllCategories = false }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    hideOneOffs = !hideOneOffs
                }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Hide one-offs",
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
            )

            CompactPillSwitch(
                checked = hideOneOffs,
                checkedTrackColor = palette.income,
                uncheckedTrackColor = palette.switchTrackOff,
                thumbColor = palette.switchThumbChecked,
                onCheckedChange = { checked ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    hideOneOffs = checked
                },
            )
        }
    }
}

@Composable
private fun CompactPillSwitch(
    checked: Boolean,
    checkedTrackColor: Color,
    uncheckedTrackColor: Color,
    thumbColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) checkedTrackColor else uncheckedTrackColor,
        animationSpec = tween(durationMillis = 200),
        label = "pillSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "pillSwitchThumb",
    )

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
private fun CategoryBreakdownRow(
    leading: @Composable () -> Unit,
    title: String,
    titleColor: Color,
    amountText: String,
    percentText: String,
    palette: InsightsPalette,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                } else Modifier,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading()
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = amountText,
            style = insightsTabularStyle(
                size = 15.sp,
                weight = FontWeight.SemiBold,
                color = palette.textPrimary,
                align = TextAlign.End,
            ),
        )
        Text(
            text = percentText,
            style = insightsTabularStyle(
                size = 14.sp,
                weight = FontWeight.Normal,
                color = palette.textMuted,
                align = TextAlign.End,
            ),
            modifier = Modifier.width(42.dp),
        )
    }
}

@Composable
private fun MultiColorCategoryBar(
    categoryTotals: List<CategoryTotal>,
    categoryColors: Map<Long, Color>,
    totalMinor: Long,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    if (categoryTotals.isEmpty() || totalMinor <= 0L) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(trackColor),
        )
        return
    }

    val topFour = categoryTotals.take(4)
    val tail = categoryTotals.drop(4)
    val segments = buildList {
        topFour.forEach { item ->
            val fraction = (item.totalMinor.toFloat() / totalMinor.toFloat()).coerceIn(0.05f, 1f)
            val color = categoryColors[item.categoryId]
                ?: CategoryColors.tileColor(item.categoryId, null, item.categoryName)
            add(fraction to color)
        }
        if (tail.isNotEmpty()) {
            val tailMinor = tail.sumOf { it.totalMinor }
            val tailFraction = (tailMinor.toFloat() / totalMinor.toFloat()).coerceIn(0.05f, 1f)
            val tailColor = if (tail.size == 1) {
                categoryColors[tail.first().categoryId]
                    ?: CategoryColors.tileColor(tail.first().categoryId, null, tail.first().categoryName)
            } else {
                val usedTop = topFour.mapNotNull { categoryColors[it.categoryId] }.toSet()
                CategoryColors.Palette.firstOrNull { it !in usedTop } ?: Color(0xFF3B82F6)
            }
            add(tailFraction to tailColor)
        }
    }

    Row(
        modifier = modifier.clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        segments.forEach { (weight, color) ->
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun NetWorthCard(
    netWorthMinor: Long,
    historyMinor: List<Long>,
    runwayMonths: Float,
    runwayStatus: String,
    periodEndLabel: String,
    spentZero: Boolean,
    currency: String,
    palette: InsightsPalette,
    onClick: () -> Unit,
) {
    val (wholePart, decimalPart) = remember(netWorthMinor, currency) {
        val full = Money.formatMinor(netWorthMinor, currency)
        val sep = DecimalFormatSymbols(Money.DISPLAY_LOCALE).decimalSeparator
        val cut = full.lastIndexOf(sep)
        if (cut >= 0) full.take(cut) to full.substring(cut) else full to ""
    }

    val runwayText = when {
        netWorthMinor <= 0L -> "0.0 months"
        spentZero || runwayMonths >= 99f -> "99+ months"
        runwayMonths >= 10f -> "${runwayMonths.toInt()} months"
        else -> "${String.format(Locale.ENGLISH, "%.1f", runwayMonths)} months"
    }

    val (badgeBg, badgeText) = when (runwayStatus) {
        "Healthy" -> palette.incomeSoftBg to palette.income
        "Moderate" -> palette.capAmberSoftBg to palette.capAmber
        "Tight", "Very tight", "Depleted" -> palette.spendSoftBg to palette.spend
        else -> palette.trackBg to palette.textMuted
    }

    InsightsCard(palette = palette, onClick = onClick) {
        InsightsSectionHeader(
            label = "NET WORTH",
            palette = palette,
            actionText = periodEndLabel,
            actionColor = palette.textMuted,
        )

        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = palette.textPrimary,
                        fontSize = 33.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                ) {
                    append(wholePart)
                }
                if (decimalPart.isNotEmpty()) {
                    withStyle(
                        SpanStyle(
                            color = palette.textMuted,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    ) {
                        append(decimalPart)
                    }
                }
            },
            style = insightsTabularStyle(size = 33.sp, weight = FontWeight.Bold, color = palette.textPrimary),
        )

        NetWorthSparkline(
            points = if (historyMinor.size >= 2) historyMinor else listOf(netWorthMinor, netWorthMinor),
            accentColor = if (netWorthMinor >= 0L) palette.income else palette.spend,
            isDark = palette.isDark,
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp),
        )

        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Runway",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = palette.textMuted,
                )
                Text(
                    text = runwayText,
                    style = insightsTabularStyle(
                        size = 15.sp,
                        weight = FontWeight.SemiBold,
                        color = if (runwayMonths < 1f && !spentZero) palette.spend else palette.textPrimary,
                    ),
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg,
            ) {
                Text(
                    text = runwayStatus,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeText,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun NetWorthSparkline(
    points: List<Long>,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val rightPad = 9.dp.toPx()
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val drawW = (w - rightPad).coerceAtLeast(1f)
        val drawH = (h - topPad - bottomPad).coerceAtLeast(1f)

        val minVal = points.minOrNull() ?: 0L
        val maxVal = points.maxOrNull() ?: 0L
        val span = (maxVal - minVal).toDouble()

        val offsets = points.mapIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1)) * drawW
            val normY = if (span <= 0.0) {
                0.5f
            } else {
                ((v - minVal).toDouble() / span).toFloat().coerceIn(0f, 1f)
            }
            val y = topPad + drawH * (1f - normY)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(offsets.first().x, offsets.first().y)
            for (i in 0 until offsets.lastIndex) {
                val p0 = offsets[i]
                val p1 = offsets[i + 1]
                val midX = (p0.x + p1.x) * 0.5f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(offsets.last().x, h)
            lineTo(offsets.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                    accentColor.copy(alpha = 0.02f),
                    Color.Transparent,
                ),
                startY = topPad,
                endY = h,
            ),
        )

        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(
                width = 2.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        val end = offsets.last()
        drawCircle(
            color = accentColor.copy(alpha = 0.26f),
            radius = 9.5.dp.toPx(),
            center = end,
        )
        drawCircle(
            color = accentColor,
            radius = 4.4.dp.toPx(),
            center = end,
        )
    }
}
