package com.aditya.moneyish.feature.control

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.aditya.moneyish.R
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.components.LiquidAuroraBackdrop
import com.aditya.moneyish.core.design.components.ProvideAuroraBackdrop
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidBackdropSource
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.rememberLiquidBackdropSourceState
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlin.math.roundToInt

/**
 * Unified row model for Edit Board, All Items, and Replace a Slot.
 */
data class FocusBoardEntry(
    val type: String, // "GOAL", "CAP", "QUIT", "HABIT"
    val id: String,
    val title: String,
    val subtitle: String,
    val isPinned: Boolean,
    val accentColor: Color,
)

fun buildFocusEntries(
    goals: List<SavingsGoal>,
    caps: List<CategoryCap>,
    quitTrackers: List<QuitTracker>,
    habits: List<FinancialHabit>,
    currency: String,
    isDark: Boolean = true,
): List<FocusBoardEntry> {
    val palette = currentFocusPalette(isDark)
    return buildList {
        goals.forEach { goal ->
            add(
                FocusBoardEntry(
                    type = "GOAL",
                    id = goal.id,
                    title = goal.name,
                    subtitle = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                    isPinned = goal.isPinned,
                    accentColor = palette.violet,
                ),
            )
        }
        caps.forEach { cap ->
            val diff = cap.limitMinor - cap.spentMinor
            val sub = if (diff >= 0L) {
                "${Money.formatMinorWhole(diff, currency)} left of ${Money.formatMinorWhole(cap.limitMinor, currency)}"
            } else {
                "${Money.formatMinorWhole(-diff, currency)} over of ${Money.formatMinorWhole(cap.limitMinor, currency)}"
            }
            add(
                FocusBoardEntry(
                    type = "CAP",
                    id = cap.id,
                    title = "${cap.categoryName} Cap",
                    subtitle = sub,
                    isPinned = cap.isPinned,
                    accentColor = palette.amber,
                ),
            )
        }
        quitTrackers.forEach { quit ->
            val dayWord = if (quit.daysClean == 1) "day" else "days"
            val sub = "${quit.daysClean} $dayWord clean · ${Money.formatMinorWhole(quit.savedAmountMinor, currency)} saved"
            add(
                FocusBoardEntry(
                    type = "QUIT",
                    id = quit.id,
                    title = quit.title,
                    subtitle = sub,
                    isPinned = quit.isPinned,
                    accentColor = palette.mint,
                ),
            )
        }
        habits.forEach { habit ->
            add(
                FocusBoardEntry(
                    type = "HABIT",
                    id = habit.id,
                    title = habit.title,
                    subtitle = "${habit.streakDays} day streak",
                    isPinned = habit.isPinned,
                    accentColor = palette.habitGold,
                ),
            )
        }
    }
}

/**
 * Full-screen "All items" management overlay opened from "See all ›" or "Manage all items ›".
 */
