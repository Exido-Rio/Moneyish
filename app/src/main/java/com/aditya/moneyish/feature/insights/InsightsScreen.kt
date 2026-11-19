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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

private val CardBackground = Color(0xFF131318)
private val CardBorderColor = Color(0xFF22212E)
private val TextMuted = Color(0xFF9E9EA8)
private val TextTertiary = Color(0xFF6B6B76)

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
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Main scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 44.dp) // Leave room on the right for the side tabs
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
                    color = Color.White,
                    fontSize = 28.sp,
                )

                Text(
                    text = state.monthTitle.ifBlank { "Nov 2026" },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMuted,
                )
            }

            // 2. Top Net Cashflow / Spent Hero Card
            TopCashflowCard(
                balanceMinor = state.balanceMinor,
                spentMinor = state.spentMinor,
                incomeMinor = state.incomeMinor,
                currency = currency,
            )

            // 3. Pinned Sticky Note Card (Folded Corner Post-It)
            if (state.isNotePinned) {
                when (state.pinnedTab) {
                    InsightsTabType.GOALS -> {
                        val goalsList = state.goals
                        PinnedNoteCard(
                            backgroundColor = colors.tabGoals,
                            title = "GOALS · PINNED",
                            onUnpin = { viewModel.toggleNotePinned() },
                            content = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (goalsList.isEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "No savings goals created yet",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E2640),
                                            )
                                            Text(
                                                text = "Track your savings progress with visual milestones",
                                                fontSize = 12.sp,
                                                color = Color(0xFF4C4263),
                                            )
                                        }
                                    } else {
                                        goalsList.forEach { goal ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { selectedGoalForSheet = goal }
                                                    .padding(vertical = 3.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("=", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2640))
                                                    Text(
                                                        text = goal.name,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF2E2640),
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${Money.formatMinorCompact(goal.savedAmountMinor, currency)} of ${Money.formatMinorCompact(goal.targetAmountMinor, currency)}",
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF2E2640),
                                                    )
                                                    IconButton(
                                                        onClick = { viewModel.deleteGoal(goal.id) },
                                                        modifier = Modifier.size(20.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Delete",
                                                            tint = Color(0xFF4C4263),
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showCreateGoalDialog = true }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("+ Add goal", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2640))
                                    }
                                }
                            },
                        )
                    }

                    InsightsTabType.CAPS -> {
                        val capsList = state.caps
                        PinnedNoteCard(
                            backgroundColor = colors.tabCaps,
                            title = "CAPS · PINNED",
                            onUnpin = { viewModel.toggleNotePinned() },
                            content = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (capsList.isEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "No category caps set yet",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E2405),
                                            )
                                            Text(
                                                text = "Set monthly spending limits for any category",
                                                fontSize = 12.sp,
                                                color = Color(0xFF524419),
                                            )
                                        }
                                    } else {
                                        capsList.forEach { cap ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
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
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text("=", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2405))
                                                        Text(
                                                            text = cap.categoryName,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF2E2405),
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = "${Money.formatMinorCompact(cap.spentMinor, currency)} of ${Money.formatMinorCompact(cap.limitMinor, currency)}",
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (cap.spentMinor > cap.limitMinor) Color(0xFFB91C1C) else Color(0xFF2E2405),
                                                        )
                                                        IconButton(
                                                            onClick = { viewModel.deleteCategoryCap(cap.id) },
                                                            modifier = Modifier.size(20.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = "Delete",
                                                                tint = Color(0xFF63521D),
                                                                modifier = Modifier.size(14.dp),
                                                            )
                                                        }
                                                    }
                                                }

                                                // Mini Progress Bar
                                                val progress = if (cap.limitMinor > 0) {
                                                    (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f)
                                                } else 0f
                                                LinearProgressIndicator(
                                                    progress = { progress },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(CircleShape),
                                                    color = if (cap.spentMinor > cap.limitMinor) Color(0xFFDC2626) else Color(0xFF786111),
                                                    trackColor = Color(0xFF2E2405).copy(alpha = 0.15f),
                                                    strokeCap = StrokeCap.Round,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showCreateCapDialog = true }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("+ Add budget cap", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2405))
                                    }
                                }
                            },
                        )
                    }

                    InsightsTabType.QUIT -> {
                        val quitList = state.quitTrackers
                        PinnedNoteCard(
                            backgroundColor = colors.tabQuit,
                            title = "QUIT · PINNED",
                            onUnpin = { viewModel.toggleNotePinned() },
                            content = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (quitList.isEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "No habit trackers active yet",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F2618),
                                            )
                                            Text(
                                                text = "Watch your savings grow every smoke-free or takeout-free day",
                                                fontSize = 12.sp,
                                                color = Color(0xFF224E33),
                                            )
                                        }
                                    } else {
                                        quitList.forEach { quit ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("=", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2618))
                                                    Column {
                                                        Text(
                                                            text = quit.title,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF0F2618),
                                                        )
                                                        Text(
                                                            text = "${Money.formatMinorCompact(quit.dailyCostMinor, currency)}/day",
                                                            fontSize = 11.5.sp,
                                                            color = Color(0xFF1D4A2F),
                                                        )
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${quit.daysClean}d clean · ${Money.formatMinorCompact(quit.savedAmountMinor, currency)}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F2618),
                                                    )
                                                    IconButton(
                                                        onClick = { viewModel.deleteQuitTracker(quit.id) },
                                                        modifier = Modifier.size(20.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Delete",
                                                            tint = Color(0xFF255739),
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showCreateQuitDialog = true }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("+ Add habit tracker", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2618))
                                    }
                                }
                            },
                        )
                    }
                }
            } else {
                // Subtle collapsed hint when unpinned
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF191722),
                    border = BorderStroke(1.dp, Color(0xFF2B283A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.toggleNotePinned() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "📌 ${state.pinnedTab.label} pinned note (tap to expand)",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                        Text(
                            text = "Show ›",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accent,
                        )
                    }
                }
            }

            // 4. "WHERE IT WENT" Card with Multi-Colored Progress Bar & Compact "See Money Flow ›" link
            WhereItWentCard(
                spentMinor = state.spentMinor,
                currency = currency,
                categoryTotals = state.categoryTotals,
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
                shape = RoundedCornerShape(18.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier.fillMaxWidth(),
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
                            Box(modifier = Modifier.size(7.dp).background(Color(0xFFA78BFA), CircleShape))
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
                        color = Color.White,
                    )
                }
            }

            // Card 2: RUNWAY
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier.fillMaxWidth(),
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
                            Box(modifier = Modifier.size(7.dp).background(Color(0xFFFBBF24), CircleShape))
                            Text(
                                text = "RUNWAY",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24),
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
                        color = Color.White,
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
                shape = RoundedCornerShape(18.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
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
                            color = Color.White,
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

        // Vertical Side Tabs on the right screen edge (Matches Image 1)
        InsightsSideTabs(
            activeTab = state.pinnedTab,
            goalsCount = state.goals.size,
            capsCount = state.caps.size,
            quitCount = state.quitTrackers.size,
            onSelectTab = { tab -> viewModel.selectPinnedTab(tab) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 115.dp),
        )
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

/** Top Net Cashflow Card with inflow/outflow indicator arrows (Image 1). */
@Composable
private fun TopCashflowCard(
    balanceMinor: Long,
    spentMinor: Long,
    incomeMinor: Long,
    currency: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val displayBalance = if (spentMinor == 0L && incomeMinor == 0L) "₹0" else Money.formatMinorCompact(balanceMinor, currency)
                Text(
                    text = displayBalance,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )

                val subtitle = if (spentMinor == 0L && incomeMinor == 0L) {
                    "Nothing in yet"
                } else {
                    "${Money.formatMinorCompact(incomeMinor, currency)} in · ${Money.formatMinorCompact(spentMinor, currency)} out"
                }
                Text(
                    text = subtitle,
                    fontSize = 13.5.sp,
                    color = TextMuted,
                )
            }

            // Inflow / Outflow Arrow Indicators (Image 1)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Inflow: Green down arrow + tick
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("↓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(10.dp)
                            .background(Color(0xFF34D399), CircleShape),
                    )
                }

                // Outflow: Salmon up arrow + horizontal bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("↑", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFE8B77))
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .background(Color(0xFFFE8B77), CircleShape),
                    )
                }
            }
        }
    }
}

