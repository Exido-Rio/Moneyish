package com.aditya.moneyish.feature.control

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.LiquidGlassSheetSurface
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.delay

/**
 * 3 Floating Side Pills anchored to the right edge (inspired by Reference Images 2 & 4).
 * Shows pinned count badge + vertically rotated category label + pin icon.
 * On tap: expands into a slide-out paper note card attached to the pill (Image media_1795165133158_f5f8f9ae.jpg).
 */
data class PillItemEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val extraLabel: String = "",
    val isPinned: Boolean,
    val onTogglePin: () -> Unit,
    val onClick: () -> Unit,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
    val onMoveUp: (() -> Unit)? = null,
    val onMoveDown: (() -> Unit)? = null,
)

/**
 * 3 Floating Side Pills (Torn Note Preview on Click).
 * Shows ALL items belonging to the selected category, allowing individual
 * pin/unpin toggles and reordering, with + Add button at bottom.
 */
@Composable
fun ControlSidePills(
    selectedTab: String?,
    onSelectTab: (String?) -> Unit,
    goals: List<SavingsGoal>,
    caps: List<CategoryCap>,
    quitTrackers: List<QuitTracker>,
    currency: String,
    onAddGoal: () -> Unit,
    onAddCap: () -> Unit,
    onAddQuit: () -> Unit,
    onTogglePinGoal: (String) -> Unit,
    onTogglePinCap: (String) -> Unit,
    onTogglePinQuit: (String) -> Unit,
    onOpenGoalDetail: (SavingsGoal) -> Unit,
    onOpenCapDetail: (CategoryCap) -> Unit,
    onOpenQuitDetail: (QuitTracker) -> Unit,
    onScrollToSection: (String) -> Unit,
    modifier: Modifier = Modifier,
    onReorderGoal: ((fromId: String, toId: String) -> Unit)? = null,
    onReorderCap: ((fromId: String, toId: String) -> Unit)? = null,
    onReorderQuit: ((fromId: String, toId: String) -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current

    val goalsCount = goals.size
    val capsCount = caps.size
    val quitCount = quitTrackers.size

    val sortedGoals = remember(goals) { goals.sortedWith(compareByDescending<SavingsGoal> { it.isPinned }) }
    val sortedCaps = remember(caps) { caps.sortedWith(compareByDescending<CategoryCap> { it.isPinned }) }
    val sortedQuit = remember(quitTrackers) { quitTrackers.sortedWith(compareByDescending<QuitTracker> { it.isPinned }) }

    val goalEntries = sortedGoals.mapIndexed { idx, goal ->
        PillItemEntry(
            id = goal.id,
            title = goal.name,
            subtitle = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
            isPinned = goal.isPinned,
            onTogglePin = { onTogglePinGoal(goal.id) },
            onClick = { onOpenGoalDetail(goal) },
            canMoveUp = idx > 0,
            canMoveDown = idx < sortedGoals.lastIndex,
            onMoveUp = if (idx > 0) { { onReorderGoal?.invoke(goal.id, sortedGoals[idx - 1].id) } } else null,
            onMoveDown = if (idx < sortedGoals.lastIndex) { { onReorderGoal?.invoke(goal.id, sortedGoals[idx + 1].id) } } else null,
        )
    }

    val capEntries = sortedCaps.mapIndexed { idx, cap ->
        PillItemEntry(
            id = cap.id,
            title = "${cap.categoryName} Cap",
            subtitle = "${Money.formatMinorWhole(cap.spentMinor, currency)} / ${Money.formatMinorWhole(cap.limitMinor, currency)}",
            isPinned = cap.isPinned,
            onTogglePin = { onTogglePinCap(cap.id) },
            onClick = { onOpenCapDetail(cap) },
            canMoveUp = idx > 0,
            canMoveDown = idx < sortedCaps.lastIndex,
            onMoveUp = if (idx > 0) { { onReorderCap?.invoke(cap.id, sortedCaps[idx - 1].id) } } else null,
            onMoveDown = if (idx < sortedCaps.lastIndex) { { onReorderCap?.invoke(cap.id, sortedCaps[idx + 1].id) } } else null,
        )
    }

    val quitEntries = sortedQuit.mapIndexed { idx, quit ->
        val daysClean = quit.daysClean
        val streakText = if (daysClean == 1) "1 day clean" else "$daysClean days clean"
        PillItemEntry(
            id = quit.id,
            title = quit.title,
            subtitle = "${Money.formatMinorWhole(quit.savedAmountMinor, currency)} saved",
            extraLabel = streakText,
            isPinned = quit.isPinned,
            onTogglePin = { onTogglePinQuit(quit.id) },
            onClick = { onOpenQuitDetail(quit) },
            canMoveUp = idx > 0,
            canMoveDown = idx < sortedQuit.lastIndex,
            onMoveUp = if (idx > 0) { { onReorderQuit?.invoke(quit.id, sortedQuit[idx - 1].id) } } else null,
            onMoveDown = if (idx < sortedQuit.lastIndex) { { onReorderQuit?.invoke(quit.id, sortedQuit[idx + 1].id) } } else null,
        )
    }

    val peekOffset = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(400)
        peekOffset.animateTo(-36f, animationSpec = tween(400, easing = FastOutSlowInEasing))
        delay(650)
        peekOffset.animateTo(0f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f))
    }

    Column(
        modifier = modifier
            .offset(x = peekOffset.value.dp)
            .padding(end = 0.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.End,
    ) {
        // 1. GOALS
        if (selectedTab == "GOALS") {
            PillExpandedNoteCard(
                typeName = "GOALS",
                count = goalsCount,
                items = goalEntries,
                addActionLabel = "Add goal",
                baseColor = if (isDark) Color(0xFFA78BFA) else colors.accent,
                onAddClick = onAddGoal,
                onClose = { onSelectTab(null) },
            )
        } else {
            SidePillItem(
                label = "GOALS",
                count = goalsCount,
                backgroundColor = if (isDark) Color(0xFF201B30) else Color(0xFFEDE9FE),
                borderColor = if (isDark) Color(0xFF322B48) else Color(0xFFDDD6FE),
                accentColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectTab(if (selectedTab == "GOALS") null else "GOALS")
                    onScrollToSection("GOALS")
                },
            )
        }

        // 2. CAPS
        if (selectedTab == "CAPS") {
            PillExpandedNoteCard(
                typeName = "CAPS",
                count = capsCount,
                items = capEntries,
                addActionLabel = "Add cap",
                baseColor = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706),
                onAddClick = onAddCap,
                onClose = { onSelectTab(null) },
            )
        } else {
            SidePillItem(
                label = "CAPS",
                count = capsCount,
                backgroundColor = if (isDark) Color(0xFF261C12) else Color(0xFFFEF3C7),
                borderColor = if (isDark) Color(0xFF3D2B1B) else Color(0xFFFDE68A),
                accentColor = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectTab(if (selectedTab == "CAPS") null else "CAPS")
                    onScrollToSection("CAPS")
                },
            )
        }

        // 3. QUIT STREAKS
        if (selectedTab == "QUIT") {
            PillExpandedNoteCard(
                typeName = "QUIT STREAKS",
                count = quitCount,
                items = quitEntries,
                addActionLabel = "Add quit streak",
                baseColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
                onAddClick = onAddQuit,
                onClose = { onSelectTab(null) },
            )
        } else {
            SidePillItem(
                label = "QUIT STREAKS",
                count = quitCount,
                backgroundColor = if (isDark) Color(0xFF12241E) else Color(0xFFD1FAE5),
                borderColor = if (isDark) Color(0xFF1C3B31) else Color(0xFFA7F3D0),
                accentColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectTab(if (selectedTab == "QUIT") null else "QUIT")
                    onScrollToSection("QUIT")
                },
            )
        }
    }
}

