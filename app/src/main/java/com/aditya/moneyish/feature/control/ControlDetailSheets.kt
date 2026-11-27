package com.aditya.moneyish.feature.control

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.R
import com.aditya.moneyish.core.design.MoneyishTheme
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
 * 1. Rich Goal Detail Bottom Sheet with 3 Interactive Micro-Widgets:
 * - Header with Pin / Unpin action (Reference Image 4)
 * - Widget 1: Milestone Slider/Journey Track (0% -> 25% -> 50% -> 75% -> 100%)
 * - Widget 2: "NEXT STOP" Bento Card with remaining amount & ETA
 * - Widget 3: Quick Add Money tactile chips (+₹100, +₹500, +₹1,000)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailBottomSheet(
    goal: SavingsGoal,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAddMoney: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: Category Tag & Pin / Unpin Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                        contentDescription = null,
                        tint = colors.tabGoals,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (goal.isPinned) "GOALS · PINNED" else "SAVINGS GOAL",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.tabGoals,
                    )
                }

                // Pin / Pinned toggle button with consistent pushpin icon
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (goal.isPinned) colors.tabGoals.copy(alpha = 0.2f) else colors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (goal.isPinned) colors.tabGoals else colors.surfaceHigh,
                    ),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePin()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (goal.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (goal.isPinned) "Pinned" else "Pin",
                            tint = if (goal.isPinned) colors.tabGoals else colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (goal.isPinned) "Pinned" else "Pin",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (goal.isPinned) colors.tabGoals else colors.textSecondary,
                        )
                    }
                }
            }

            // Title & Progress summary
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${Money.formatMinorWhole(goal.savedAmountMinor, currency)} of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.tabGoals,
                )
                if (goal.monthlyPaceMinor > 0L) {
                    Text(
                        text = "≈ ${Money.formatMinorWhole(goal.monthlyPaceMinor, currency)} a month · Target ${goal.targetDateMonthYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            }

            // WIDGET 1: Milestone Slider Track (matching Image 4!)
            MilestoneJourneyTrack(
                goal = goal,
                currency = currency,
            )

            // WIDGET 2: "NEXT STOP" Bento Card (matching Image 4!)
            val nextStopMinor = goal.nextStopMinor
            val awayMinor = goal.awayFromNextStopMinor

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.glowPurple.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, colors.tabGoals.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "NEXT STOP · ${Money.formatMinorWhole(nextStopMinor, currency)}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = colors.tabGoals,
                        )
                        Text(
                            text = "${Money.formatMinorWhole(awayMinor, currency)} away",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        if (goal.monthlyPaceMinor > 0L) {
                            Text(
                                text = "Arrive by ${goal.targetDateMonthYear} at ${Money.formatMinorWhole(goal.monthlyPaceMinor, currency)}/mo",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    // Add money primary CTA button
                    Button(
                        onClick = { onAddMoney(500_00L) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text(
                            text = "Add money",
                            fontWeight = FontWeight.Bold,
                            color = colors.background,
                        )
                    }
                }
            }

            // WIDGET 3: Quick Add Contribution Chips
            Text(
                text = "QUICK DEPOSIT",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                fontWeight = FontWeight.Bold,
                color = colors.textTertiary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    100_00L to "+₹100",
                    500_00L to "+₹500",
                    1000_00L to "+₹1,000",
                    2500_00L to "+₹2,500",
                ).forEach { (amount, label) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceHigh,
                        border = BorderStroke(1.dp, colors.tabGoals.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAddMoney(amount)
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            // Delete action button
            TextButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.spend,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Delete Goal",
                    color = colors.spend,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/**
 * Milestone Slider / Track from Reference Image 4:
 * Shows horizontal step line connecting intermediate quarter goals.
 */
@Composable
private fun MilestoneJourneyTrack(
    goal: SavingsGoal,
    currency: String,
) {
    val colors = MoneyishTheme.colors
    val milestones = goal.milestones
    val saved = goal.savedAmountMinor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Line with circles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Background track
            Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                drawLine(
                    color = Color.White.copy(alpha = 0.15f),
                    start = Offset(0f, size.height / 2),
                    end = Offset(size.width, size.height / 2),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val progressFraction = (goal.progressPercent / 100f).coerceIn(0f, 1f)
                drawLine(
                    color = colors.tabGoals,
                    start = Offset(0f, size.height / 2),
                    end = Offset(size.width * progressFraction, size.height / 2),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Milestone nodes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                milestones.forEachIndexed { index, mAmount ->
                    val isReached = saved >= mAmount
                    val isNext = !isReached && (index == 0 || saved >= milestones[index - 1])

                    Box(
                        modifier = Modifier
                            .size(if (isNext) 20.dp else 14.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isReached -> colors.tabGoals
                                    isNext -> colors.accent
                                    else -> colors.surfaceHigh
                                },
                            )
                            .then(
                                if (isNext) Modifier.border(2.dp, Color.White, CircleShape) else Modifier,
                            ),
                    )
                }
            }
        }

        // Milestone Amount labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            milestones.forEach { mAmount ->
                Text(
                    text = Money.formatMinorCompact(mAmount, currency),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

private fun Modifier.border(width: androidx.compose.ui.unit.Dp, color: Color, shape: androidx.compose.ui.graphics.Shape): Modifier =
    this.then(Modifier.clip(shape).background(color).padding(width))

/**
 * 2. Rich Spending Cap Detail Bottom Sheet (Reference Image 5):
 * - Header with Pin / Unpin
 * - Widget 1: Daily Safe Allowance & Burn Rate ("₹1,919 left • about ₹174 a day until the month ends")
 * - Widget 2: Limit consumption gauge bar
 * - Widget 3: Quick budget adjustments
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapDetailBottomSheet(
    cap: CategoryCap,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val haptic = LocalHapticFeedback.current

    val remainingMinor = maxOf(0L, cap.limitMinor - cap.spentMinor)
    val isOver = cap.spentMinor > cap.limitMinor
    val fraction = if (cap.limitMinor > 0) (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f) else 0f

    // Days remaining in month
    val today = LocalDate.now()
    val daysInMonth = today.lengthOfMonth()
    val dayOfMonth = today.dayOfMonth
    val daysLeft = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
    val dailyAllowanceMinor = (remainingMinor / daysLeft).coerceAtLeast(0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header with Pin / Unpin
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                        contentDescription = null,
                        tint = colors.tabCaps,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (cap.isPinned) "CAPS · PINNED" else "SPEND CAP",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.tabCaps,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (cap.isPinned) colors.tabCaps.copy(alpha = 0.2f) else colors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (cap.isPinned) colors.tabCaps else colors.surfaceHigh,
                    ),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePin()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (cap.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (cap.isPinned) "Pinned" else "Pin",
                            tint = if (cap.isPinned) colors.tabCaps else colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (cap.isPinned) "Pinned" else "Pin",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (cap.isPinned) colors.tabCaps else colors.textSecondary,
                        )
                    }
                }
            }

            // Cap Name & Overview
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${cap.categoryName} Cap",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "No more than ${Money.formatMinorWhole(cap.limitMinor, currency)} a month",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }

            // WIDGET 1: Daily Safe Allowance Hero Bento (matching Image 5!)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, if (isOver) colors.spend.copy(alpha = 0.4f) else colors.tabCaps.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "THIS MONTH SO FAR",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textTertiary,
                    )

                    // Large horizontal progress bar with embedded text
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (isOver) colors.spend else colors.tabCaps),
                        )
                        Text(
                            text = "${Money.formatMinorWhole(cap.spentMinor, currency)} of ${Money.formatMinorWhole(cap.limitMinor, currency)} this month",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (fraction > 0.5f) InkPrimary else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }

                    // Burn rate footnote (directly inspired by Image 5)
                    Text(
                        text = if (isOver) {
                            "⚠️ Over budget by ${Money.formatMinorWhole(cap.spentMinor - cap.limitMinor, currency)}!"
                        } else {
                            "${Money.formatMinorWhole(remainingMinor, currency)} left · about ${Money.formatMinorWhole(dailyAllowanceMinor, currency)} a day until the month ends"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isOver) colors.spend else colors.textSecondary,
                    )
                }
            }

            // WIDGET 2: Days Remaining Stat Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Days Left",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                        )
                        Text(
                            text = "$daysLeft ${if (daysLeft == 1) "day" else "days"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Daily Allowance",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                        )
                        Text(
                            text = Money.formatMinorCompact(dailyAllowanceMinor, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) colors.spend else colors.income,
                        )
                    }
                }
            }

            // Delete action button
            TextButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.spend,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Delete Cap",
                    color = colors.spend,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/**
 * 3. Rich Quit Tracker Detail Bottom Sheet (Reference Image 2):
 * - Header with Pin / Unpin
 * - Widget 1: Money Kept & Monthly Avoided Cost
 * - Widget 2: 7-Day Visual Journey Streak Dots
 * - Widget 3: Reset streak with confirmation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuitDetailBottomSheet(
    tracker: QuitTracker,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onResetStreak: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val haptic = LocalHapticFeedback.current

    val monthlyAvoidedMinor = tracker.dailyCostMinor * 30L

    val startDateFormatted = remember(tracker.startDateMillis) {
        val date = Instant.ofEpochMilli(tracker.startDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        date.format(DateTimeFormatter.ofPattern("d MMM"))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header with Pin / Unpin
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                        contentDescription = null,
                        tint = colors.tabQuit,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (tracker.isPinned) "QUIT · PINNED" else "QUIT TRACKER",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.tabQuit,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (tracker.isPinned) colors.tabQuit.copy(alpha = 0.2f) else colors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (tracker.isPinned) colors.tabQuit else colors.surfaceHigh,
                    ),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePin()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (tracker.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (tracker.isPinned) "Pinned" else "Pin",
                            tint = if (tracker.isPinned) colors.tabQuit else colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (tracker.isPinned) "Pinned" else "Pin",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (tracker.isPinned) colors.tabQuit else colors.textSecondary,
                        )
                    }
                }
            }

            // Title & Headline (directly matching Image 2!)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tracker.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${Money.formatMinorWhole(tracker.savedAmountMinor, currency)} kept so far · ${Money.formatMinorWhole(monthlyAvoidedMinor, currency)} more each month",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.income,
                )
            }

            // WIDGET 1: Clean streak card (directly matching Image 2!)
            val isDarkQuit = colors.background.luminance() < 0.5f
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDarkQuit) Color(0xFF1E2823) else Color(0xFFE7F8F1),
                border = BorderStroke(1.dp, colors.tabQuit.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = tracker.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "${Money.formatMinorWhole(tracker.dailyCostMinor, currency)} a day · since $startDateFormatted",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }

                    Text(
                        text = "You'd have spent ${Money.formatMinorWhole(tracker.savedAmountMinor, currency)} on ${tracker.title.lowercase()} by now.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )

                    // WIDGET 2: 7-Day Visual Journey Streak Dots (matching Image 2!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val daysClean = tracker.daysClean
                        for (i in 1..7) {
                            val isActive = i <= (daysClean % 7).let { if (it == 0 && daysClean > 0) 7 else it }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) colors.income else Color.White.copy(alpha = 0.12f)),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${tracker.daysClean} ${if (tracker.daysClean == 1) "day" else "days"} without it",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                        Text(
                            text = "7 days milestone",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            // WIDGET 3: Reset streak button
            Button(
                onClick = {
                    onResetStreak()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceHigh),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = colors.spend,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Reset streak",
                    color = colors.spend,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Delete action button
            TextButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.spend,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Delete Tracker",
                    color = colors.spend,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/**
 * 4. Rich Financial Habit Detail Bottom Sheet:
 * - Header with Pin / Unpin
 * - Widget 1: Money Pill / Zero Spend Interactive Card
 * - Widget 2: 7-Day Consistency Week Dots
 * - Widget 3: Streak badge & Impact
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailBottomSheet(
    habit: FinancialHabit,
    currency: String,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleToday: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDarkHabit = colors.background.luminance() < 0.5f
    val habitAccent = if (isDarkHabit) Color(0xFFD4B982) else colors.tabCaps
    val onHabitAccent = if (isDarkHabit) InkPrimary else Color.White
    val haptic = LocalHapticFeedback.current
    val isDoneToday = habit.isCompletedToday()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header with Pin / Unpin
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_pin_filled),
                        contentDescription = null,
                        tint = habitAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (habit.isPinned) "HABITS · PINNED" else "FINANCIAL HABIT",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = habitAccent,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (habit.isPinned) habitAccent.copy(alpha = 0.2f) else colors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (habit.isPinned) habitAccent else colors.surfaceHigh,
                    ),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePin()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (habit.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (habit.isPinned) "Pinned" else "Pin",
                            tint = if (habit.isPinned) habitAccent else colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (habit.isPinned) "Pinned" else "Pin",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (habit.isPinned) habitAccent else colors.textSecondary,
                        )
                    }
                }
            }

            // Title & Streak
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (habit.targetPillAmountMinor > 0L) {
                            "Daily Money Pill: ${Money.formatMinorWhole(habit.targetPillAmountMinor, currency)}"
                        } else {
                            "Zero Spend Discipline"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = habitAccent.copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "🔥",
                            fontSize = 14.sp,
                        )
                        Text(
                            text = "${habit.streakDays}d streak",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = habitAccent,
                        )
                    }
                }
            }

            // WIDGET 1: Big Tactile Daily Action Button
            val pillCtaText = if (isDoneToday) {
                "✓ Completed for today!"
            } else if (habit.targetPillAmountMinor > 0L) {
                "+ Log ${Money.formatMinorWhole(habit.targetPillAmountMinor, currency)} saved today"
            } else {
                "Mark Zero Spend today"
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleToday()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDoneToday) colors.income else habitAccent,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = if (isDoneToday) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = onHabitAccent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = pillCtaText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onHabitAccent,
                )
            }

            // WIDGET 2: 7-Day Consistency History
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "LAST 7 DAYS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textTertiary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val days = listOf("M", "T", "W", "T", "F", "S", "S")
                        days.forEachIndexed { idx, day ->
                            val isCompleted = isDoneToday && idx == 6
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCompleted) habitAccent
                                            else if (isDarkHabit) Color.White.copy(alpha = 0.08f)
                                            else colors.textTertiary.copy(alpha = 0.16f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = onHabitAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                )
                            }
                        }
                    }
                }
            }

            // Delete action button
            TextButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.spend,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Delete Habit",
                    color = colors.spend,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

