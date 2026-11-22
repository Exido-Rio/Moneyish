package com.aditya.moneyish.feature.control

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aditya.moneyish.core.design.components.CategoryIcon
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.aditya.moneyish.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.aditya.moneyish.core.widget.WidgetUpdater
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.InsightsViewModel
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Phase 2 Interactive Control Pinboard:
 * - 2-column or organic responsive layout of tearable paper notes.
 * - Authentic paper details: torn jagged edge, ~5% procedural grain, ±1° tilt,
 *   translucent top tape strip, ticket perforation stub, and folded corner when pinned.
 * - Interactive Disciplines:
 *   1. Savings Goal: Ring progress, amount, "DONE" stamp, quick "Add money" chips.
 *   2. Category Cap: Speedometer meter, limit status, over-budget warning.
 *   3. Quit Tracker: Days clean stamp, money saved, streak reset confirmation.
 *   4. Financial Habit: Money pill tracker with one-tap daily completion.
 * - Rearrange mode: Reorder notes with Move Up / Move Down controls.
 * - Add/Edit via Apple-style Modal Bottom Sheet with 4 tabs.
 * - Enforces max 3 pinned notes sync with Insights dashboard.
 */
data class PinnedSwapTarget(
    val type: String, // "GOAL", "CAP", "QUIT", "HABIT"
    val id: String,
    val title: String,
    val subtitle: String = "",
    val color: Color,
)