@Composable
fun PillExpandedNoteCard(
    typeName: String,
    count: Int,
    items: List<PillItemEntry>,
    addActionLabel: String,
    baseColor: Color,
    onAddClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    val bg = if (isDark) {
        when (typeName) {
            "GOALS" -> Color(0xFF161320)
            "CAPS" -> Color(0xFF1E1710)
            else -> Color(0xFF0F1B17)
        }
    } else colors.surface

    val border = if (isDark) {
        when (typeName) {
            "GOALS" -> Color(0xFF28233A)
            "CAPS" -> Color(0xFF332415)
            else -> Color(0xFF193229)
        }
    } else colors.surfaceHigh

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 8.dp,
        modifier = modifier
            .width(295.dp)
            .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
        ) {
            // Left vertical ticket stub (clicking it collapses the card)
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .clickable(onClick = onClose)
                    .padding(vertical = 12.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = baseColor.copy(alpha = 0.20f),
                    modifier = Modifier.size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = baseColor,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(75.dp)
                        .width(34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = typeName,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (typeName.length > 6) 9.sp else 10.sp,
                            letterSpacing = 0.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = baseColor,
                        modifier = Modifier
                            .wrapContentSize(unbounded = true)
                            .graphicsLayer {
                                rotationZ = -90f
                            },
                    )
                }
            }

            // Right note body
            if (items.isEmpty()) {
                // A single quiet row, "No caps yet · Add cap", opening the existing add flow
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAddClick)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = baseColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = when (typeName) {
                            "GOALS" -> "No goals yet · Add goal"
                            "CAPS" -> "No caps yet · Add cap"
                            else -> "No quit streaks yet · Add quit streak"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                }
            } else {
                // Items exist: Show all items with progress, reordering, pin/unpin toggles
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 14.dp)
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Header indicating full list affordance (e.g. "All caps · 2")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = when (typeName) {
                                "GOALS" -> "All goals · $count"
                                "CAPS" -> "All caps · $count"
                                else -> "All quit streaks · $count"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7E7C8B),
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onAddClick)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = baseColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = addActionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = baseColor,
                            )
                        }
                    }

                    items.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = border,
                                thickness = 0.8.dp,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Row 1: Clickable title + Subtitle/Amount
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = item.onClick),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = baseColor,
                                )
                            }

                            // Row 2: Reorder buttons, streak / extra label, and Pin toggle button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f, fill = false),
                                ) {
                                    if (items.size > 1) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (item.canMoveUp) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.08f))
                                                        .clickable { item.onMoveUp?.invoke() },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = "Move Up",
                                                        tint = baseColor,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }

                                            if (item.canMoveDown) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.08f))
                                                        .clickable { item.onMoveDown?.invoke() },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = "Move Down",
                                                        tint = baseColor,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (item.extraLabel.isNotBlank()) {
                                        Text(
                                            text = item.extraLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF7E7C8B),
                                        )
                                    }
                                }

                                // Pin toggle button for THIS specific item: 44x44dp touch target
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { item.onTogglePin() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (item.isPinned) baseColor.copy(alpha = 0.20f) else Color.Transparent)
                                            .border(
                                                width = if (!item.isPinned) 1.dp else 0.dp,
                                                color = if (!item.isPinned) Color(0xFF4A4458) else Color.Transparent,
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = if (item.isPinned) "Unpin ${item.title}" else "Pin ${item.title}",
                                            tint = if (item.isPinned) baseColor else Color(0xFF7E7C8B),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SidePillItem(
    label: String,
    count: Int,
    backgroundColor: Color,
    borderColor: Color = backgroundColor,
    accentColor: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier
            .width(42.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Interactive affordance chevron pointing left
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Open $label drawer",
                tint = accentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )

            // Count circle
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accentColor,
                )
            }

            // Vertically rotated label without clipping
            Box(
                modifier = Modifier
                    .height(75.dp)
                    .width(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (label.length > 6) 9.sp else 10.sp,
                        letterSpacing = if (label.length > 6) 0.5.sp else 1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accentColor,
                    modifier = Modifier
                        .wrapContentSize(unbounded = true)
                        .graphicsLayer {
                            rotationZ = -90f
                        },
                )
            }

            // Pin indicator icon if pinned
            if (count > 0) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pinned",
                    tint = accentColor,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/**
 * Shared scaffold for Focus pinned/detail sheets adapting seamlessly to Dark, Light, and Liquid Glass.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusDetailSheetScaffold(
    accentColor: Color,
    tagLabel: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(FocusPalette, Boolean, Boolean) -> Unit,
) {
    val palette = FocusColors.palette()
    val isDark = FocusColors.IsDark
    val isGlass = LocalLiquidGlassEnabled.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LiquidGlassSheetSurface(
            accentColor = accentColor,
            solidBackground = palette.card,
            solidBorderColor = palette.border,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 4.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = tagLabel,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = accentColor,
                    )

                    val closeBg = when {
                        isGlass && isDark -> Color.White.copy(alpha = 0.11f)
                        isGlass && !isDark -> Color(0xFF1C1C1E).copy(alpha = 0.08f)
                        isDark -> Color(0xFF26262F)
                        else -> Color(0xFFE9E9F0)
                    }
                    val closeBorder = when {
                        isGlass && isDark -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
                        isGlass && !isDark -> BorderStroke(0.75.dp, Color.Black.copy(alpha = 0.08f))
                        else -> null
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = closeBg,
                            border = closeBorder,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = palette.text,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                content(palette, isDark, isGlass)
            }
        }
    }
}

/**
 * 1. Savings Goal Detail Bottom Sheet:
 * - Uppercase "SAVINGS GOAL" header + close button + soft violet top glow
 * - Large saved figure + non-overlapping target amount & percentage
 * - Capsule progress bar with 25% / 50% / 75% tick marks and centered midpoint label
 * - Next stop distance & ETA
 * - 4 quick contribution pills (+₹100, +₹500, +₹1,000, +₹2,500) + primary "+ Add money" button
 */
