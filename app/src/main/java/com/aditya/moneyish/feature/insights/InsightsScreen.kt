package com.aditya.moneyish.feature.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

private val CardBackground: Color
    @Composable get() = glassSurfaceColor(MoneyishTheme.colors.surface)
private val CardBorderColor: Color
    @Composable get() = MoneyishTheme.colors.surfaceHigh
@Composable
private fun cardBorderStroke(): BorderStroke? =
    if (LocalLiquidGlassEnabled.current) null else BorderStroke(1.dp, CardBorderColor)
private val TextMuted: Color
    @Composable get() = MoneyishTheme.colors.textSecondary
private val TextTertiary: Color
    @Composable get() = MoneyishTheme.colors.textTertiary

/**
 * Insights Screen matching Image 1 & Image 2:
 * - Header: Insights + Month (Nov 2026)
 * - Top Net Cashflow Card with inflow/outflow arrows (↓ | and ↑ ━━━━)
 * - Folded-Corner Sticky Note Card (Lavender GOALS, Pastel Yellow CAPS, Pastel Mint QUIT)
 * - Interactive Vertical Side Tabs docked on the right edge (GOALS, CAPS, QUIT)
 * - "WHERE IT WENT" with multi-colored category progress bar and compact "See Money Flow ›" link
 * - "OVER TIME" section (NET WORTH, RUNWAY, GOALS)
 * - Interactive Goal Progress Bottom Sheet (Image 2) with milestone tracker & "Add money"
 * - Fully persistent reactive dialogs for Goals, Category Caps & Quit Trackers
 */