data class CurrentlyPinnedBoardItem(
    val type: String,
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Color,
    val onUnpin: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlScreen(
    modifier: Modifier = Modifier,
    onOpenGoals: () -> Unit = {},
    onOpenCaps: () -> Unit = {},
    onOpenQuit: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    viewModel: InsightsViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isArrangeMode by remember { mutableStateOf(false) }

    val onLongPressCard: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isArrangeMode = true
    }

    fun unpinItem(type: String, id: String, name: String) {
        viewModel.setPin(type, id, false)
        WidgetUpdater.updateAll(context)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "$name unpinned",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.setPin(type, id, true)
                WidgetUpdater.updateAll(context)
            }
        }
    }
    var creatingType by remember { mutableStateOf<String?>(null) }
    var selectedGoalForAddMoney by remember { mutableStateOf<SavingsGoal?>(null) }
    var quitToReset by remember { mutableStateOf<QuitTracker?>(null) }

    var selectedGoalForDetail by remember { mutableStateOf<SavingsGoal?>(null) }
    var selectedCapForDetail by remember { mutableStateOf<CategoryCap?>(null) }
    var selectedQuitForDetail by remember { mutableStateOf<QuitTracker?>(null) }
    var selectedHabitForDetail by remember { mutableStateOf<FinancialHabit?>(null) }
    var activePillTab by remember { mutableStateOf<String?>(null) }
    var pendingSwapTarget by remember { mutableStateOf<PinnedSwapTarget?>(null) }

    val pinnedGoals = state.goals.filter { it.isPinned }
    val pinnedCaps = state.caps.filter { it.isPinned }
    val pinnedQuit = state.quitTrackers.filter { it.isPinned }
    val pinnedHabits = state.habits.filter { it.isPinned }

    val pinnedCount = pinnedGoals.size + pinnedCaps.size + pinnedQuit.size + pinnedHabits.size

    val currentlyPinnedItems = remember(pinnedGoals, pinnedCaps, pinnedQuit, pinnedHabits, currency) {
        buildList {
            pinnedGoals.forEach { goal ->
                add(
                    CurrentlyPinnedBoardItem(
                        type = "GOAL",
                        id = goal.id,
                        title = goal.name,
                        subtitle = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                        color = colors.tabGoals,
                        onUnpin = { unpinItem("GOAL", goal.id, goal.name) },
                    )
                )
            }
            pinnedCaps.forEach { cap ->
                add(
                    CurrentlyPinnedBoardItem(
                        type = "CAP",
                        id = cap.id,
                        title = "${cap.categoryName} Cap",
                        subtitle = "${Money.formatMinorWhole(cap.spentMinor, currency)} / ${Money.formatMinorWhole(cap.limitMinor, currency)}",
                        color = colors.tabCaps,
                        onUnpin = { unpinItem("CAP", cap.id, "${cap.categoryName} Cap") },
                    )
                )
            }
            pinnedQuit.forEach { quit ->
                add(
                    CurrentlyPinnedBoardItem(
                        type = "QUIT",
                        id = quit.id,
                        title = quit.title,
                        subtitle = "${Money.formatMinorWhole(quit.savedAmountMinor, currency)} saved",
                        color = colors.tabQuit,
                        onUnpin = { unpinItem("QUIT", quit.id, quit.title) },
                    )
                )
            }
            pinnedHabits.forEach { habit ->
                add(
                    CurrentlyPinnedBoardItem(
                        type = "HABIT",
                        id = habit.id,
                        title = habit.title,
                        subtitle = "${habit.streakDays} day streak",
                        color = Color(0xFFD4B982),
                        onUnpin = { unpinItem("HABIT", habit.id, habit.title) },
                    )
                )
            }
        }
    }

    fun requestTogglePin(
        type: String,
        id: String,
        title: String,
        subtitle: String = "",
        color: Color = colors.accent,
        isCurrentlyPinned: Boolean,
    ) {
        if (isCurrentlyPinned) {
            unpinItem(type, id, title)
        } else {
            val livePinnedCount = viewModel.getPinnedCount()
            if (livePinnedCount >= 3) {
                activePillTab = null
                pendingSwapTarget = PinnedSwapTarget(type, id, title, subtitle, color)
            } else {
                viewModel.setPin(type, id, true)
                WidgetUpdater.updateAll(context)
            }
        }
    }

    // Section scroll indices
    val goalsIndex = if (state.goals.isNotEmpty()) 1 else 0
    val capsIndex = 1 + (if (state.goals.isNotEmpty()) 1 + state.goals.size else 0)
    val habitsIndex = capsIndex + (if (state.caps.isNotEmpty()) 1 + state.caps.size else 0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
        // 1. Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceHigh, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_focus_target),
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Focus",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 24.sp,
                    )
                    Text(
                        text = if (pinnedCount >= 3) "3 / 3 on board (Full)" else "$pinnedCount / 3 on board",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
            }

            // Apple-style Done Button when in Rearrange Mode (hidden when not in arrange mode)
            AnimatedVisibility(
                visible = isArrangeMode,
                enter = fadeIn() + androidx.compose.animation.scaleIn(),
                exit = fadeOut() + androidx.compose.animation.scaleOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFB4A9FA).copy(alpha = 0.2f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = Color(0xFFB4A9FA),
                    ),
                    modifier = Modifier.clickable { isArrangeMode = false },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Done",
                            tint = Color(0xFFB4A9FA),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Done",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB4A9FA),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        // 2. Main Notes Pinboard (Shows Pinned Controls)
        val allPinnedEmpty = pinnedGoals.isEmpty() && pinnedCaps.isEmpty() &&
            pinnedQuit.isEmpty() && pinnedHabits.isEmpty()

        val hasAnyCreatedItems = state.goals.isNotEmpty() || state.caps.isNotEmpty() ||
            state.quitTrackers.isNotEmpty() || state.habits.isNotEmpty()

        if (allPinnedEmpty) {
            FocusEmptyState(
                hasAnyCreatedItems = hasAnyCreatedItems,
                goals = state.goals,
                caps = state.caps,
                quitTrackers = state.quitTrackers,
                onOpenGoal = { creatingType = "GOAL" },
                onOpenCap = { creatingType = "CAP" },
                onOpenQuit = { creatingType = "QUIT" },
                onPinGoal = { goalId ->
                    val g = state.goals.find { it.id == goalId }
                    if (g != null) {
                        requestTogglePin("GOAL", g.id, g.name, "", colors.tabGoals, g.isPinned)
                    } else {
                        viewModel.togglePinGoal(goalId)
                    }
                },
                onPinCap = { capId ->
                    val c = state.caps.find { it.id == capId }
                    if (c != null) {
                        requestTogglePin("CAP", c.id, "${c.categoryName} Cap", "", colors.tabCaps, c.isPinned)
                    } else {
                        viewModel.togglePinCap(capId)
                    }
                },
                onPinQuit = { quitId ->
                    val q = state.quitTrackers.find { it.id == quitId }
                    if (q != null) {
                        requestTogglePin("QUIT", q.id, q.title, "", colors.tabQuit, q.isPinned)
                    } else {
                        viewModel.togglePinQuit(quitId)
                    }
                },
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 52.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Spacer(Modifier.height(4.dp))
                }

                // A. Savings Goals
                item {
                    Text(
                        text = "SAVINGS GOALS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA78BFA),
                        letterSpacing = 1.2.sp,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
                if (pinnedGoals.isNotEmpty()) {
                    itemsIndexed(pinnedGoals, key = { _, g -> "goal_${g.id}" }) { idx, goal ->
                        GoalPaperCard(
                            goal = goal,
                            currency = currency,
                            indexLabel = "${idx + 1}",
                            onAddMoney = { amount ->
                                viewModel.addMoneyToGoal(goal.id, amount)
                            },
                            onTogglePin = { unpinItem("GOAL", goal.id, goal.name) },
                            onDelete = { unpinItem("GOAL", goal.id, goal.name) },
                            onClick = { selectedGoalForDetail = goal },
                            onLongClick = onLongPressCard,
                            isArrangeMode = isArrangeMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < pinnedGoals.lastIndex,
                            onMoveUp = { viewModel.reorderGoals(goal.id, pinnedGoals[idx - 1].id) },
                            onMoveDown = { viewModel.reorderGoals(goal.id, pinnedGoals[idx + 1].id) },
                        )
                    }
                } else {
                    item {
                        QuietEmptyTypeRow(
                            label = if (state.goals.isNotEmpty()) {
                                "Nothing pinned yet · Open Goals to pin one"
                            } else {
                                "No goals yet · Add goal"
                            },
                            accentColor = colors.tabGoals,
                            onClick = {
                                if (state.goals.isNotEmpty()) activePillTab = "GOALS" else creatingType = "GOAL"
                            },
                        )
                    }
                }

                // B. Category Caps
                item {
                    Text(
                        text = "SPENDING CAPS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF59E0B),
                        letterSpacing = 1.2.sp,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
                if (pinnedCaps.isNotEmpty()) {
                    itemsIndexed(pinnedCaps, key = { _, c -> "cap_${c.id}" }) { idx, cap ->
                        CapPaperCard(
                            cap = cap,
                            currency = currency,
                            indexLabel = "${idx + 1}",
                            onTogglePin = { unpinItem("CAP", cap.id, "${cap.categoryName} Cap") },
                            onDelete = { unpinItem("CAP", cap.id, "${cap.categoryName} Cap") },
                            onClick = { selectedCapForDetail = cap },
                            onLongClick = onLongPressCard,
                            isArrangeMode = isArrangeMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < pinnedCaps.lastIndex,
                            onMoveUp = { viewModel.reorderCaps(cap.id, pinnedCaps[idx - 1].id) },
                            onMoveDown = { viewModel.reorderCaps(cap.id, pinnedCaps[idx + 1].id) },
                        )
                    }
                } else {
                    item {
                        QuietEmptyTypeRow(
                            label = if (state.caps.isNotEmpty()) {
                                "Nothing pinned yet · Open All caps to pin one"
                            } else {
                                "No caps yet · Add cap"
                            },
                            accentColor = colors.tabCaps,
                            onClick = {
                                if (state.caps.isNotEmpty()) activePillTab = "CAPS" else creatingType = "CAP"
                            },
                        )
                    }
                }

                // C. Quit Streaks
                item {
                    Text(
                        text = "QUIT STREAKS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981),
                        letterSpacing = 1.2.sp,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
                if (pinnedQuit.isNotEmpty()) {
                    itemsIndexed(pinnedQuit, key = { _, q -> "quit_${q.id}" }) { idx, tracker ->
                        QuitPaperCard(
                            tracker = tracker,
                            currency = currency,
                            indexLabel = "${idx + 1}",
                            onResetStreak = { quitToReset = tracker },
                            onTogglePin = { unpinItem("QUIT", tracker.id, tracker.title) },
                            onDelete = { unpinItem("QUIT", tracker.id, tracker.title) },
                            onClick = { selectedQuitForDetail = tracker },
                            onLongClick = onLongPressCard,
                            isArrangeMode = isArrangeMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < pinnedQuit.lastIndex,
                            onMoveUp = { viewModel.reorderQuitTrackers(tracker.id, pinnedQuit[idx - 1].id) },
                            onMoveDown = { viewModel.reorderQuitTrackers(tracker.id, pinnedQuit[idx + 1].id) },
                        )
                    }
                } else {
                    item {
                        QuietEmptyTypeRow(
                            label = if (state.quitTrackers.isNotEmpty()) {
                                "Nothing pinned yet · Open Quit streaks to pin one"
                            } else {
                                "No quit streaks yet · Add quit streak"
                            },
                            accentColor = colors.tabQuit,
                            onClick = {
                                if (state.quitTrackers.isNotEmpty()) activePillTab = "QUIT" else creatingType = "QUIT"
                            },
                        )
                    }
                }

                // D. Financial Habits (Pinned)
                if (pinnedHabits.isNotEmpty()) {
                    item {
                        Text(
                            text = "FINANCIAL HABITS & PILLS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD4B982),
                            letterSpacing = 1.2.sp,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
                        )
                    }
                    itemsIndexed(pinnedHabits, key = { _, h -> "habit_${h.id}" }) { idx, habit ->
                        HabitPaperCard(
                            habit = habit,
                            currency = currency,
                            indexLabel = "${idx + 1}",
                            onToggleToday = { viewModel.toggleHabitToday(habit.id) },
                            onTogglePin = { unpinItem("HABIT", habit.id, habit.title) },
                            onDelete = { unpinItem("HABIT", habit.id, habit.title) },
                            onClick = { selectedHabitForDetail = habit },
                            onLongClick = onLongPressCard,
                            isArrangeMode = isArrangeMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < pinnedHabits.lastIndex,
                            onMoveUp = { viewModel.reorderHabits(habit.id, pinnedHabits[idx - 1].id) },
                            onMoveDown = { viewModel.reorderHabits(habit.id, pinnedHabits[idx + 1].id) },
                        )
                    }
                }

                // Clearance for floating navigation dock
                item {
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
    }

    // Dismiss active floating side pill card when tapping anywhere outside
    if (activePillTab != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                ) {
                    activePillTab = null
                },
        )
    }

    // 3 Floating Side Pills (on right edge, inspired by Reference Images 2 & 4 & media_1795165133158_f5f8f9ae.jpg)
    ControlSidePills(
        selectedTab = activePillTab,
        onSelectTab = { activePillTab = it },
        goals = state.goals,
        caps = state.caps,
        quitTrackers = state.quitTrackers,
        currency = currency,
        onAddGoal = { creatingType = "GOAL" },
        onAddCap = { creatingType = "CAP" },
        onAddQuit = { creatingType = "QUIT" },
        onTogglePinGoal = { goalId ->
            val goal = state.goals.find { it.id == goalId }
            if (goal != null) {
                requestTogglePin(
                    type = "GOAL",
                    id = goal.id,
                    title = goal.name,
                    subtitle = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                    color = colors.tabGoals,
                    isCurrentlyPinned = goal.isPinned,
                )
            } else {
                viewModel.togglePinGoal(goalId)
            }
        },
        onTogglePinCap = { capId ->
            val cap = state.caps.find { it.id == capId }
            if (cap != null) {
                requestTogglePin(
                    type = "CAP",
                    id = cap.id,
                    title = "${cap.categoryName} Cap",
                    subtitle = "${Money.formatMinorWhole(cap.spentMinor, currency)} / ${Money.formatMinorWhole(cap.limitMinor, currency)}",
                    color = colors.tabCaps,
                    isCurrentlyPinned = cap.isPinned,
                )
            } else {
                viewModel.togglePinCap(capId)
            }
        },
        onTogglePinQuit = { quitId ->
            val quit = state.quitTrackers.find { it.id == quitId }
            if (quit != null) {
                requestTogglePin(
                    type = "QUIT",
                    id = quit.id,
                    title = quit.title,
                    subtitle = "${Money.formatMinorWhole(quit.savedAmountMinor, currency)} saved",
                    color = colors.tabQuit,
                    isCurrentlyPinned = quit.isPinned,
                )
            } else {
                viewModel.togglePinQuit(quitId)
            }
        },
        onOpenGoalDetail = { selectedGoalForDetail = it },
        onOpenCapDetail = { selectedCapForDetail = it },
        onOpenQuitDetail = { selectedQuitForDetail = it },
        onReorderGoal = { fromId, toId -> viewModel.reorderGoals(fromId, toId) },
        onReorderCap = { fromId, toId -> viewModel.reorderCaps(fromId, toId) },
        onReorderQuit = { fromId, toId -> viewModel.reorderQuitTrackers(fromId, toId) },
        onScrollToSection = { section ->
            coroutineScope.launch {
                val targetIdx = when (section) {
                    "GOALS" -> goalsIndex
                    "CAPS" -> capsIndex
                    else -> habitsIndex
                }
                listState.animateScrollToItem(targetIdx)
            }
        },
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(bottom = 60.dp),
    )

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
    ) { snackbarData ->
        Snackbar(
            snackbarData = snackbarData,
            containerColor = Color(0xFF1E1D27),
            contentColor = colors.textPrimary,
            actionColor = colors.accent,
            shape = RoundedCornerShape(12.dp),
        )
    }
}

    // Modal Sheet 1: Create New Control Note
    creatingType?.let { type ->
        CreateControlBottomSheet(
            currency = currency,
            initialType = type,
            availableCategories = state.availableCategories,
            onDismiss = { creatingType = null },
            onCreateGoal = { name, targetMinor, paceMinor, targetDate, haveMinor ->
                viewModel.createGoal(name, targetMinor, paceMinor, targetDate, haveMinor)
                WidgetUpdater.updateAll(context)
                creatingType = null
            },
            onCreateCap = { categoryId, name, limitMinor ->
                viewModel.createCategoryCap(categoryId, name, limitMinor)
                WidgetUpdater.updateAll(context)
                creatingType = null
            },
            onCreateQuit = { title, costMinor ->
                viewModel.createQuitTracker(title, System.currentTimeMillis(), costMinor)
                WidgetUpdater.updateAll(context)
                creatingType = null
            },
        )
    }

    // Modal Sheet 2: Reset Quit Tracker Confirmation
    quitToReset?.let { tracker ->
        ModalBottomSheet(
            onDismissRequest = { quitToReset = null },
            containerColor = colors.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Reset streak for \"${tracker.title}\"?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "This will reset your ${tracker.daysClean}-day clean streak to 0. You can begin a new streak immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        onClick = { quitToReset = null },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            viewModel.resetQuitTracker(tracker.id)
                            WidgetUpdater.updateAll(context)
                            quitToReset = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.spend),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Reset Streak", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Detail Sheet 1: Savings Goal Details
    selectedGoalForDetail?.let { target ->
        val liveGoal = state.goals.find { it.id == target.id } ?: target
        GoalDetailBottomSheet(
            goal = liveGoal,
            currency = currency,
            onDismiss = { selectedGoalForDetail = null },
            onTogglePin = {
                requestTogglePin(
                    type = "GOAL",
                    id = liveGoal.id,
                    title = liveGoal.name,
                    subtitle = "${Money.formatMinorWhole(liveGoal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(liveGoal.targetAmountMinor, currency)}",
                    color = colors.tabGoals,
                    isCurrentlyPinned = liveGoal.isPinned,
                )
            },
            onAddMoney = { amount -> viewModel.addMoneyToGoal(liveGoal.id, amount) },
            onDelete = {
                viewModel.deleteGoal(liveGoal.id)
                selectedGoalForDetail = null
            },
        )
    }

    // Detail Sheet 2: Spending Cap Details
    selectedCapForDetail?.let { target ->
        val liveCap = state.caps.find { it.id == target.id } ?: target
        CapDetailBottomSheet(
            cap = liveCap,
            currency = currency,
            onDismiss = { selectedCapForDetail = null },
            onTogglePin = {
                requestTogglePin(
                    type = "CAP",
                    id = liveCap.id,
                    title = "${liveCap.categoryName} Cap",
                    subtitle = "${Money.formatMinorWhole(liveCap.spentMinor, currency)} / ${Money.formatMinorWhole(liveCap.limitMinor, currency)}",
                    color = colors.tabCaps,
                    isCurrentlyPinned = liveCap.isPinned,
                )
            },
            onDelete = {
                viewModel.deleteCategoryCap(liveCap.id)
                selectedCapForDetail = null
            },
        )
    }

    // Detail Sheet 3: Quit Tracker Details
    selectedQuitForDetail?.let { target ->
        val liveQuit = state.quitTrackers.find { it.id == target.id } ?: target
        QuitDetailBottomSheet(
            tracker = liveQuit,
            currency = currency,
            onDismiss = { selectedQuitForDetail = null },
            onTogglePin = {
                requestTogglePin(
                    type = "QUIT",
                    id = liveQuit.id,
                    title = liveQuit.title,
                    subtitle = "${Money.formatMinorWhole(liveQuit.savedAmountMinor, currency)} saved",
                    color = colors.tabQuit,
                    isCurrentlyPinned = liveQuit.isPinned,
                )
            },
            onResetStreak = { quitToReset = liveQuit },
            onDelete = {
                viewModel.deleteQuitTracker(liveQuit.id)
                selectedQuitForDetail = null
            },
        )
    }

    // Detail Sheet 4: Financial Habit Details
    selectedHabitForDetail?.let { target ->
        val liveHabit = state.habits.find { it.id == target.id } ?: target
        HabitDetailBottomSheet(
            habit = liveHabit,
            currency = currency,
            onDismiss = { selectedHabitForDetail = null },
            onTogglePin = {
                requestTogglePin(
                    type = "HABIT",
                    id = liveHabit.id,
                    title = liveHabit.title,
                    subtitle = "${liveHabit.streakDays} day streak",
                    color = Color(0xFFD4B982),
                    isCurrentlyPinned = liveHabit.isPinned,
                )
            },
            onToggleToday = { viewModel.toggleHabitToday(liveHabit.id) },
            onDelete = {
                viewModel.deleteHabit(liveHabit.id)
                selectedHabitForDetail = null
            },
        )
    }

    // Swap Modal Sheet when Board is Full (max 3 items limit)
    pendingSwapTarget?.let { target ->
        BoardFullSwapBottomSheet(
            target = target,
            currentPinnedItems = currentlyPinnedItems,
            onSwap = { replacedItem ->
                viewModel.swapPinned(
                    unpinType = replacedItem.type,
                    unpinId = replacedItem.id,
                    pinType = target.type,
                    pinId = target.id,
                )
                WidgetUpdater.updateAll(context)
                pendingSwapTarget = null
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "Swapped ${replacedItem.title} for ${target.title}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.swapPinned(
                            unpinType = target.type,
                            unpinId = target.id,
                            pinType = replacedItem.type,
                            pinId = replacedItem.id,
                        )
                        WidgetUpdater.updateAll(context)
                    }
                }
            },
            onDismiss = { pendingSwapTarget = null },
        )
    }
}