@Composable
fun GoalDetailBottomSheet(
    goal: SavingsGoal,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAddMoney: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var showCustomAddDialog by remember { mutableStateOf(false) }

    val progressFraction = if (goal.targetAmountMinor > 0L) {
        (goal.savedAmountMinor.toFloat() / goal.targetAmountMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isGoalReached = goal.isGoalReached
    val awayMinor = goal.awayFromNextStopMinor
    val midpointMinor = goal.targetAmountMinor / 2L
    val livePaceMinor = remember(
        goal.id,
        goal.savedAmountMinor,
        goal.targetAmountMinor,
        goal.monthlyPaceMinor,
        goal.targetDateMonthYear,
    ) { goal.liveMonthlyPaceMinor() }

    val stopEtaText = remember(livePaceMinor, awayMinor, goal.targetDateMonthYear, isGoalReached, currency) {
        when {
            isGoalReached -> "Target reached — congrats!"
            livePaceMinor > 0L && awayMinor > 0L -> {
                val months = ceil(awayMinor.toDouble() / livePaceMinor.toDouble()).toLong().coerceAtLeast(1L)
                val etaLabel = LocalDate.now().plusMonths(months)
                    .format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
                "At ${Money.formatMinorWhole(livePaceMinor, currency)} a month, about $etaLabel"
            }
            goal.targetDateMonthYear.isNotBlank() -> "Target ${goal.targetDateMonthYear}"
            else -> null
        }
    }

    val goalPalette = FocusColors.palette()
    val goalAccent = goalPalette.violet

    FocusDetailSheetScaffold(
        accentColor = goalAccent,
        tagLabel = "SAVINGS GOAL",
        onDismiss = onDismiss,
    ) { palette, isDark, isGlass ->
        // Title & Pace Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = goal.name,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.text,
            )

            val subParts = buildList {
                if (isGoalReached) {
                    add("Target reached")
                } else {
                    if (goal.targetDateMonthYear.isNotBlank()) add("Target ${goal.targetDateMonthYear}")
                    if (livePaceMinor > 0L) add("≈ ${Money.formatMinorWhole(livePaceMinor, currency)} a month")
                }
            }
            if (subParts.isNotEmpty()) {
                Text(
                    text = subParts.joinToString(" · "),
                    style = focusTabularStyle(14f, FontWeight.Normal),
                    color = if (isGoalReached) goalAccent else palette.muted,
                )
            }
        }

        // Saved Hero Row: weight + padding keeps target and percentage from colliding
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = Money.formatMinorWhole(goal.savedAmountMinor, currency),
                    style = focusTabularStyle(32f, FontWeight.Bold),
                    color = palette.text,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                    style = focusTabularStyle(14.5f, FontWeight.Normal),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            Text(
                text = "${goal.progressPercent}%",
                style = focusTabularStyle(20f, FontWeight.Bold),
                color = goalAccent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }

        // Progress Bar + Quarter Milestone Ticks (25%, 50%, 75%) & Midpoint Label
        val trackColor = if (isGlass) palette.text.copy(alpha = if (isDark) 0.13f else 0.10f) else palette.track
        val barStart = if (isDark) Color(0xFF8B6CF6) else Color(0xFF6D28D9)
        val barEnd = if (isDark) Color(0xFFC4B5FD) else Color(0xFF8B5CF6)

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                if (progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(barStart, barEnd))),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val subtleTick = if (isGlass) palette.muted.copy(alpha = 0.45f) else palette.tertiary.copy(alpha = 0.7f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            ) {
                listOf(0.25f to false, 0.50f to true, 0.75f to false).forEach { (frac, isCenter) ->
                    val x = size.width * frac
                    val h = if (isCenter) 9.dp.toPx() else 6.dp.toPx()
                    drawLine(
                        color = if (isCenter) goalAccent else subtleTick,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = if (isCenter) 1.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Text(
                text = Money.formatMinorWhole(midpointMinor, currency),
                style = focusTabularStyle(11.5f, FontWeight.SemiBold),
                color = goalAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            )
        }

        // Next Stop Info
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = if (isGoalReached) {
                    "Goal reached!"
                } else {
                    "${Money.formatMinorWhole(awayMinor, currency)} to your next stop"
                },
                style = focusTabularStyle(15.5f, FontWeight.SemiBold),
                color = if (isGoalReached) palette.mint else palette.text,
            )
            if (stopEtaText != null) {
                Text(
                    text = stopEtaText,
                    style = focusTabularStyle(13f, FontWeight.Normal),
                    color = palette.muted,
                )
            }
        }

        // 4 Quick Deposit Pill Chips (+₹100, +₹500, +₹1,000, +₹2,500)
        val chipBg = if (isDark) Color(0xFF1C1B24) else Color(0xFFF3F2FA)
        val chipBorder = if (isDark) Color(0xFF2D2B38) else Color(0xFFDED9F2)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(100_00L, 500_00L, 1000_00L, 2500_00L).forEach { amount ->
                val chipLabel = "+${Money.formatMinorWhole(amount, currency)}"
                Surface(
                    shape = CircleShape,
                    color = glassSurfaceColor(chipBg),
                    border = if (isGlass) null else BorderStroke(0.75.dp, chipBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            borderWidth = 0.75.dp,
                            tintOverride = goalAccent.copy(alpha = if (isDark) 0.14f else 0.10f),
                            includeDepthShadow = false,
                        )
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddMoney(amount)
                        },
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = chipLabel,
                            style = focusTabularStyle(12.5f, FontWeight.SemiBold),
                            color = palette.text,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // Primary Full-Width CTA Pill Button: + Add money
        val ctaBg = if (isDark) Color(0xFFC4AFFF) else Color(0xFF7C3AED)
        val ctaContent = if (isDark) Color(0xFF12101A) else Color.White

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showCustomAddDialog = true
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = ctaBg,
                contentColor = ctaContent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = ctaContent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Add money",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = ctaContent,
            )
        }
    }

    if (showCustomAddDialog) {
        GoalCustomContributionDialog(
            goalName = goal.name,
            currency = currency,
            accentColor = goalAccent,
            savedMinor = goal.savedAmountMinor,
            targetMinor = goal.targetAmountMinor,
            onDismiss = { showCustomAddDialog = false },
            onConfirm = { amountMinor ->
                showCustomAddDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onAddMoney(amountMinor)
            },
        )
    }
}