/**
 * Pinned Sticky Note with realistic dog-ear folded corner.
 * Soft pastel paper, bold header, unpin button, and item content.
 */
@Composable
private fun PinnedNoteCard(
    backgroundColor: Color,
    title: String,
    onUnpin: () -> Unit,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    foldSize: Dp = 20.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val foldPx = foldSize.toPx()
                val w = size.width
                val h = size.height
                val r = 16.dp.toPx()

                // Main card body with top-right diagonal cut
                val bodyPath = Path().apply {
                    moveTo(r, 0f)
                    lineTo(w - foldPx, 0f)
                    lineTo(w, foldPx)
                    lineTo(w, h - r)
                    arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 0f, 90f, false)
                    lineTo(r, h)
                    arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
                    lineTo(0f, r)
                    arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
                    close()
                }
                drawPath(bodyPath, backgroundColor)

                // Dog-ear folded triangle flap
                val flapPath = Path().apply {
                    moveTo(w - foldPx, 0f)
                    lineTo(w - foldPx, foldPx)
                    lineTo(w, foldPx)
                    close()
                }
                // Ambient shadow behind flap
                drawPath(flapPath, Color.Black.copy(alpha = 0.12f))
                // Flap body (shaded paper)
                drawPath(flapPath, backgroundColor.copy(alpha = 0.78f))
                // Fold edge crease line
                drawLine(
                    color = Color.Black.copy(alpha = 0.16f),
                    start = Offset(w - foldPx, 0f),
                    end = Offset(w, foldPx),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = Color(0xFF2E2640),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E2640),
                        letterSpacing = 0.5.sp,
                    )
                }

                Text(
                    text = "Unpin",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3B2E53),
                    modifier = Modifier.clickable { onUnpin() },
                )
            }

            content()
        }
    }
}