/**
 * Apple-style Modal Bottom Sheet shown when board already has 3 controls pinned.
 * "Board is full. Replace which one?"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoardFullSwapBottomSheet(
    target: PinnedSwapTarget,
    currentPinnedItems: List<CurrentlyPinnedBoardItem>,
    onSwap: (CurrentlyPinnedBoardItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val haptic = LocalHapticFeedback.current
    var isSwapping by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colors.surfaceHigh,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { paneTitle = "Swap one out?" }
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: Calm amber accent icon circle (zero red)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Swap one out?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Your board holds 3. Choose which one to replace with ${target.title}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Swapped-out items stay saved in their tabs.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.textTertiary,
                    )
                }
            }

            // Incoming target preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = target.color.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, target.color.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(target.color),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PINNING NEW ${when (target.type) { "GOAL" -> "GOAL"; "CAP" -> "CAP"; "QUIT" -> "QUIT STREAK"; "HABIT" -> "HABIT"; else -> "ITEM" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = target.color,
                        )
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            // List of currently pinned items to replace
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                currentPinnedItems.forEach { item ->
                    val typeLabel = when (item.type) {
                        "GOAL" -> "Goal"
                        "CAP" -> "Cap"
                        "QUIT" -> "Quit streak"
                        "HABIT" -> "Habit"
                        else -> item.type
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.surfaceHigh),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSwapping) {
                                if (!isSwapping) {
                                    isSwapping = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSwap(item)
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(item.color),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = item.color.copy(alpha = 0.20f),
                                        ) {
                                            Text(
                                                text = typeLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceHigh,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .semantics {
                                        contentDescription = "Swap out ${item.title} for ${target.title}"
                                    },
                            ) {
                                Text(
                                    text = "Swap out",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isSwapping) colors.accent else colors.textTertiary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Visible secondary Cancel button (at least 48dp high, contrast >= 4.5:1)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, Color(0xFF383545)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(enabled = !isSwapping, onClick = onDismiss),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Apple-style Modal Bottom Sheet with 3 discipline tabs:
 * 1. Goal
 * 2. Cap
 * 3. Quit
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateControlBottomSheet(
    currency: String,
    initialType: String = "GOAL",
    availableCategories: List<com.aditya.moneyish.core.database.CategoryEntity>,
    onDismiss: () -> Unit,
    onCreateGoal: (name: String, targetMinor: Long, paceMinor: Long, targetDate: String, haveMinor: Long) -> Unit,
    onCreateCap: (categoryId: Long, name: String, limitMinor: Long) -> Unit,
    onCreateQuit: (title: String, costMinor: Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val tabTitles = listOf("Goal", "Cap", "Quit Streak")
    var selectedTab by remember(initialType) {
        mutableIntStateOf(
            when (initialType) {
                "CAP" -> 1
                "QUIT" -> 2
                else -> 0
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "New Focus Note",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )

            // Discipline Tabs (3 tabs: Goal, Cap, Quit)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.surfaceHigh,
                contentColor = colors.textPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = when (selectedTab) {
                            0 -> colors.tabGoals
                            1 -> colors.tabCaps
                            else -> colors.tabQuit
                        },
                    )
                },
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) colors.textPrimary else colors.textTertiary,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> GoalTabContent(currency = currency, onCreate = onCreateGoal)
                1 -> CapTabContent(currency = currency, categories = availableCategories, onCreate = onCreateCap)
                2 -> QuitTabContent(currency = currency, onCreate = onCreateQuit)
            }
        }
    }
}

@Composable
private fun GoalTabContent(
    currency: String,
    onCreate: (String, Long, Long, String, Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var name by remember { mutableStateOf("") }
    var targetStr by remember { mutableStateOf("") }
    var haveStr by remember { mutableStateOf("") }
    var paceStr by remember { mutableStateOf("") }

    val targetMinor = (targetStr.toLongOrNull() ?: 0L) * 100L
    val haveMinor = (haveStr.toLongOrNull() ?: 0L) * 100L
    val neededMinor = maxOf(0L, targetMinor - haveMinor)
    val paceMinor = (paceStr.toLongOrNull() ?: 0L) * 100L
    val isValid = name.isNotBlank() && targetMinor > 0L

    val monthsNeeded = if (paceMinor > 0L && neededMinor > 0L) {
        ((neededMinor.toDouble() / paceMinor.toDouble()).toInt()).coerceIn(1, 120)
    } else 6

    val targetDate = remember(monthsNeeded) {
        LocalDate.now().plusMonths(monthsNeeded.toLong()).format(DateTimeFormatter.ofPattern("MMM yyyy"))
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // LIVE PREVIEW CARD (Image 4 & Image 6)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceHigh,
            border = BorderStroke(1.dp, colors.tabGoals.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "NEW GOAL",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.tabGoals,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (name.isNotBlank()) name else "Goal Name",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    if (targetMinor > 0L) {
                        Text(
                            text = "${Money.formatMinorWhole(haveMinor, currency)} of ${Money.formatMinorWhole(targetMinor, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.tabGoals,
                        )
                    }
                }

                if (targetMinor > 0L) {
                    val progressFraction = (haveMinor.toFloat() / targetMinor.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.tabGoals),
                        )
                    }
                }

                Text(
                    text = if (targetMinor > 0L && paceMinor > 0L) {
                        "Arrive by $targetDate at ${Money.formatMinorWhole(paceMinor, currency)} a month ($monthsNeeded months)"
                    } else if (targetMinor > 0L) {
                        "Target: ${Money.formatMinorWhole(targetMinor, currency)} · Deposit: ${Money.formatMinorWhole(haveMinor, currency)}"
                    } else {
                        "Enter target cost, starting deposit & monthly pace"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("For (e.g. Phone, Trip, Emergency Fund)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.tabGoals,
                focusedLabelColor = colors.tabGoals,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = targetStr,
                onValueChange = {
                    targetStr = it.filter { ch -> ch.isDigit() }
                    val t = (it.toLongOrNull() ?: 0L) * 100L
                    val h = (haveStr.toLongOrNull() ?: 0L) * 100L
                    val rem = maxOf(0L, t - h)
                    if (rem > 0L && (paceStr.isBlank() || paceStr == "0")) {
                        val autoPace = (rem / 6).coerceAtLeast(100_00L)
                        paceStr = (autoPace / 100L).toString()
                    }
                },
                label = { Text("Costs (Target ₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.tabGoals,
                    focusedLabelColor = colors.tabGoals,
                ),
            )

            OutlinedTextField(
                value = haveStr,
                onValueChange = {
                    haveStr = it.filter { ch -> ch.isDigit() }
                },
                label = { Text("Have / Deposit (₹)") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.tabGoals,
                    focusedLabelColor = colors.tabGoals,
                ),
            )
        }

        // Stepper for Monthly Pace (Image 4 & 6)
        Text(
            text = "MONTHLY PACE",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            fontWeight = FontWeight.Bold,
            color = colors.textTertiary,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceHigh)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // [-] Stepper button
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.surfaceHigh),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        val cur = paceStr.toLongOrNull() ?: 500L
                        val next = (cur - 250L).coerceAtLeast(100L)
                        paceStr = next.toString()
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease pace", tint = colors.textPrimary)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (paceMinor > 0L) "${Money.formatMinorWhole(paceMinor, currency)} / mo" else "Set monthly pace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.tabGoals,
                )
                Text(
                    text = if (targetMinor > 0L && paceMinor > 0L) "$monthsNeeded months to target ($targetDate)" else "Adjust pace or choose chip",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }

            // [+] Stepper button
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.surfaceHigh),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        val cur = paceStr.toLongOrNull() ?: 0L
                        val next = if (cur == 0L) 500L else cur + 250L
                        paceStr = next.toString()
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase pace", tint = colors.textPrimary)
                }
            }
        }

        // Quick Pace Chips ("OTHER PACES")
        Text(
            text = "OTHER PACES",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            fontWeight = FontWeight.Bold,
            color = colors.textTertiary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(3 to "3m", 6 to "6m", 12 to "12m", 24 to "24m").forEach { (m, label) ->
                val isCurrent = monthsNeeded == m
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrent) colors.tabGoals.copy(alpha = 0.25f) else colors.surfaceHigh,
                    border = BorderStroke(1.dp, if (isCurrent) colors.tabGoals else colors.surfaceHigh),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val rem = maxOf(0L, targetMinor - haveMinor)
                            val calcPaceMinor = if (rem > 0) (rem / m) else (m * 500_00L)
                            paceStr = (calcPaceMinor / 100L).coerceAtLeast(100L).toString()
                        },
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) colors.tabGoals else colors.textSecondary,
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                onCreate(name.trim(), targetMinor, paceMinor, targetDate, haveMinor)
            },
            enabled = isValid,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tabGoals),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = if (paceMinor > 0L) "Save ${Money.formatMinorCompact(paceMinor, currency)} a month for it" else "Create Goal",
                color = InkPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CapTabContent(
    currency: String,
    categories: List<com.aditya.moneyish.core.database.CategoryEntity>,
    onCreate: (Long, String, Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }
    var limitStr by remember { mutableStateOf("") }

    val limitMinor = (limitStr.toLongOrNull() ?: 0L) * 100L
    val isValid = selectedCategory != null && limitMinor > 0L

    val today = LocalDate.now()
    val daysInMonth = today.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth
    val daysLeft = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
    val dailyAllowanceMinor = if (limitMinor > 0) (limitMinor / daysLeft) else 0L

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // LIVE PREVIEW CARD (directly from Image 2!)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceHigh,
            border = BorderStroke(1.dp, colors.tabCaps.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "NEW CAP",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                )

                Text(
                    text = if (limitMinor > 0 && selectedCategory != null) {
                        "No more than ${Money.formatMinorCompact(limitMinor, currency)} a month on ${selectedCategory?.name}"
                    } else {
                        "No more than ₹... a month on ${selectedCategory?.name ?: "category"}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )

                Text(
                    text = "THIS MONTH SO FAR",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                )

                // Horizontal limit bar preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "₹0 of ${if (limitMinor > 0) Money.formatMinorWhole(limitMinor, currency) else "₹0"} this month",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }

                Text(
                    text = if (limitMinor > 0) {
                        "${Money.formatMinorWhole(limitMinor, currency)} left · about ${Money.formatMinorWhole(dailyAllowanceMinor, currency)} a day until the month ends"
                    } else {
                        "Enter cap limit to calculate daily budget"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        // WHICH CATEGORY (Image 2 style category selection chips)
        if (categories.isNotEmpty()) {
            Text(
                text = "WHICH CATEGORY",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                fontWeight = FontWeight.Bold,
                color = colors.textTertiary,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory?.id == cat.id
                    val catColor = when (cat.name.lowercase()) {
                        "housing", "rent" -> Color(0xFF90CDF4)
                        "food", "dining" -> Color(0xFFFEB2B2)
                        "transport", "travel" -> Color(0xFF9AE6B4)
                        "lifestyle", "shopping" -> Color(0xFFD6BCFA)
                        "health", "medical" -> Color(0xFFFBD38D)
                        else -> colors.tabCaps
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { selectedCategory = cat },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(catColor.copy(alpha = if (isSelected) 0.35f else 0.15f))
                                .then(
                                    if (isSelected) Modifier.border(2.dp, catColor, RoundedCornerShape(16.dp))
                                    else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryIcon(
                                categoryId = cat.id,
                                tint = if (isSelected) catColor else colors.textSecondary,
                                iconKey = cat.icon,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) colors.textPrimary else colors.textTertiary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Amount input field
        OutlinedTextField(
            value = limitStr,
            onValueChange = { limitStr = it.filter { ch -> ch.isDigit() } },
            label = { Text("Monthly Cap Limit (₹)") },
            placeholder = { Text("e.g. 5000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.tabCaps,
                focusedLabelColor = colors.tabCaps,
            ),
        )

        // Add cap button (Image 2 style)
        Button(
            onClick = {
                val cat = selectedCategory ?: return@Button
                onCreate(cat.id, cat.name, limitMinor)
            },
            enabled = isValid,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tabCaps),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Add cap",
                color = InkPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun QuitTabContent(
    currency: String,
    onCreate: (String, Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var title by remember { mutableStateOf("") }
    var costStr by remember { mutableStateOf("") }

    val costMinor = (costStr.toLongOrNull() ?: 0L) * 100L
    val isValid = title.isNotBlank() && costMinor > 0L

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // LIVE PREVIEW CARD (Image 3 style)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceHigh,
            border = BorderStroke(1.dp, colors.tabQuit.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "NEW QUIT TRACKER",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.tabQuit,
                )

                Text(
                    text = if (title.isNotBlank()) title else "Habit to quit",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )

                Text(
                    text = if (costMinor > 0L) {
                        "You'll save ${Money.formatMinorCompact(costMinor * 30L, currency)} each month by quitting this"
                    } else {
                        "Enter habit name & avoided daily cost"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Habit to Quit (e.g., Cigarettes, Food Delivery)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.tabQuit,
                focusedLabelColor = colors.tabQuit,
            ),
        )

        OutlinedTextField(
            value = costStr,
            onValueChange = { costStr = it.filter { ch -> ch.isDigit() } },
            label = { Text("Estimated Daily Cost Avoided (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.tabQuit,
                focusedLabelColor = colors.tabQuit,
            ),
        )

        Button(
            onClick = {
                onCreate(title.trim(), costMinor)
            },
            enabled = isValid,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tabQuit),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Create Quit Tracker",
                color = InkPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Calm, reassuring empty state for the Focus pinboard.
 * Follows the spec:
 * - If a type has no saved items: a single quiet row, "No caps yet · Add cap", opening the existing add flow.
 * - If items exist but none are pinned: "Nothing pinned yet · Open All caps to pin one."
 * - Styled like the cards, with no alarming colors, touch targets >= 44dp, contrast >= 4.5:1.
 */