@Composable
private fun GoalCustomContributionDialog(
    goalName: String,
    currency: String,
    accentColor: Color,
    savedMinor: Long,
    targetMinor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val palette = FocusColors.palette()
    val isDark = FocusColors.IsDark
    val haptic = LocalHapticFeedback.current
    var input by remember { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val maxDecimals = remember(currency) { Money.defaultFractionDigits(currency) }
    val currSym = remember(currency) { Money.currencySymbol(currency) }
    val parsedMinor = remember(input, currency) { Money.parseToMinor(input, currency) }
    val canSubmit = parsedMinor != null && parsedMinor > 0L
    val remainingMinor = (targetMinor - savedMinor).coerceAtLeast(0L)

    val ctaBg = if (isDark) Color(0xFFC4AFFF) else Color(0xFF7C3AED)
    val ctaContent = if (isDark) Color(0xFF12101A) else Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = liquidGlassSheetContainerColor(palette.card),
            border = BorderStroke(0.75.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header with close circle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Add to $goalName",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (remainingMinor > 0L) {
                                "${Money.formatMinorWhole(remainingMinor, currency)} left to target"
                            } else {
                                "Boost your savings goal"
                            },
                            style = focusTabularStyle(13f, FontWeight.Normal),
                            color = palette.muted,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.cardElevated)
                            .border(0.75.dp, palette.border, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.muted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Clean Apple-style rounded amount box
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardElevated,
                        border = BorderStroke(
                            width = if (isFocused || canSubmit) 1.5.dp else 1.dp,
                            color = if (isFocused || canSubmit) accentColor else palette.border,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = currSym,
                                style = focusTabularStyle(24f, FontWeight.Bold),
                                color = if (canSubmit) accentColor else palette.muted,
                            )

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "0",
                                        style = focusTabularStyle(26f, FontWeight.Bold),
                                        color = palette.tertiary,
                                    )
                                }
                                BasicTextField(
                                    value = input,
                                    onValueChange = { raw ->
                                        Money.sanitizeAmountInput(raw, currency)?.let { input = it }
                                    },
                                    singleLine = true,
                                    textStyle = focusTabularStyle(26f, FontWeight.Bold).copy(color = palette.text),
                                    cursorBrush = SolidColor(accentColor),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (maxDecimals > 0) KeyboardType.Decimal else KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (parsedMinor != null && parsedMinor > 0L) onConfirm(parsedMinor)
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { isFocused = it.isFocused },
                                )
                            }

                            if (input.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.border.copy(alpha = 0.7f))
                                        .clickable { input = "" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear amount",
                                        tint = palette.muted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Live goal total preview
                    if (canSubmit && targetMinor > 0L) {
                        val newSaved = savedMinor + parsedMinor!!
                        val newPct = ((newSaved.toDouble() / targetMinor.toDouble()) * 100.0)
                            .roundToInt()
                            .coerceAtLeast(0)
                        val previewText = if (newSaved >= targetMinor) {
                            "Reaches target · ${Money.formatMinorWhole(newSaved, currency)} ($newPct%)"
                        } else {
                            "New total: ${Money.formatMinorWhole(newSaved, currency)} ($newPct%)"
                        }
                        Text(
                            text = previewText,
                            style = focusTabularStyle(12f, FontWeight.Medium),
                            color = if (newSaved >= targetMinor) palette.mint else accentColor,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                // Quick-fill chips that populate/increment the box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(100_00L, 500_00L, 1000_00L).forEach { chipMinor ->
                        Surface(
                            shape = CircleShape,
                            color = palette.cardElevated,
                            border = BorderStroke(0.75.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val nextMinor = (parsedMinor ?: 0L) + chipMinor
                                    input = Money.formatDecimal(nextMinor, currency)
                                },
                        ) {
                            Text(
                                text = "+${Money.formatMinorWhole(chipMinor, currency)}",
                                style = focusTabularStyle(12f, FontWeight.SemiBold),
                                color = palette.text,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                            )
                        }
                    }

                    if (remainingMinor > 0L) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                            border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    input = Money.formatDecimal(remainingMinor, currency)
                                },
                        ) {
                            Text(
                                text = "Remaining",
                                style = focusTabularStyle(12f, FontWeight.SemiBold),
                                color = accentColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }

                // Pill action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.cardElevated,
                        border = BorderStroke(0.75.dp, palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancel",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.muted,
                            )
                        }
                    }

                    Button(
                        enabled = canSubmit,
                        onClick = {
                            if (canSubmit) onConfirm(parsedMinor!!)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaBg,
                            contentColor = ctaContent,
                            disabledContainerColor = palette.cardElevated,
                            disabledContentColor = palette.tertiary,
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (canSubmit) {
                                "Add ${Money.formatMinorCompact(parsedMinor!!, currency)}"
                            } else {
                                "Add"
                            },
                            style = focusTabularStyle(14.5f, FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Spending Cap Detail Bottom Sheet:
 * - Uppercase "SPENDING CAP" header + close button + warm amber top glow
 * - Hero remaining / over amount with "% used" aligned cleanly
 * - Capsule limit meter with spent/limit caption row
 * - Two-column footer separated by vertical hairline: Days left | Daily allowance
 */
@Composable
fun CapDetailBottomSheet(
    cap: CategoryCap,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val remainingMinor = maxOf(0L, cap.limitMinor - cap.spentMinor)
    val isOver = cap.spentMinor > cap.limitMinor
    val overMinor = (cap.spentMinor - cap.limitMinor).coerceAtLeast(0L)
    val fraction = if (cap.limitMinor > 0L) (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f) else 0f
    val percentUsed = if (cap.limitMinor > 0L) ((cap.spentMinor.toDouble() / cap.limitMinor.toDouble()) * 100.0).roundToInt() else 0

    val today = remember { LocalDate.now() }
    val daysLeft = (today.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
    val dailyAllowanceMinor = if (isOver) {
        0L
    } else {
        (remainingMinor.toDouble() / daysLeft.toDouble()).roundToLong().coerceAtLeast(0L)
    }

    val capPalette = FocusColors.palette()
    val stateAccent = if (isOver) capPalette.destructive else capPalette.amber

    FocusDetailSheetScaffold(
        accentColor = stateAccent,
        tagLabel = "SPENDING CAP",
        onDismiss = onDismiss,
    ) { palette, isDark, isGlass ->
        // Title & Monthly Limit Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${cap.categoryName} Cap",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.text,
            )
            Text(
                text = "No more than ${Money.formatMinorWhole(cap.limitMinor, currency)} a month",
                style = focusTabularStyle(14f, FontWeight.Normal),
                color = palette.muted,
            )
        }

        // Remaining / Over Hero + "% used"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = Money.formatMinorWhole(if (isOver) overMinor else remainingMinor, currency),
                    style = focusTabularStyle(34f, FontWeight.Bold),
                    color = if (isOver) palette.destructive else palette.text,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (isOver) "over" else "left",
                    style = focusTabularStyle(15f, FontWeight.Medium),
                    color = if (isOver) palette.destructive.copy(alpha = 0.85f) else palette.muted,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }

            Text(
                text = "$percentUsed% used",
                style = focusTabularStyle(14.5f, FontWeight.SemiBold),
                color = stateAccent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        // Capsule Limit Meter + Spent / Limit Labels
        val trackColor = if (isGlass) palette.text.copy(alpha = if (isDark) 0.13f else 0.10f) else palette.track
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(stateAccent),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${Money.formatMinorWhole(cap.spentMinor, currency)} spent",
                    style = focusTabularStyle(12.5f, FontWeight.Normal),
                    color = palette.muted,
                )
                Text(
                    text = "${Money.formatMinorWhole(cap.limitMinor, currency)} limit",
                    style = focusTabularStyle(12.5f, FontWeight.Normal),
                    color = palette.muted,
                )
            }
        }

        val dividerColor = if (isGlass) palette.text.copy(alpha = if (isDark) 0.10f else 0.08f) else palette.hairline
        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

        // Two-Column Footer: Days left | Daily allowance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Days left",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.5.sp),
                    color = palette.muted,
                )
                Text(
                    text = "$daysLeft ${if (daysLeft == 1) "day" else "days"}",
                    style = focusTabularStyle(18f, FontWeight.Bold),
                    color = palette.text,
                )
            }

            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
                    .background(dividerColor),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Daily allowance",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.5.sp),
                    color = palette.muted,
                )
                Text(
                    text = if (isOver) Money.formatMinorWhole(0L, currency) else Money.formatMinorCompact(dailyAllowanceMinor, currency),
                    style = focusTabularStyle(18f, FontWeight.Bold),
                    color = if (isOver) palette.destructive else palette.mint,
                )
            }
        }
    }
}