/**
 * Vertical Side Tabs docked on the right edge of the screen:
 * - GOALS
 * - CAPS
 * - QUIT
 */
@Composable
private fun InsightsSideTabs(
    activeTab: InsightsTabType,
    goalsCount: Int,
    capsCount: Int,
    quitCount: Int,
    onSelectTab: (InsightsTabType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Tab 1: GOALS
        SideTabItem(
            tab = InsightsTabType.GOALS,
            label = "GOALS",
            count = goalsCount,
            backgroundColor = Color(0xFF1E192B),
            textColor = Color(0xFFC9C0E5),
            borderColor = Color(0xFF352D48),
            showPin = true,
            isActive = activeTab == InsightsTabType.GOALS,
            onClick = { onSelectTab(InsightsTabType.GOALS) },
        )

        // Tab 2: CAPS
        SideTabItem(
            tab = InsightsTabType.CAPS,
            label = "CAPS",
            count = capsCount,
            backgroundColor = Color(0xFFE3D698),
            textColor = Color(0xFF2A240A),
            borderColor = Color(0xFFC9BC78),
            showPin = false,
            isActive = activeTab == InsightsTabType.CAPS,
            onClick = { onSelectTab(InsightsTabType.CAPS) },
        )

        // Tab 3: QUIT
        SideTabItem(
            tab = InsightsTabType.QUIT,
            label = "QUIT",
            count = quitCount,
            backgroundColor = Color(0xFFBBDAC4),
            textColor = Color(0xFF0F2416),
            borderColor = Color(0xFFA1C4AC),
            showPin = false,
            isActive = activeTab == InsightsTabType.QUIT,
            onClick = { onSelectTab(InsightsTabType.QUIT) },
        )
    }
}

