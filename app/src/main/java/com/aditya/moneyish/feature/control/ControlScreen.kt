package com.aditya.moneyish.feature.control

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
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
    val isDark = colors.background.luminance() < 0.5f
    val focusPalette = currentFocusPalette(isDark)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = state.currency

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditBoard by remember { mutableStateOf(false) }

    val onLongPressCard: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showEditBoard = true
    }

    fun unpinItem(type: String, id: String, name: String) {
        viewModel.setPin(type, id, false)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "$name unpinned",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.setPin(type, id, true)
            }
        }
    }

    fun addGoalContribution(goal: SavingsGoal, amountMinor: Long) {
        viewModel.addMoneyToGoal(goal.id, amountMinor)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Added ${Money.formatMinorWhole(amountMinor, currency)} to ${goal.name}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.addMoneyToGoal(goal.id, -amountMinor)
            }
        }
    }

    var creatingType by remember { mutableStateOf<String?>(null) }
    var quitToReset by remember { mutableStateOf<QuitTracker?>(null) }

    var selectedGoalForDetail by remember { mutableStateOf<SavingsGoal?>(null) }
    var selectedCapForDetail by remember { mutableStateOf<CategoryCap?>(null) }
    var selectedQuitForDetail by remember { mutableStateOf<QuitTracker?>(null) }
    var selectedHabitForDetail by remember { mutableStateOf<FinancialHabit?>(null) }
    var viewingAllCategory by remember { mutableStateOf<String?>(null) }
    var pendingSwapTarget by remember { mutableStateOf<PinnedSwapTarget?>(null) }

    val boardOrderIndex = remember(state.boardOrder) {
        state.boardOrder.withIndex().associate { (i, key) -> key to i }
    }

    val pinnedGoals = remember(state.goals, boardOrderIndex) {
        state.goals.filter { it.isPinned }.sortedBy { boardOrderIndex["GOAL:${it.id}"] ?: Int.MAX_VALUE }
    }
    val pinnedCaps = remember(state.caps, boardOrderIndex) {
        state.caps.filter { it.isPinned }.sortedBy { boardOrderIndex["CAP:${it.id}"] ?: Int.MAX_VALUE }
    }
    val pinnedQuit = remember(state.quitTrackers, boardOrderIndex) {
        state.quitTrackers.filter { it.isPinned }.sortedBy { boardOrderIndex["QUIT:${it.id}"] ?: Int.MAX_VALUE }
    }
    val pinnedHabits = remember(state.habits, boardOrderIndex) {
        state.habits.filter { it.isPinned }.sortedBy { boardOrderIndex["HABIT:${it.id}"] ?: Int.MAX_VALUE }
    }

    val pinnedCount = pinnedGoals.size + pinnedCaps.size + pinnedQuit.size + pinnedHabits.size
    val allEntries = remember(state.goals, state.caps, state.quitTrackers, state.habits, currency, isDark) {
        buildFocusEntries(
            goals = state.goals,
            caps = state.caps,
            quitTrackers = state.quitTrackers,
            habits = state.habits,
            currency = currency,
            isDark = isDark,
        )
    }
    val pinnedEntries = remember(allEntries, boardOrderIndex) {
        allEntries
            .filter { it.isPinned }
            .sortedBy { boardOrderIndex["${it.type}:${it.id}"] ?: Int.MAX_VALUE }
    }
    val libraryEntries = remember(allEntries) { allEntries.filter { !it.isPinned } }

    val orderedSectionTypes = remember(pinnedEntries) {
        val defaultTypes = listOf("GOAL", "CAP", "QUIT")
        val seen = pinnedEntries.map { it.type }.filter { it in defaultTypes }.distinct()
        seen + defaultTypes.filter { it !in seen }
    }

    val currentlyPinnedItems = remember(pinnedEntries, boardOrderIndex) {
        pinnedEntries.map { entry ->
            CurrentlyPinnedBoardItem(
                type = entry.type,
                id = entry.id,
                title = entry.title,
                subtitle = entry.subtitle,
                color = entry.accentColor,
                onUnpin = { unpinItem(entry.type, entry.id, entry.title) },
            )
        }
    }

    fun requestTogglePin(
        type: String,
        id: String,
        title: String,
        subtitle: String = "",
        color: Color = focusTypeAccent(type, isDark),
        isCurrentlyPinned: Boolean,
    ) {
        if (isCurrentlyPinned) {
            unpinItem(type, id, title)
        } else {
            val livePinnedCount = viewModel.getPinnedCount()
            if (livePinnedCount >= 3) {
                pendingSwapTarget = PinnedSwapTarget(type, id, title, subtitle, color)
            } else {
                viewModel.setPin(type, id, true)
            }
        }
    }

    val allPinnedEmpty = pinnedGoals.isEmpty() && pinnedCaps.isEmpty() &&
        pinnedQuit.isEmpty() && pinnedHabits.isEmpty()

    val hasAnyCreatedItems = state.goals.isNotEmpty() || state.caps.isNotEmpty() ||
        state.quitTrackers.isNotEmpty() || state.habits.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(FocusColors.Bg)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
        // 1. Shared Header (Populated + Empty State)
        FocusBoardHeader(
            pinnedCount = pinnedCount,
            showEditButton = hasAnyCreatedItems,
            onEditClick = { showEditBoard = true },
            onAddClick = { creatingType = "GOAL" },
        )

        // 2. Main Notes Pinboard (Shows Pinned Controls)
        if (allPinnedEmpty) {
            FocusEmptyState(
                onOpenGoal = { creatingType = "GOAL" },
                onOpenCap = { creatingType = "CAP" },
                onOpenQuit = { creatingType = "QUIT" },
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                orderedSectionTypes.forEachIndexed { sectionIndex, sectionType ->
                    val topGap = if (sectionIndex == 0) 8.dp else 26.dp
                    when (sectionType) {
                        "GOAL" -> {
                            item(key = "header_goal") {
                                SectionHeaderRow(
                                    title = "SAVINGS GOALS",
                                    count = state.goals.size,
                                    accentColor = FocusColors.Violet,
                                    badgeBackground = FocusColors.Violet.copy(alpha = 0.20f),
                                    topPadding = topGap,
                                    bottomPadding = 2.dp,
                                    onSeeAll = { viewingAllCategory = "GOALS" },
                                )
                            }
                            if (pinnedGoals.isNotEmpty()) {
                                itemsIndexed(pinnedGoals, key = { _, g -> "goal_${g.id}" }) { idx, goal ->
                                    GoalPaperCard(
                                        goal = goal,
                                        currency = currency,
                                        indexLabel = "${idx + 1}",
                                        onAddMoney = { amount -> addGoalContribution(goal, amount) },
                                        onTogglePin = { unpinItem("GOAL", goal.id, goal.name) },
                                        onDelete = { unpinItem("GOAL", goal.id, goal.name) },
                                        onClick = { selectedGoalForDetail = goal },
                                        onLongClick = onLongPressCard,
                                    )
                                }
                            } else {
                                item(key = "empty_goal") {
                                    QuietEmptyTypeRow(
                                        label = if (state.goals.isNotEmpty()) {
                                            "Nothing pinned yet · Open All items to pin one"
                                        } else {
                                            "No goals yet · Add goal"
                                        },
                                        accentColor = FocusColors.Violet,
                                        onClick = {
                                            if (state.goals.isNotEmpty()) viewingAllCategory = "GOALS" else creatingType = "GOAL"
                                        },
                                    )
                                }
                            }
                        }

                        "CAP" -> {
                            item(key = "header_cap") {
                                SectionHeaderRow(
                                    title = "SPENDING CAPS",
                                    count = state.caps.size,
                                    accentColor = FocusColors.Amber,
                                    badgeBackground = FocusColors.Amber.copy(alpha = 0.20f),
                                    topPadding = topGap,
                                    bottomPadding = 2.dp,
                                    onSeeAll = { viewingAllCategory = "CAPS" },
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
                                    )
                                }
                            } else {
                                item(key = "empty_cap") {
                                    QuietEmptyTypeRow(
                                        label = if (state.caps.isNotEmpty()) {
                                            "Nothing pinned yet · Open All items to pin one"
                                        } else {
                                            "No caps yet · Add cap"
                                        },
                                        accentColor = FocusColors.Amber,
                                        onClick = {
                                            if (state.caps.isNotEmpty()) viewingAllCategory = "CAPS" else creatingType = "CAP"
                                        },
                                    )
                                }
                            }
                        }

                        "QUIT" -> {
                            item(key = "header_quit") {
                                SectionHeaderRow(
                                    title = "QUIT STREAKS",
                                    count = state.quitTrackers.size,
                                    accentColor = FocusColors.Mint,
                                    badgeBackground = FocusColors.Mint.copy(alpha = 0.20f),
                                    topPadding = topGap,
                                    bottomPadding = 2.dp,
                                    onSeeAll = { viewingAllCategory = "QUIT" },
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
                                    )
                                }
                            } else {
                                item(key = "empty_quit") {
                                    QuietEmptyTypeRow(
                                        label = if (state.quitTrackers.isNotEmpty()) {
                                            "Nothing pinned yet · Open All items to pin one"
                                        } else {
                                            "No quit streaks yet · Add quit streak"
                                        },
                                        accentColor = FocusColors.Mint,
                                        onClick = {
                                            if (state.quitTrackers.isNotEmpty()) viewingAllCategory = "QUIT" else creatingType = "QUIT"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // D. Financial Habits (Pinned)
                if (pinnedHabits.isNotEmpty()) {
                    item {
                        SectionHeaderRow(
                            title = "HABITS",
                            count = state.habits.size,
                            accentColor = FocusColors.HabitGold,
                            badgeBackground = FocusColors.HabitGold.copy(alpha = 0.20f),
                            topPadding = 26.dp,
                            bottomPadding = 2.dp,
                            onSeeAll = { viewingAllCategory = "ALL" },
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

    // Overlay 1: All Items ("See all ›" & "Manage all items ›")
    viewingAllCategory?.let { cat ->
        AllItemsDialog(
            initialFilter = cat,
            entries = allEntries,
            pinnedCount = pinnedCount,
            onDismiss = { viewingAllCategory = null },
            onAddNew = { defaultType ->
                viewingAllCategory = null
                creatingType = defaultType
            },
            onTogglePin = { entry ->
                requestTogglePin(
                    type = entry.type,
                    id = entry.id,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    color = entry.accentColor,
                    isCurrentlyPinned = entry.isPinned,
                )
            },
            onOpenDetail = { entry ->
                viewingAllCategory = null
                when (entry.type) {
                    "GOAL" -> selectedGoalForDetail = state.goals.find { it.id == entry.id }
                    "CAP" -> selectedCapForDetail = state.caps.find { it.id == entry.id }
                    "QUIT" -> selectedQuitForDetail = state.quitTrackers.find { it.id == entry.id }
                    "HABIT" -> selectedHabitForDetail = state.habits.find { it.id == entry.id }
                }
            },
            onDelete = { entry ->
                when (entry.type) {
                    "GOAL" -> viewModel.deleteGoal(entry.id)
                    "CAP" -> viewModel.deleteCategoryCap(entry.id)
                    "QUIT" -> viewModel.deleteQuitTracker(entry.id)
                    "HABIT" -> viewModel.deleteHabit(entry.id)
                }
            },
        )
    }

    // Overlay 2: Edit Board ("Edit" header pill or card long press)
    if (showEditBoard) {
        EditBoardDialog(
            pinnedEntries = pinnedEntries,
            libraryEntries = libraryEntries,
            onDismiss = { showEditBoard = false },
            onTogglePin = { entry ->
                requestTogglePin(
                    type = entry.type,
                    id = entry.id,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    color = entry.accentColor,
                    isCurrentlyPinned = entry.isPinned,
                )
            },
            onReorderBoard = { fromType, fromId, toType, toId ->
                viewModel.reorderBoardItems(fromType, fromId, toType, toId)
            },
            onManageAllItems = {
                showEditBoard = false
                viewingAllCategory = "ALL"
            },
        )
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 84.dp, start = 20.dp, end = 20.dp),
    ) { snackbarData ->
        Snackbar(
            snackbarData = snackbarData,
            containerColor = if (isDark) Color(0xFF1E1D27) else FocusColors.Card,
            contentColor = FocusColors.Text,
            actionColor = FocusColors.Violet,
            shape = RoundedCornerShape(12.dp),
        )
    }
}

    // Modal Sheet 1: New Focus Item Sheet
    creatingType?.let { type ->
        NewFocusItemSheet(
            currency = currency,
            initialType = type,
            pinnedCount = pinnedCount,
            availableCategories = state.availableCategories,
            onDismiss = { creatingType = null },
            onCreateGoal = { name, targetMinor, paceMinor, targetDate, haveMinor, pinToBoard ->
                val boardWasFull = pinnedCount >= 3
                creatingType = null
                viewModel.createGoal(
                    name = name,
                    targetMinor = targetMinor,
                    monthlyPaceMinor = paceMinor,
                    targetDate = targetDate,
                    savedMinor = haveMinor,
                    pinToBoard = pinToBoard,
                ) { created ->
                    if (pinToBoard && boardWasFull) {
                        pendingSwapTarget = PinnedSwapTarget(
                            type = "GOAL",
                            id = created.id,
                            title = created.name,
                            subtitle = "${Money.formatMinorWhole(created.savedAmountMinor, currency)} of ${Money.formatMinorWhole(created.targetAmountMinor, currency)}",
                            color = focusPalette.violet,
                        )
                    }
                }
            },
            onCreateCap = { categoryId, name, limitMinor, pinToBoard ->
                val boardWasFull = pinnedCount >= 3
                creatingType = null
                viewModel.createCategoryCap(
                    categoryId = categoryId,
                    name = name,
                    limitMinor = limitMinor,
                    pinToBoard = pinToBoard,
                ) { created ->
                    if (pinToBoard && boardWasFull && !created.isPinned) {
                        pendingSwapTarget = PinnedSwapTarget(
                            type = "CAP",
                            id = created.id,
                            title = "${created.categoryName} Cap",
                            subtitle = "${Money.formatMinorWhole(created.limitMinor, currency)} limit",
                            color = focusPalette.amber,
                        )
                    }
                }
            },
            onCreateQuit = { title, costMinor, pinToBoard ->
                val boardWasFull = pinnedCount >= 3
                creatingType = null
                viewModel.createQuitTracker(
                    title = title,
                    startDateMillis = System.currentTimeMillis(),
                    dailyCostMinor = costMinor,
                    pinToBoard = pinToBoard,
                ) { created ->
                    if (pinToBoard && boardWasFull) {
                        pendingSwapTarget = PinnedSwapTarget(
                            type = "QUIT",
                            id = created.id,
                            title = created.title,
                            subtitle = "0 days clean · ${Money.formatMinorWhole(0L, currency)} saved",
                            color = focusPalette.mint,
                        )
                    }
                }
            },
        )
    }

    // Confirm Dialog: Reset Quit Tracker Confirmation
    quitToReset?.let { tracker ->
        AlertDialog(
            onDismissRequest = { quitToReset = null },
            containerColor = FocusColors.Card,
            title = {
                Text(
                    text = "Reset streak?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FocusColors.Text,
                )
            },
            text = {
                Text(
                    text = "You'll go back to 0 days.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusColors.Muted,
                )
            },
            dismissButton = {
                TextButton(onClick = { quitToReset = null }) {
                    Text("Cancel", color = FocusColors.Muted)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetQuitTracker(tracker.id)
                        quitToReset = null
                    },
                ) {
                    Text(
                        text = "Reset",
                        color = FocusColors.Destructive,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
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
                    color = focusPalette.violet,
                    isCurrentlyPinned = liveGoal.isPinned,
                )
            },
            onAddMoney = { amount -> addGoalContribution(liveGoal, amount) },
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
                    color = focusPalette.amber,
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
                    color = focusPalette.mint,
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
                    color = focusPalette.habitGold,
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

    // Replace a Slot Flow when Board is Full (max 3 items limit)
    pendingSwapTarget?.let { target ->
        ReplaceSlotDialog(
            target = target,
            currentPinnedItems = currentlyPinnedItems,
            onSwap = { replacedItem ->
                viewModel.swapPinned(
                    unpinType = replacedItem.type,
                    unpinId = replacedItem.id,
                    pinType = target.type,
                    pinId = target.id,
                )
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
                    }
                }
            },
            onDismiss = { pendingSwapTarget = null },
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int,
    accentColor: Color,
    badgeBackground: Color,
    onSeeAll: () -> Unit,
    topPadding: androidx.compose.ui.unit.Dp = 4.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 2.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.3.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = accentColor,
            )
            Box(
                modifier = Modifier
                    .height(17.dp)
                    .defaultMinSize(minWidth = 17.dp)
                    .clip(CircleShape)
                    .background(badgeBackground)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$count",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = accentColor,
                )
            }
        }

        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAll)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "See all",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = accentColor,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "See all $title",
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun FocusEmptyState(
    onOpenGoal: () -> Unit,
    onOpenCap: () -> Unit,
    onOpenQuit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            // 1. Center Graphic: 48 radial bars in violet/amber/mint + muted pushpin
            FocusDialGraphic()

            Spacer(Modifier.height(28.dp))

            // 2. Headline
            Text(
                text = "Nothing pinned yet",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                ),
                color = FocusColors.Text,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            // 3. Two-line body copy
            Text(
                text = "Small daily disciplines compound into freedom.\nAdd your first item below to start your board.",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                color = FocusColors.Muted,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(32.dp))

            // 4. Three Action Cards (84dp tall, 20dp margin flush with header)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FocusActionCard(
                    title = "Savings goal",
                    subtitle = "Save toward a target",
                    iconRes = R.drawable.ic_focus_target,
                    accentColor = FocusColors.Violet,
                    onClick = onOpenGoal,
                )

                FocusActionCard(
                    title = "Spending cap",
                    subtitle = "Set a limit and watch it fill up",
                    iconRes = R.drawable.ic_widget_shield,
                    accentColor = FocusColors.Amber,
                    onClick = onOpenCap,
                )

                FocusActionCard(
                    title = "Quit streak",
                    subtitle = "Count clean days and money saved",
                    iconVector = Icons.Rounded.CheckCircle,
                    accentColor = FocusColors.Mint,
                    onClick = onOpenQuit,
                )
            }

            Spacer(Modifier.height(28.dp))

            // 5. Footer Text
            Text(
                text = "Your board holds up to three.",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                ),
                color = FocusColors.Tertiary,
                textAlign = TextAlign.Center,
            )

            // Clearance for floating navigation dock
            Spacer(Modifier.height(110.dp))
        }
    }
}

/**
 * Multi-color radial dial ring: 48 radial bars in three colored groups (violet, amber, mint)
 * with a muted upright pushpin in the center.
 */
@Composable
private fun FocusDialGraphic(
    modifier: Modifier = Modifier,
) {
    val isDark = FocusColors.IsDark
    val violet = FocusColors.Violet
    val amber = FocusColors.Amber
    val mint = FocusColors.Mint
    val trackColor = if (isDark) Color(0xFF272731) else Color(0xFFDDDDE6)
    val hubGradTop = if (isDark) Color(0xFF1D1D28) else Color(0xFFFFFFFF)
    val hubGradBottom = if (isDark) Color(0xFF14141D) else Color(0xFFF0F0F6)
    val hubBorder = if (isDark) Color(0xFF262633) else Color(0xFFDDDDE6)
    val pinTint = if (isDark) Color(0xFF9696A8) else Color(0xFF6E6E78)

    Box(
        modifier = modifier
            .size(124.dp)
            .semantics { contentDescription = "Focus pinboard ring" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.width / 2f - 4.dp.toPx()
            val innerRadius = outerRadius - 17.dp.toPx()
            val tickCount = 48
            val strokeWidth = 2.8.dp.toPx()

            fun cwDistance(a: Float, b: Float): Float {
                val diff = ((a - b) % 360f + 360f) % 360f
                return minOf(diff, 360f - diff)
            }

            fun clusterColor(cwDeg: Float, centerDeg: Float, accent: Color): Color? {
                val d = cwDistance(cwDeg, centerDeg)
                return when {
                    d <= 16f -> accent
                    d <= 24f -> lerp(accent, trackColor, 0.45f)
                    else -> null
                }
            }

            for (i in 0 until tickCount) {
                val cwDeg = i * (360f / tickCount.toFloat())
                val angleDeg = -90f + cwDeg
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val tickColor = clusterColor(cwDeg, 0f, violet)
                    ?: clusterColor(cwDeg, 120f, amber)
                    ?: clusterColor(cwDeg, 240f, mint)
                    ?: trackColor

                val startX = center.x + innerRadius * Math.cos(angleRad).toFloat()
                val startY = center.y + innerRadius * Math.sin(angleRad).toFloat()
                val endX = center.x + outerRadius * Math.cos(angleRad).toFloat()
                val endY = center.y + outerRadius * Math.sin(angleRad).toFloat()

                drawLine(
                    color = tickColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Inner circular hub behind the pushpin
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(hubGradTop, hubGradBottom),
                    ),
                )
                .border(0.75.dp, hubBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                contentDescription = null,
                tint = pinTint,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun FocusActionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    iconVector: ImageVector? = null,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = glassSurfaceColor(FocusColors.Card),
        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .liquidGlass(RoundedCornerShape(24.dp), borderWidth = 0.75.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(focusCardGradient(accentColor)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (iconRes != null) {
                        Icon(
                            imageVector = ImageVector.vectorResource(iconRes),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    } else if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        ),
                        color = FocusColors.Text,
                    )
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                        ),
                        color = FocusColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add $title",
                        tint = FocusColors.OnAccent,
                        modifier = Modifier.size(18.dp),
                    )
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
    val isAdd = label.contains("Add")
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glassSurfaceColor(FocusColors.Card),
        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .liquidGlass(RoundedCornerShape(16.dp), borderWidth = 0.75.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isAdd) Icons.Rounded.Add else ImageVector.vectorResource(R.drawable.ic_pin_outline),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = FocusColors.Text,
            )
        }
    }
}