@Composable
fun AllItemsDialog(
    initialFilter: String, // "ALL", "GOALS", "CAPS", "QUIT"
    entries: List<FocusBoardEntry>,
    pinnedCount: Int,
    onDismiss: () -> Unit,
    onAddNew: (String) -> Unit,
    onTogglePin: (FocusBoardEntry) -> Unit,
    onOpenDetail: (FocusBoardEntry) -> Unit,
    onDelete: (FocusBoardEntry) -> Unit,
) {
    var activeFilter by remember(initialFilter) {
        mutableStateOf(
            when (initialFilter) {
                "GOAL", "GOALS" -> "GOALS"
                "CAP", "CAPS" -> "CAPS"
                "QUIT" -> "QUIT"
                else -> "ALL"
            },
        )
    }
    var pendingDelete by remember { mutableStateOf<FocusBoardEntry?>(null) }

    val filteredEntries = remember(entries, activeFilter) {
        val base = when (activeFilter) {
            "GOALS" -> entries.filter { it.type == "GOAL" }
            "CAPS" -> entries.filter { it.type == "CAP" }
            "QUIT" -> entries.filter { it.type == "QUIT" }
            else -> entries
        }
        base.sortedByDescending { it.isPinned }
    }

    val counts = remember(entries) {
        mapOf(
            "ALL" to entries.size,
            "GOALS" to entries.count { it.type == "GOAL" },
            "CAPS" to entries.count { it.type == "CAP" },
            "QUIT" to entries.count { it.type == "QUIT" },
        )
    }

    val isGlass = LocalLiquidGlassEnabled.current
    val dialogBackdropState = rememberLiquidBackdropSourceState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ProvideAuroraBackdrop(dialogBackdropState) {
            Box(Modifier.fillMaxSize()) {
                if (isGlass) {
                    LiquidAuroraBackdrop(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropSource(dialogBackdropState),
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { paneTitle = "All items" },
                    color = glassScreenBackground(FocusColors.Bg),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    ) {
                        FocusSubScreenHeader(
                            title = "All items",
                            subtitle = "${entries.size} ${if (entries.size == 1) "item" else "items"} · $pinnedCount / 3 on board",
                            onBack = onDismiss,
                            trailingAction = {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isGlass) {
                                                Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                                            } else {
                                                Modifier
                                                    .background(FocusColors.Card.copy(alpha = 0.85f))
                                                    .border(0.75.dp, FocusColors.Border, CircleShape)
                                            },
                                        )
                                        .clickable {
                                            val defaultType = when (activeFilter) {
                                                "CAPS" -> "CAP"
                                                "QUIT" -> "QUIT"
                                                else -> "GOAL"
                                            }
                                            onAddNew(defaultType)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add new item",
                                        tint = FocusColors.Text,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        )

                // Category Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filters = listOf(
                        Triple("ALL", "All", FocusColors.Text),
                        Triple("GOALS", "Goals", FocusColors.Violet),
                        Triple("CAPS", "Caps", FocusColors.Amber),
                        Triple("QUIT", "Streaks", FocusColors.Mint),
                    )
                    filters.forEach { (key, label, accent) ->
                        val selected = activeFilter == key
                        val count = counts[key] ?: 0
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(CircleShape)
                                .clickable { activeFilter = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = glassSurfaceColor(if (selected) accent.copy(alpha = 0.16f) else FocusColors.Card),
                                border = if (isGlass && !selected) {
                                    null
                                } else {
                                    BorderStroke(
                                        width = if (selected) 1.dp else 0.75.dp,
                                        color = if (selected) accent else FocusColors.Border,
                                    )
                                },
                                modifier = Modifier
                                    .height(34.dp)
                                    .liquidGlass(
                                        CircleShape,
                                        borderWidth = if (selected) 1.dp else 0.75.dp,
                                        tintOverride = if (selected) accent.copy(alpha = 0.22f) else null,
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = if (selected) accent else FocusColors.Muted,
                                    )
                                    Text(
                                        text = "$count",
                                        style = focusTabularStyle(11.5f, FontWeight.SemiBold),
                                        color = if (selected) accent else FocusColors.Tertiary,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = when (activeFilter) {
                                    "GOALS" -> "No savings goals yet"
                                    "CAPS" -> "No spending caps yet"
                                    "QUIT" -> "No quit streaks yet"
                                    else -> "No Focus items yet"
                                },
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = FocusColors.Text,
                            )
                            val addType = when (activeFilter) {
                                "CAPS" -> "CAP"
                                "QUIT" -> "QUIT"
                                else -> "GOAL"
                            }
                            val addAccent = focusTypeAccent(addType)
                            Button(
                                onClick = { onAddNew(addType) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = addAccent),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(
                                    text = when (addType) {
                                        "CAP" -> "Add spending cap"
                                        "QUIT" -> "Add quit streak"
                                        else -> "Add savings goal"
                                    },
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = FocusColors.OnAccent,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(filteredEntries, key = { _, item -> "${item.type}_${item.id}" }) { _, item ->
                            AllItemCardRow(
                                entry = item,
                                onClick = { onOpenDetail(item) },
                                onTogglePin = { onTogglePin(item) },
                                onDeleteClick = { pendingDelete = item },
                            )
                        }
                        item {
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = FocusColors.Card,
            title = {
                Text(
                    text = "Delete \"${item.title}\"?",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = FocusColors.Text,
                )
            },
            text = {
                Text(
                    text = "This removes it from your library and any pinned widgets.",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                    ),
                    color = FocusColors.Muted,
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = FocusColors.Muted)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(item)
                        pendingDelete = null
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = FocusColors.Destructive,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun AllItemCardRow(
    entry: FocusBoardEntry,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glassSurfaceColor(FocusColors.Card),
        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .liquidGlass(RoundedCornerShape(20.dp), borderWidth = 0.75.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (entry.isPinned) {
                        Modifier.background(focusCardGradient(entry.accentColor))
                    } else Modifier,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FocusTypeIconTile(type = entry.type, tileSize = 40)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = entry.title,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = FocusColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (entry.isPinned) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(entry.accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Pinned",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = entry.accentColor,
                                )
                            }
                        }
                    }

                    Text(
                        text = entry.subtitle,
                        style = focusTabularStyle(12.5f, FontWeight.Normal),
                        color = FocusColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Pin / Unpin (40dp target, 30dp visible circle at 20% accent fill)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(entry.accentColor.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(
                                    if (entry.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                                ),
                                contentDescription = if (entry.isPinned) "Unpin ${entry.title}" else "Pin ${entry.title}",
                                tint = entry.accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Delete (40dp target)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDeleteClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${entry.title}",
                            tint = FocusColors.Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen "Edit board" overlay (pin, unpin, reorder, open All items).
 */
@Composable
fun EditBoardDialog(
    pinnedEntries: List<FocusBoardEntry>,
    libraryEntries: List<FocusBoardEntry>,
    onDismiss: () -> Unit,
    onTogglePin: (FocusBoardEntry) -> Unit,
    onReorderBoard: (fromType: String, fromId: String, toType: String, toId: String) -> Unit,
    onManageAllItems: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val fallbackStepPx = with(density) { 86.dp.toPx() }
    val itemSpacingPx = with(density) { 10.dp.toPx() }
    var measuredRowHeightPx by remember { mutableIntStateOf(0) }
    var displayedPinned by remember { mutableStateOf(pinnedEntries) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pinnedEntries, draggedKey) {
        if (draggedKey == null) {
            displayedPinned = pinnedEntries
        }
    }

    val isGlass = LocalLiquidGlassEnabled.current
    val dialogBackdropState = rememberLiquidBackdropSourceState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ProvideAuroraBackdrop(dialogBackdropState) {
            Box(Modifier.fillMaxSize()) {
                if (isGlass) {
                    LiquidAuroraBackdrop(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropSource(dialogBackdropState),
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { paneTitle = "Edit board" },
                    color = glassScreenBackground(FocusColors.Bg),
                ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                FocusSubScreenHeader(
                    title = "Edit board",
                    subtitle = "${pinnedEntries.size} / 3 on board",
                    onBack = onDismiss,
                    subtitleTrailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until 3) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (i < pinnedEntries.size) Modifier.background(FocusColors.Mint)
                                            else Modifier.border(1.dp, FocusColors.Muted, CircleShape),
                                        ),
                                )
                            }
                        }
                    },
                    trailingAction = {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Done",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = FocusColors.Mint,
                            )
                        }
                    },
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState(), enabled = draggedKey == null)
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(Modifier.height(8.dp))

                    // ON YOUR BOARD + Drag to reorder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ON YOUR BOARD",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.3.sp,
                            ),
                            color = FocusColors.Muted,
                        )
                        Text(
                            text = "Drag to reorder",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                            ),
                            color = FocusColors.Tertiary,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    if (displayedPinned.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = glassSurfaceColor(FocusColors.Card),
                            border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(RoundedCornerShape(20.dp), borderWidth = 0.75.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Nothing pinned yet · Tap Pin on an item below",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                    ),
                                    color = FocusColors.Muted,
                                )
                            }
                        }
                    } else {
                        val stepPx = if (measuredRowHeightPx > 0) {
                            measuredRowHeightPx.toFloat() + itemSpacingPx
                        } else {
                            fallbackStepPx
                        }
                        val latestStepPx by rememberUpdatedState(stepPx)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            displayedPinned.forEach { entry ->
                                val entryKey = "${entry.type}:${entry.id}"
                                key(entryKey) {
                                    val isDragging = draggedKey == entryKey
                                    val offsetY = if (isDragging && !reducedMotion) dragOffsetY.roundToInt() else 0

                                    EditBoardPinnedRow(
                                        entry = entry,
                                        isDragging = isDragging,
                                        modifier = Modifier
                                            .onSizeChanged { size ->
                                                if (size.height > 0 && measuredRowHeightPx == 0) {
                                                    measuredRowHeightPx = size.height
                                                }
                                            }
                                            .zIndex(if (isDragging) 1f else 0f)
                                            .offset { IntOffset(0, offsetY) },
                                        onUnpin = { onTogglePin(entry) },
                                        dragModifier = Modifier.pointerInput(entryKey) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggedKey = entryKey
                                                    dragOffsetY = 0f
                                                },
                                                onDragEnd = {
                                                    draggedKey = null
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    draggedKey = null
                                                    dragOffsetY = 0f
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount
                                                    val threshold = latestStepPx * 0.55f
                                                    val mutable = displayedPinned.toMutableList()
                                                    var curIdx = mutable.indexOfFirst { "${it.type}:${it.id}" == entryKey }
                                                    if (curIdx != -1) {
                                                        while (dragOffsetY > threshold && curIdx < mutable.lastIndex) {
                                                            val target = mutable[curIdx + 1]
                                                            mutable[curIdx] = target
                                                            mutable[curIdx + 1] = entry
                                                            displayedPinned = mutable.toList()
                                                            onReorderBoard(entry.type, entry.id, target.type, target.id)
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            dragOffsetY -= latestStepPx
                                                            curIdx++
                                                        }
                                                        while (dragOffsetY < -threshold && curIdx > 0) {
                                                            val target = mutable[curIdx - 1]
                                                            mutable[curIdx] = target
                                                            mutable[curIdx - 1] = entry
                                                            displayedPinned = mutable.toList()
                                                            onReorderBoard(entry.type, entry.id, target.type, target.id)
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            dragOffsetY += latestStepPx
                                                            curIdx--
                                                        }
                                                    }
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // LIBRARY header + count badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "LIBRARY",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.3.sp,
                            ),
                            color = FocusColors.Muted,
                        )
                        Box(
                            modifier = Modifier
                                .height(17.dp)
                                .defaultMinSize(minWidth = 17.dp)
                                .clip(CircleShape)
                                .background(FocusColors.CardElevated)
                                .padding(horizontal = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${libraryEntries.size}",
                                style = focusTabularStyle(10f, FontWeight.Bold),
                                color = FocusColors.Muted,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (libraryEntries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = glassSurfaceColor(FocusColors.Card),
                            border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(RoundedCornerShape(20.dp), borderWidth = 0.75.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "All your items are currently on the board.",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                    ),
                                    color = FocusColors.Muted,
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            libraryEntries.forEach { entry ->
                                EditBoardLibraryRow(
                                    entry = entry,
                                    onPin = { onTogglePin(entry) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // Footer: "Your board holds up to three." + "Manage all items ›"
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Your board holds up to three.",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                            ),
                            color = FocusColors.Tertiary,
                        )
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onManageAllItems)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Manage all items",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = FocusColors.Mint,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = FocusColors.Mint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
                }
            }
        }
    }
}

@Composable
private fun EditBoardPinnedRow(
    entry: FocusBoardEntry,
    isDragging: Boolean,
    onUnpin: () -> Unit,
    dragModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glassSurfaceColor(FocusColors.Card),
        border = if (isGlass && !isDragging) {
            null
        } else {
            BorderStroke(
                width = if (isDragging) 1.dp else 0.75.dp,
                color = if (isDragging) entry.accentColor else FocusColors.Border,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(20.dp), borderWidth = if (isDragging) 1.dp else 0.75.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(focusCardGradient(entry.accentColor)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FocusTypeIconTile(type = entry.type, tileSize = 40)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = entry.title,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = FocusColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.subtitle,
                        style = focusTabularStyle(12.5f, FontWeight.Normal),
                        color = FocusColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Unpin circle button (30dp inside 40dp touch target)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onUnpin),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(entry.accentColor.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                            contentDescription = "Unpin ${entry.title}",
                            tint = entry.accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // 6-dot drag handle (>=40dp touch target)
                Box(
                    modifier = dragModifier
                        .size(40.dp)
                        .semantics { contentDescription = "Reorder ${entry.title}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = null,
                        tint = FocusColors.Tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditBoardLibraryRow(
    entry: FocusBoardEntry,
    onPin: () -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glassSurfaceColor(FocusColors.Card),
        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(20.dp), borderWidth = 0.75.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FocusTypeIconTile(type = entry.type, tileSize = 40)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = entry.title,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = FocusColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.subtitle,
                    style = focusTabularStyle(12.5f, FontWeight.Normal),
                    color = FocusColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // "Pin" pill inside >=40dp touch target
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPin),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = entry.accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, entry.accentColor.copy(alpha = 0.65f)),
                    modifier = Modifier.height(32.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Pin",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = entry.accentColor,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen "Replace a slot" flow when board has 3 items pinned.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplaceSlotDialog(
    target: PinnedSwapTarget,
    currentPinnedItems: List<CurrentlyPinnedBoardItem>,
    onSwap: (CurrentlyPinnedBoardItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedId by remember(currentPinnedItems) {
        mutableStateOf(currentPinnedItems.firstOrNull()?.id)
    }
    val selectedItem = currentPinnedItems.firstOrNull { it.id == selectedId } ?: currentPinnedItems.firstOrNull()
    val targetAccent = focusTypeAccent(target.type)

    val isGlass = LocalLiquidGlassEnabled.current
    val dialogBackdropState = rememberLiquidBackdropSourceState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ProvideAuroraBackdrop(dialogBackdropState) {
            Box(Modifier.fillMaxSize()) {
                if (isGlass) {
                    LiquidAuroraBackdrop(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropSource(dialogBackdropState),
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { paneTitle = "Replace a slot" },
                    color = glassScreenBackground(FocusColors.Bg),
                ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                FocusSubScreenHeader(
                    title = "Replace a slot",
                    subtitle = "Board is full · choose one to swap out",
                    onBack = onDismiss,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(Modifier.height(6.dp))

                    // Dashed "PINNING" card
                    val dashColor = FocusColors.Muted.copy(alpha = 0.55f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .liquidGlass(RoundedCornerShape(20.dp), borderWidth = 0.75.dp)
                            .background(glassSurfaceColor(FocusColors.Card))
                            .drawBehind {
                                val strokePx = 1.dp.toPx()
                                val radiusPx = 20.dp.toPx()
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                                    style = Stroke(
                                        width = strokePx,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                    ),
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FocusTypeIconTile(type = target.type, tileSize = 40)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "PINNING",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp,
                                    ),
                                    color = targetAccent,
                                )
                                Text(
                                    text = target.title,
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = FocusColors.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (target.subtitle.isNotBlank()) {
                                    Text(
                                        text = target.subtitle,
                                        style = focusTabularStyle(12.5f, FontWeight.Normal),
                                        color = FocusColors.Muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Downward arrow circle divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(FocusColors.CardElevated)
                                .border(0.75.dp, FocusColors.Border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = FocusColors.Muted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = "TAKE ONE OFF THE BOARD",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.3.sp,
                        ),
                        color = FocusColors.Muted,
                    )

                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        currentPinnedItems.forEach { item ->
                            val isSelected = selectedItem?.id == item.id
                            val accent = focusTypeAccent(item.type)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = glassSurfaceColor(FocusColors.Card),
                                border = if (isGlass && !isSelected) {
                                    null
                                } else {
                                    BorderStroke(
                                        width = if (isSelected) 1.5.dp else 0.75.dp,
                                        color = if (isSelected) targetAccent else FocusColors.Border,
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .liquidGlass(
                                        RoundedCornerShape(20.dp),
                                        borderWidth = if (isSelected) 1.5.dp else 0.75.dp,
                                    )
                                    .clickable { selectedId = item.id },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(focusCardGradient(accent)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        FocusTypeIconTile(type = item.type, tileSize = 40)

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = TextStyle(
                                                    fontFamily = InterFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = FocusColors.Text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    style = focusTabularStyle(12.5f, FontWeight.Normal),
                                                    color = FocusColors.Muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        // Radio indicator
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.background(targetAccent)
                                                    } else {
                                                        Modifier.border(
                                                            width = 1.25.dp,
                                                            color = if (FocusColors.IsDark) Color(0xFF3E3E48) else FocusColors.Border,
                                                            shape = CircleShape,
                                                        )
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected to swap out",
                                                    tint = FocusColors.OnAccent,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // NEW BOARD live preview
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = glassSurfaceColor(FocusColors.Card),
                        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(18.dp), borderWidth = 0.75.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "NEW BOARD",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = FocusColors.Muted,
                            )

                            val previewItems = currentPinnedItems.map { item ->
                                if (selectedItem?.id == item.id) {
                                    targetAccent to target.title
                                } else {
                                    focusTypeAccent(item.type) to item.title
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                previewItems.forEach { (dotColor, title) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                        )
                                        Text(
                                            text = title,
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = FocusColors.Text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }

                // Bottom action bar: Cancel + Swap and pin (50dp pills)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusColors.CardElevated,
                            contentColor = FocusColors.Text,
                        ),
                        modifier = Modifier
                            .weight(0.38f)
                            .height(50.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }

                    Button(
                        onClick = { selectedItem?.let(onSwap) },
                        enabled = selectedItem != null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = targetAccent,
                            contentColor = FocusColors.OnAccent,
                        ),
                        modifier = Modifier
                            .weight(0.62f)
                            .height(50.dp),
                    ) {
                        Text(
                            text = "Swap and pin",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
        }
    }
    }
}