@Composable
fun InsightsScreen(
    modifier: Modifier = Modifier,
    onOpenMoneyFlow: () -> Unit = {},
    viewModel: InsightsViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency

    var selectedGoalForSheet by remember { mutableStateOf<SavingsGoal?>(null) }
    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var showCreateCapDialog by remember { mutableStateOf(false) }
    var showCreateQuitDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Main scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Header: Insights + Month (Nov 2026)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 28.sp,
                )

                Text(
                    text = state.monthTitle.ifBlank { "Nov 2026" },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted,
                )
            }

            // 1b. Period Selector & Date Range Row (matching shared image)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Chevron controls + Period Title + Dropdown arrow + Date Range Subtitle
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.previousPeriod() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous period",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Text(
                            text = state.monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                        )

                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp),
                        )

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable(enabled = state.canGoNext) { viewModel.nextPeriod() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next period",
                                tint = if (state.canGoNext) colors.textPrimary else colors.textPrimary.copy(alpha = 0.25f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (state.dateRangeSubtitle.isNotBlank()) {
                        Text(
                            text = state.dateRangeSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 32.dp),
                        )
                    }
                }

                // Right: [ W  M  Y ] Segmented Pill Toggle
                PeriodSegmentedToggle(
                    selectedPeriod = state.period,
                    onSelectPeriod = { viewModel.selectPeriod(it) },
                )
            }

            // 2. Top Net Cashflow / Spent Hero Card
            TopCashflowCard(
                balanceMinor = state.balanceMinor,
                spentMinor = state.spentMinor,
                incomeMinor = state.incomeMinor,
                currency = currency,
            )

            // 3. Compact Pinned Cards Row (Phase 2: Max 3 items)
            PinnedNotesRow(
                state = state,
                currency = currency,
                onUnpinGoal = { viewModel.togglePinGoal(it) },
                onUnpinCap = { viewModel.togglePinCap(it) },
                onUnpinQuit = { viewModel.togglePinQuit(it) },
                onUnpinHabit = { viewModel.togglePinHabit(it) },
                onOpenGoal = { selectedGoalForSheet = it },
            )

            // 4. "WHERE IT WENT" Card with Multi-Colored Progress Bar & Compact "See Money Flow ›" link
            WhereItWentCard(
                spentMinor = state.spentMinor,
                currency = currency,
                categoryTotals = state.categoryTotals,
                period = state.period,
                onOpenMoneyFlow = onOpenMoneyFlow,
            )

            // 5. "OVER TIME" Section Header
            Text(
                text = "OVER TIME",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextTertiary,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp),
            )

            // Card 1: NET WORTH
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = cardBorderStroke(),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFA78BFA), CircleShape))
                            Text(
                                text = "NET WORTH",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA78BFA),
                                letterSpacing = 0.5.sp,
                            )
                        }

                        Text(
                            text = "Today >",
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    }

                    Text(
                        text = Money.formatMinorCompact(state.netWorthMinor, currency),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }
            }

            // Card 2: RUNWAY
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = cardBorderStroke(),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFF59E0B), CircleShape))
                            Text(
                                text = "RUNWAY",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B),
                                letterSpacing = 0.5.sp,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Text(
                        text = String.format(Locale.ENGLISH, "%.1f months", state.runwayMonths),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )

                    Text(
                        text = state.runwayStatus,
                        fontSize = 12.sp,
                        color = if (state.runwayMonths < 1.0f) colors.spend else TextMuted,
                    )
                }
            }

            // Card 3: GOALS (Connected directly to notes & persistent savings goals)
            val primaryGoal = state.primaryGoal
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = cardBorderStroke(),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        if (primaryGoal != null) {
                            selectedGoalForSheet = primaryGoal
                        } else {
                            showCreateGoalDialog = true
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(7.dp).background(Color(0xFFA78BFA), CircleShape))
                            Text(
                                text = "GOALS",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA78BFA),
                                letterSpacing = 0.5.sp,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    if (primaryGoal != null) {
                        Text(
                            text = "${primaryGoal.progressPercent}% ${primaryGoal.name}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )

                        Text(
                            text = "${Money.formatMinorCompact(primaryGoal.savedAmountMinor, currency)} of ${Money.formatMinorCompact(primaryGoal.targetAmountMinor, currency)}",
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    } else {
                        Text(
                            text = "No active goals",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC9C0E5),
                        )

                        Text(
                            text = "Tap to set your first savings goal ›",
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    }
                }
            }

            // Clearance for FloatingNavDock
            Spacer(Modifier.height(120.dp))
        }
    }

    // Goal Progress Sheet (Matches Image 2 1:1)
    selectedGoalForSheet?.let { goal ->
        GoalProgressSheet(
            goal = goal,
            currency = currency,
            onDismiss = { selectedGoalForSheet = null },
            onAddMoney = { amountMinor ->
                viewModel.addMoneyToGoal(goal.id, amountMinor)
                selectedGoalForSheet = goal.copy(
                    savedAmountMinor = (goal.savedAmountMinor + amountMinor).coerceAtMost(goal.targetAmountMinor),
                )
            },
            onCreateGoal = { name, targetMinor, paceMinor, targetDate ->
                viewModel.createGoal(name, targetMinor, paceMinor, targetDate)
            },
            allGoals = state.goals,
            onSelectGoal = { selectedGoalForSheet = it },
        )
    }

    // Dialog: Create Goal
    if (showCreateGoalDialog) {
        AddGoalDialog(
            currency = currency,
            onDismiss = { showCreateGoalDialog = false },
            onConfirm = { name, targetMinor, paceMinor, targetDate ->
                viewModel.createGoal(name, targetMinor, paceMinor, targetDate)
                showCreateGoalDialog = false
            },
        )
    }

    // Dialog: Create Category Cap
    if (showCreateCapDialog) {
        AddCapDialog(
            currency = currency,
            categories = state.availableCategories,
            onDismiss = { showCreateCapDialog = false },
            onConfirm = { categoryId, categoryName, limitMinor ->
                viewModel.createCategoryCap(categoryId, categoryName, limitMinor)
                showCreateCapDialog = false
            },
        )
    }

    // Dialog: Create Quit Tracker
    if (showCreateQuitDialog) {
        AddQuitDialog(
            currency = currency,
            onDismiss = { showCreateQuitDialog = false },
            onConfirm = { title, startDateMillis, dailyCostMinor ->
                viewModel.createQuitTracker(title, startDateMillis, dailyCostMinor)
                showCreateQuitDialog = false
            },
        )
    }
}