@Composable
private fun FocusEmptyState(
    hasAnyCreatedItems: Boolean,
    goals: List<SavingsGoal>,
    caps: List<CategoryCap>,
    quitTrackers: List<QuitTracker>,
    onOpenGoal: () -> Unit,
    onOpenCap: () -> Unit,
    onOpenQuit: () -> Unit,
    onPinGoal: (String) -> Unit,
    onPinCap: (String) -> Unit,
    onPinQuit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 52.dp, top = 16.dp, bottom = 96.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Calm Hero Banner
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color(0xFF262531)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Nothing pinned yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (!hasAnyCreatedItems) {
                            "Small daily disciplines compound into freedom. Add your first item below or tap the tabs on the right."
                        } else {
                            "Nothing pinned yet · Open side tabs to pin one."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp,
                    )
                }
            }

            // A. Savings Goals
            if (goals.isEmpty()) {
                QuietEmptyTypeRow(
                    label = "No goals yet · Add goal",
                    accentColor = colors.tabGoals,
                    onClick = onOpenGoal,
                )
            } else {
                val unpinnedGoals = goals.filter { !it.isPinned }
                if (unpinnedGoals.isNotEmpty()) {
                    unpinnedGoals.forEach { goal ->
                        QuickPinRow(
                            icon = "🎯",
                            title = goal.name,
                            subtitle = "Target ₹${goal.targetAmountMinor / 100}",
                            accentColor = colors.tabGoals,
                            onPin = { onPinGoal(goal.id) },
                        )
                    }
                }
            }

            // B. Category Caps
            if (caps.isEmpty()) {
                QuietEmptyTypeRow(
                    label = "No caps yet · Add cap",
                    accentColor = colors.tabCaps,
                    onClick = onOpenCap,
                )
            } else {
                val unpinnedCaps = caps.filter { !it.isPinned }
                if (unpinnedCaps.isNotEmpty()) {
                    unpinnedCaps.forEach { cap ->
                        QuickPinRow(
                            icon = "🛡️",
                            title = "${cap.categoryName} Cap",
                            subtitle = "Limit ₹${cap.limitMinor / 100}",
                            accentColor = colors.tabCaps,
                            onPin = { onPinCap(cap.id) },
                        )
                    }
                }
            }

            // C. Quit Streaks
            if (quitTrackers.isEmpty()) {
                QuietEmptyTypeRow(
                    label = "No quit streaks yet · Add quit streak",
                    accentColor = colors.tabQuit,
                    onClick = onOpenQuit,
                )
            } else {
                val unpinnedQuit = quitTrackers.filter { !it.isPinned }
                if (unpinnedQuit.isNotEmpty()) {
                    unpinnedQuit.forEach { quit ->
                        QuickPinRow(
                            icon = "🔥",
                            title = quit.title,
                            subtitle = "${quit.daysClean}d clean streak",
                            accentColor = colors.tabQuit,
                            onPin = { onPinQuit(quit.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuietEmptyTypeRow(
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isAdd = label.contains("Add")
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, Color(0xFF262531)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isAdd) Icons.Rounded.Add else Icons.Rounded.PushPin,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun QuickPinRow(
    icon: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    onPin: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, Color(0xFF262531)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(icon, fontSize = 16.sp)
                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        text = subtitle,
                        color = colors.textTertiary,
                        fontSize = 11.5.sp,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .semantics { contentDescription = "Pin $title to board" }
                    .clickable { onPin() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Pin to board",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