/**
 * 3. Quit Streak Detail Bottom Sheet:
 * - Uppercase "QUIT STREAK" header + close button + emerald top glow
 * - Large clean days count on left & "kept so far" total on right
 * - 7 segmented milestone bars with dynamic next 7-day milestone caption
 * - Pocket impact copy + centered coral "↻ Reset streak" action
 */
@Composable
fun QuitDetailBottomSheet(
    tracker: QuitTracker,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onResetStreak: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val monthlyAvoidedMinor = tracker.dailyCostMinor * 30L
    val daysClean = tracker.daysClean

    val startDateFormatted = remember(tracker.startDateMillis) {
        Instant.ofEpochMilli(tracker.startDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
    }

    val isMilestoneHit = daysClean > 0 && daysClean % 7 == 0
    val litSegments = when {
        daysClean <= 0 -> 0
        isMilestoneHit -> 7
        else -> daysClean % 7
    }
    val milestoneCaption = if (isMilestoneHit) {
        "$daysClean-day milestone reached! Next: ${daysClean + 7} days"
    } else {
        val nextTarget = ((daysClean / 7) + 1) * 7
        val remainingDays = (nextTarget - daysClean).coerceAtLeast(1)
        val dayWord = if (remainingDays == 1) "day" else "days"
        "$remainingDays more $dayWord to your $nextTarget-day milestone"
    }

    val quitPalette = FocusColors.palette()
    val quitAccent = quitPalette.mint

    FocusDetailSheetScaffold(
        accentColor = quitAccent,
        tagLabel = "QUIT STREAK",
        onDismiss = onDismiss,
    ) { palette, isDark, isGlass ->
        // Title & Start/Daily Cost Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tracker.title,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.text,
            )
            Text(
                text = "Since $startDateFormatted · ${Money.formatMinorWhole(tracker.dailyCostMinor, currency)} a day",
                style = focusTabularStyle(14f, FontWeight.Normal),
                color = palette.muted,
            )
        }

        // Dual Stats: Clean Days Left | Money Kept Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "$daysClean",
                    style = focusTabularStyle(44f, FontWeight.Bold),
                    color = quitAccent,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (daysClean == 1) "day clean" else "days clean",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 15.sp),
                    color = palette.muted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Money.formatMinorWhole(tracker.savedAmountMinor, currency),
                    style = focusTabularStyle(22f, FontWeight.Bold),
                    color = palette.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "kept so far",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 13.sp),
                    color = palette.muted,
                )
            }
        }

        // 7-Segment Capsule Bar + Milestone Caption
        val trackColor = if (isGlass) palette.text.copy(alpha = if (isDark) 0.13f else 0.10f) else palette.track
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (i in 1..7) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (i <= litSegments) quitAccent else trackColor),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = milestoneCaption,
                style = focusTabularStyle(13f, FontWeight.Normal),
                color = palette.muted,
            )
        }

        // Savings Impact Statement
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "You'd have spent ${Money.formatMinorWhole(tracker.savedAmountMinor, currency)} on ${tracker.title} by now.",
                style = focusTabularStyle(14.5f, FontWeight.SemiBold),
                color = palette.text,
            )
            Text(
                text = "That's ${Money.formatMinorWhole(monthlyAvoidedMinor, currency)} more each month in your pocket.",
                style = focusTabularStyle(13.5f, FontWeight.Normal),
                color = palette.muted,
            )
        }

        // Centered Reset Streak Action
        val resetColor = if (isDark) Color(0xFFE56A54) else palette.destructive
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetStreak()
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = resetColor,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = "Reset streak",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = resetColor,
                )
            }
        }
    }
}