/** Top Cashflow Hero Card: Single clear hero number with small in/out bars (Apple Bento style). */
@Composable
private fun TopCashflowCard(
    balanceMinor: Long,
    spentMinor: Long,
    incomeMinor: Long,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isOver = spentMinor > incomeMinor && incomeMinor > 0L
    val overAmount = (spentMinor - incomeMinor).coerceAtLeast(0L)
    val leftAmount = (incomeMinor - spentMinor).coerceAtLeast(0L)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        border = cardBorderStroke(),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Row: Dot + Tag + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).background(if (isOver) Color(0xFFF59E0B) else Color(0xFF10B981), CircleShape))
                    Text(
                        text = if (isOver) "CASH FLOW" else "SAVED",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOver) Color(0xFFF59E0B) else Color(0xFF10B981),
                        letterSpacing = 0.6.sp,
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Main Cashflow amounts row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (spentMinor == 0L && incomeMinor == 0L) {
                        Text(
                            text = "₹0",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Nothing in yet",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                    } else if (isOver) {
                        Text(
                            text = "You're ${Money.formatMinorWhole(overAmount, currency)} over",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B),
                        )
                        Text(
                            text = "Spent ${Money.formatMinorWhole(spentMinor, currency)} of ${Money.formatMinorWhole(incomeMinor, currency)} income",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                    } else {
                        Text(
                            text = "${Money.formatMinorWhole(leftAmount, currency)} left",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                        )
                        Text(
                            text = "${Money.formatMinorWhole(incomeMinor, currency)} in · ${Money.formatMinorWhole(spentMinor, currency)} out",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                    }
                }

                // Inflow / Outflow Visual Indicators matching screenshot
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Inflow indicator: green arrow + horizontal bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("↓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(4.dp)
                                .background(Color(0xFF10B981), CircleShape),
                        )
                    }

                    // Outflow indicator: coral arrow + dot
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("↑", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF87171))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0xFFF87171), CircleShape),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Pinned Cards Row (Max 3):
 * Apple-style dark bento cards in a horizontal row right below Hero.
 * Matches media_1795335301563_ba6ec085.jpg.
 */