@Composable
private fun SideTabItem(
    tab: InsightsTabType,
    label: String,
    count: Int,
    backgroundColor: Color,
    textColor: Color,
    borderColor: Color,
    showPin: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Count Circle
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(textColor.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
            }

            // Stacked Vertical Letters
            label.forEach { char ->
                Text(
                    text = char.toString(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    lineHeight = 10.sp,
                )
            }

            if (showPin) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

/** "WHERE IT WENT" card with multi-colored category progress bar & compact "See Money Flow ›" link. */
@Composable
private fun WhereItWentCard(
    spentMinor: Long,
    currency: String,
    categoryTotals: List<com.aditya.moneyish.core.database.CategoryTotal>,
    onOpenMoneyFlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenMoneyFlow),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Row: Orange dot + "WHERE IT WENT" + "See Money Flow ›"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(7.dp).background(Color(0xFFFBBF24), CircleShape))
                    Text(
                        text = "WHERE IT WENT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        letterSpacing = 0.5.sp,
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2DD4BF),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "See Money Flow",
                        tint = Color(0xFF2DD4BF),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            // Amount: "₹2,480 out this month"
            Text(
                text = "${Money.formatMinorCompact(spentMinor, currency)} out this month",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            // Segmented Multi-Colored Bar
            MultiColorCategoryBar(
                categoryTotals = categoryTotals,
                totalMinor = spentMinor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )

            // Category summary line
            val summaryText = if (categoryTotals.isNotEmpty()) {
                categoryTotals.take(3).joinToString(" · ") {
                    "${it.categoryName} ${Money.formatMinorCompact(it.totalMinor, currency)}"
                }
            } else {
                "No expenses recorded yet"
            }

            Text(
                text = summaryText,
                fontSize = 12.sp,
                color = TextMuted,
            )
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
        Color(0xFFA78BFA), // Lifestyle (Lavender)
        Color(0xFF38BDF8), // Food (Cyan)
        Color(0xFFF472B6), // Misc (Pink)
        Color(0xFF34D399), // Transport (Mint)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (categoryTotals.isNotEmpty() && totalMinor > 0) {
            categoryTotals.take(4).forEachIndexed { index, item ->
                val fraction = (item.totalMinor.toFloat() / totalMinor.toFloat()).coerceIn(0.05f, 1f)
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
            // Default segmented subtle placeholder styling
            listOf(0.35f, 0.30f, 0.26f, 0.09f).forEachIndexed { index, weight ->
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(fallbackColors[index % fallbackColors.size].copy(alpha = 0.25f)),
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
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var paceText by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("Jan 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Savings Goal", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name") },
                    placeholder = { Text("e.g. Emergency Fund, New Laptop") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                )
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text("Target Date") },
                    placeholder = { Text("e.g. Jan 2027") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
        containerColor = Color(0xFF1E1C28),
    )
}

@Composable
private fun AddCapDialog(
    currency: String,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (categoryId: Long, categoryName: String, limitMinor: Long) -> Unit,
) {
    var selectedCat by remember { mutableStateOf(categories.firstOrNull()) }
    var limitText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Monthly Budget Cap", color = Color.White, fontWeight = FontWeight.Bold) },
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
                            color = if (isSelected) Color(0xFFE3D698) else Color(0xFF272535),
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFC9BC78) else Color(0xFF38354A)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCat = cat },
                        ) {
                            Text(
                                text = cat.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF2A240A) else Color.White,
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
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
        containerColor = Color(0xFF1E1C28),
    )
}

@Composable
private fun AddQuitDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, startDateMillis: Long, dailyCostMinor: Long) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var dailyCostText by remember { mutableStateOf("") }
    var daysCleanText by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track Habit to Quit", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit to Quit") },
                    placeholder = { Text("e.g. Cigarettes, Takeout, Drinks") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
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
        containerColor = Color(0xFF1E1C28),
    )
}