/**
 * 4. Financial Habit Detail Bottom Sheet (matching Focus sheet chrome across Dark/Light/Liquid Glass).
 */
@Composable
fun HabitDetailBottomSheet(
    habit: FinancialHabit,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleToday: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isDoneToday = habit.isCompletedToday()
    val habitPalette = FocusColors.palette()
    val habitAccent = habitPalette.habitGold

    FocusDetailSheetScaffold(
        accentColor = habitAccent,
        tagLabel = "FINANCIAL HABIT",
        onDismiss = onDismiss,
    ) { palette, isDark, isGlass ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = habit.title,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.text,
            )
            Text(
                text = if (habit.targetPillAmountMinor > 0L) {
                    "Daily target: ${Money.formatMinorWhole(habit.targetPillAmountMinor, currency)}"
                } else {
                    "Zero spend daily discipline"
                },
                style = focusTabularStyle(14f, FontWeight.Normal),
                color = palette.muted,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${habit.streakDays}",
                    style = focusTabularStyle(42f, FontWeight.Bold),
                    color = habitAccent,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (habit.streakDays == 1) "day streak" else "days streak",
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 15.sp),
                    color = palette.muted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Text(
                text = if (isDoneToday) "Done today" else "Pending today",
                style = focusTabularStyle(13.5f, FontWeight.SemiBold),
                color = if (isDoneToday) palette.mint else palette.muted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        // 7-day capsule strip
        val trackColor = if (isGlass) palette.text.copy(alpha = if (isDark) 0.13f else 0.10f) else palette.track
        val days = listOf("M", "T", "W", "T", "F", "S", "S")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            days.forEachIndexed { idx, day ->
                val isCompleted = isDoneToday && idx == 6
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (isCompleted) habitAccent else trackColor),
                    )
                    Text(
                        text = day,
                        style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp),
                        color = if (isCompleted) habitAccent else palette.muted,
                    )
                }
            }
        }

        val ctaBg = if (isDoneToday) palette.mint else habitAccent
        val ctaContent = if (isDark) Color(0xFF101014) else Color.White
        val ctaLabel = when {
            isDoneToday -> "Completed for today"
            habit.targetPillAmountMinor > 0L -> "Log ${Money.formatMinorWhole(habit.targetPillAmountMinor, currency)} saved today"
            else -> "Mark Zero Spend today"
        }

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleToday()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = ctaBg, contentColor = ctaContent),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = if (isDoneToday) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = null,
                tint = ctaContent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = ctaLabel,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = ctaContent,
            )
        }
    }
}