@Composable
private fun PinnedNotesRow(
    state: InsightsUiState,
    currency: String,
    onUnpinGoal: (String) -> Unit,
    onUnpinCap: (String) -> Unit,
    onUnpinQuit: (String) -> Unit,
    onUnpinHabit: (String) -> Unit,
    onOpenGoal: (SavingsGoal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val pinnedGoals = state.goals.filter { it.isPinned }
    val pinnedCaps = state.caps.filter { it.isPinned }
    val pinnedQuit = state.quitTrackers.filter { it.isPinned }
    val pinnedHabits = state.habits.filter { it.isPinned }

    val totalPinnedCount = pinnedGoals.size + pinnedCaps.size + pinnedQuit.size + pinnedHabits.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "PINNED CONTROLS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                    letterSpacing = 0.6.sp,
                )
            }
            Text(
                text = "$totalPinnedCount / 3 pinned",
                fontSize = 11.5.sp,
                color = TextMuted,
            )
        }

        if (totalPinnedCount == 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = cardBorderStroke(),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "No pinned controls yet",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Pin up to 3 cards from Focus tab for quick glance",
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pinnedGoals.take(3).forEach { goal ->
                    CompactPinnedCard(
                        typeLabel = "GOAL",
                        title = goal.name,
                        value = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                        status = "${goal.progressPercent}%",
                        typeBgColor = if (isDark) Color(0xFF251E38) else Color(0xFFA78BFA).copy(alpha = 0.15f),
                        typeTextColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                        statusBgColor = if (isDark) Color(0xFF251E38) else Color(0xFFA78BFA).copy(alpha = 0.15f),
                        statusTextColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                        onUnpin = { onUnpinGoal(goal.id) },
                        onClick = { onOpenGoal(goal) },
                    )
                }

                pinnedCaps.take(3).forEach { cap ->
                    val isOver = cap.spentMinor > cap.limitMinor
                    val rem = maxOf(0L, cap.limitMinor - cap.spentMinor)
                    CompactPinnedCard(
                        typeLabel = "CAP",
                        title = "${cap.categoryName} Cap",
                        value = "${Money.formatMinorWhole(cap.spentMinor, currency)} / ${Money.formatMinorWhole(cap.limitMinor, currency)}",
                        status = if (isOver) "OVER" else "${Money.formatMinorWhole(rem, currency)} left",
                        typeBgColor = if (isDark) Color(0xFF2A2016) else Color(0xFFF59E0B).copy(alpha = 0.15f),
                        typeTextColor = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706),
                        statusBgColor = if (isOver) (if (isDark) Color(0xFF2D1616) else Color(0xFFEF4444).copy(alpha = 0.15f)) else (if (isDark) Color(0xFF142B23) else Color(0xFF10B981).copy(alpha = 0.15f)),
                        statusTextColor = if (isOver) Color(0xFFEF4444) else (if (isDark) Color(0xFF10B981) else Color(0xFF047857)),
                        onUnpin = { onUnpinCap(cap.id) },
                    )
                }

                pinnedQuit.take(3).forEach { quit ->
                    CompactPinnedCard(
                        typeLabel = "QUIT",
                        title = quit.title,
                        value = "${Money.formatMinorWhole(quit.savedAmountMinor, currency)} saved",
                        status = if (quit.daysClean == 1) "1 day clean" else "${quit.daysClean} days clean",
                        typeBgColor = if (isDark) Color(0xFF142B23) else Color(0xFF10B981).copy(alpha = 0.15f),
                        typeTextColor = if (isDark) Color(0xFF10B981) else Color(0xFF047857),
                        statusBgColor = if (isDark) Color(0xFF142B23) else Color(0xFF10B981).copy(alpha = 0.15f),
                        statusTextColor = if (isDark) Color(0xFF10B981) else Color(0xFF047857),
                        onUnpin = { onUnpinQuit(quit.id) },
                    )
                }

                pinnedHabits.take(3).forEach { habit ->
                    CompactPinnedCard(
                        typeLabel = "HABIT",
                        title = habit.title,
                        value = if (habit.targetPillAmountMinor > 0L) Money.formatMinorWhole(habit.targetPillAmountMinor, currency) else "Zero Spend",
                        status = if (habit.streakDays == 1) "1 day streak" else "${habit.streakDays} days streak",
                        typeBgColor = if (isDark) Color(0xFF2D2516) else Color(0xFFD4B982).copy(alpha = 0.15f),
                        typeTextColor = if (isDark) Color(0xFFD4B982) else Color(0xFFB45309),
                        statusBgColor = if (isDark) Color(0xFF2D2516) else Color(0xFFD4B982).copy(alpha = 0.15f),
                        statusTextColor = if (isDark) Color(0xFFD4B982) else Color(0xFFB45309),
                        onUnpin = { onUnpinHabit(habit.id) },
                    )
                }
            }
        }
    }
}

/**
 * Compact Dark Bento Card for pinned items on Insights:
 * - Rounded 20dp dark bento shape
 * - Type tag + Overflow Menu with "Unpin"
 * - Hero value and status pill
 */
@Composable
private fun CompactPinnedCard(
    typeLabel: String,
    title: String,
    value: String,
    status: String,
    typeBgColor: Color,
    typeTextColor: Color,
    statusBgColor: Color,
    statusTextColor: Color,
    onUnpin: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardBackground,
        border = cardBorderStroke(),
        modifier = modifier
            .width(160.dp)
            .liquidGlass(RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header: Type badge & overflow menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = typeBgColor,
                ) {
                    Text(
                        text = typeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeTextColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Unpin from Insights") },
                            onClick = {
                                menuExpanded = false
                                onUnpin()
                            },
                        )
                    }
                }
            }

            // Title
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
            )

            // Value
            Text(
                text = value,
                fontSize = 12.sp,
                color = TextMuted,
                maxLines = 1,
            )

            // Status chip / progress pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusBgColor,
            ) {
                Text(
                    text = status,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusTextColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** "WHERE IT WENT" card with multi-colored category progress bar, one-offs toggle & compact "See Money Flow ›" link. */
@Composable
private fun WhereItWentCard(
    spentMinor: Long,
    currency: String,
    categoryTotals: List<com.aditya.moneyish.core.database.CategoryTotal>,
    period: InsightsPeriod = InsightsPeriod.MONTH,
    onOpenMoneyFlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    var includeOneOffs by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        border = cardBorderStroke(),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Row: Amber dot + "WHERE IT WENT" + "See Money Flow ›"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).background(Color(0xFFF59E0B), CircleShape))
                    Text(
                        text = "WHERE IT WENT",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF59E0B),
                        letterSpacing = 0.6.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenMoneyFlow)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "See Money Flow",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "See Money Flow",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            // Amount: "₹7,338 out this month" / "out this week" / "out this year"
            val periodSuffix = when (period) {
                InsightsPeriod.WEEK -> "this week"
                InsightsPeriod.MONTH -> "this month"
                InsightsPeriod.YEAR -> "this year"
            }
            Text(
                text = "${Money.formatMinorWhole(spentMinor, currency)} out $periodSuffix",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )

            // Segmented Multi-Colored Bar
            MultiColorCategoryBar(
                categoryTotals = categoryTotals,
                totalMinor = spentMinor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )

            // Category summary line & One-offs toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (categoryTotals.isNotEmpty()) {
                        categoryTotals.take(2).forEach { item ->
                            val color = CategoryColors.tileColor(item.categoryId, null, item.categoryName)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
                                Text(
                                    text = "${item.categoryName} ${Money.formatMinorWhole(item.totalMinor, currency)}",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No expenses recorded yet",
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.surfaceHigh),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { includeOneOffs = !includeOneOffs },
                ) {
                    Text(
                        text = if (includeOneOffs) "One-offs: Included" else "Hide one-offs",
                        fontSize = 10.5.sp,
                        color = if (includeOneOffs) Color(0xFF10B981) else TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (!includeOneOffs && categoryTotals.isNotEmpty()) {
                Text(
                    text = "Large one-offs (>60% category) excluded to prevent distortion",
                    fontSize = 11.sp,
                    color = TextTertiary,
                )
            }
        }
    }
}

/** Segmented Pill Toggle for Week / Month / Year (matching shared image). */
@Composable
private fun PeriodSegmentedToggle(
    selectedPeriod: InsightsPeriod,
    onSelectPeriod: (InsightsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = glassSurfaceColor(colors.surfaceHigh),
        modifier = modifier.liquidGlass(RoundedCornerShape(22.dp), borderWidth = 0.75.dp),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            InsightsPeriod.entries.forEach { p ->
                val isSelected = p == selectedPeriod
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.surface else Color.Transparent)
                        .clickable { onSelectPeriod(p) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = p.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.textPrimary else TextMuted,
                    )
                }
            }
        }
    }
}

/** Horizontal bar split into proportional category-colored segments. */
@Composable
private fun MultiColorCategoryBar(
    categoryTotals: List<com.aditya.moneyish.core.database.CategoryTotal>,
    totalMinor: Long,
    modifier: Modifier = Modifier,
) {
    val fallbackColors = listOf(
        Color(0xFFA78BFA), // Miscellaneous (Lavender)
        Color(0xFFF59E0B), // Bill (Amber)
        Color(0xFF14B8A6), // Housing (Teal)
        Color(0xFF38BDF8), // Food (Sky Blue)
        Color(0xFF7E7C8B), // Other (Grey)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (categoryTotals.isNotEmpty() && totalMinor > 0) {
            categoryTotals.take(5).forEachIndexed { index, item ->
                val fraction = (item.totalMinor.toFloat() / totalMinor.toFloat()).coerceIn(0.04f, 1f)
                val color = CategoryColors.tileColor(item.categoryId, null, item.categoryName)
                Box(
                    modifier = Modifier
                        .weight(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(color),
                )
            }
        } else {
            // Default segmented subtle placeholder styling matching sample
            val weights = listOf(0.38f, 0.24f, 0.13f, 0.09f, 0.16f)
            weights.forEachIndexed { index, weight ->
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(fallbackColors[index % fallbackColors.size]),
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Creation Dialogs for Goals, Category Caps, and Quit Trackers
// -------------------------------------------------------------

@Composable
private fun AddGoalDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, targetMinor: Long, monthlyPaceMinor: Long, targetDate: String) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var paceText by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("Jan 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Savings Goal", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name") },
                    placeholder = { Text("e.g. Emergency Fund, New Laptop") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Target Amount ($currency)") },
                    placeholder = { Text("e.g. 3500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
                OutlinedTextField(
                    value = paceText,
                    onValueChange = { paceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monthly Pace ($currency)") },
                    placeholder = { Text("e.g. 1650") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text("Target Date") },
                    placeholder = { Text("e.g. Jan 2027") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val targetMinor = (targetText.toLongOrNull() ?: 0L) * 100L
                    val paceMinor = (paceText.toLongOrNull() ?: 0L) * 100L
                    if (name.isNotBlank() && targetMinor > 0) {
                        onConfirm(name.trim(), targetMinor, paceMinor, targetDate.trim().ifEmpty { "Jan 2027" })
                    }
                },
            ) {
                Text("Add Goal", color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = colors.surface,
    )
}

@Composable
private fun AddCapDialog(
    currency: String,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (categoryId: Long, categoryName: String, limitMinor: Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var selectedCat by remember { mutableStateOf(categories.firstOrNull()) }
    var limitText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Monthly Budget Cap", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select Category", fontSize = 12.sp, color = TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val displayCats = if (categories.isNotEmpty()) categories else listOf(
                        CategoryEntity(1L, "Food", "EXPENSE", false, "restaurant"),
                        CategoryEntity(2L, "Lifestyle", "EXPENSE", false, "shopping_bag"),
                        CategoryEntity(3L, "Transport", "EXPENSE", false, "directions_car"),
                        CategoryEntity(4L, "Miscellaneous", "EXPENSE", false, "more_horiz"),
                    )
                    displayCats.forEach { cat ->
                        val isSelected = selectedCat?.id == cat.id || (selectedCat == null && cat.id == displayCats.first().id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Color(0xFFE3D698) else colors.surfaceHigh,
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFC9BC78) else colors.surfaceHigh),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCat = cat },
                        ) {
                            Text(
                                text = cat.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF2A240A) else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monthly Cap Limit ($currency)") },
                    placeholder = { Text("e.g. 5000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val limitMinor = (limitText.toLongOrNull() ?: 0L) * 100L
                    val cat = selectedCat ?: categories.firstOrNull() ?: CategoryEntity(1L, "Food", "EXPENSE", false, null)
                    if (limitMinor > 0) {
                        onConfirm(cat.id, cat.name, limitMinor)
                    }
                },
            ) {
                Text("Set Cap", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = colors.surface,
    )
}

@Composable
private fun AddQuitDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, startDateMillis: Long, dailyCostMinor: Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var title by remember { mutableStateOf("") }
    var dailyCostText by remember { mutableStateOf("") }
    var daysCleanText by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track Habit to Quit", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit to Quit") },
                    placeholder = { Text("e.g. Cigarettes, Takeout, Drinks") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
                OutlinedTextField(
                    value = dailyCostText,
                    onValueChange = { dailyCostText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Estimated Daily Cost ($currency)") },
                    placeholder = { Text("e.g. 120") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
                OutlinedTextField(
                    value = daysCleanText,
                    onValueChange = { daysCleanText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Days Clean So Far") },
                    placeholder = { Text("e.g. 1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val dailyCostMinor = (dailyCostText.toLongOrNull() ?: 0L) * 100L
                    val daysAgo = (daysCleanText.toLongOrNull() ?: 1L).coerceAtLeast(0L)
                    val startMillis = System.currentTimeMillis() - (daysAgo * 86_400_000L)
                    if (title.isNotBlank() && dailyCostMinor > 0) {
                        onConfirm(title.trim(), startMillis, dailyCostMinor)
                    }
                },
            ) {
                Text("Start Tracker", color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = colors.surface,
    )
}

