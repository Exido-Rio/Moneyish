package com.aditya.moneyish.feature.control

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal

val InkPrimary = Color(0xFF161320)
val InkSecondary = Color(0xFF7E7C8B)
val InkMuted = Color(0xFFA19EAA)

/**
 * Apple-style Dark Bento Card Base for Focus/Control screen:
 * - Smooth 24dp rounded corners with subtle dark border
 * - Vertical colored left spine tab with index badge + rotated label
 * - Crisp white titles, muted secondary text, vibrant accent metrics
 * - Tactile pin button & arrange controls
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PaperNoteCard(
    noteId: String,
    typeName: String,
    indexLabel: String,
    cardBackground: Color,
    cardBorder: Color,
    accentColor: Color,
    spineTextColor: Color,
    badgeBackground: Color,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    noteName: String = "",
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBackground,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Spine (Badge + Rotated Text)
            Column(
                modifier = Modifier
                    .width(36.dp)
                    .padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Index Badge Circle
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                }

                // Vertical Rotated Label
                Box(
                    modifier = Modifier
                        .height(60.dp)
                        .width(34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = typeName.uppercase(),
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = spineTextColor,
                        modifier = Modifier
                            .wrapContentSize(unbounded = true)
                            .graphicsLayer {
                                rotationZ = -90f
                            },
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Main Content Area
            Box(
                modifier = Modifier.weight(1f),
            ) {
                content()
            }
        }
    }
}

/**
 * 1. Goal Bento Card (Matching screenshot "Pixal 11"):
 * - Title + Amount (bold white "₹1,000 of ₹12,000")
 * - Target Monthly Pace ("≈ ₹1,833/mo · Target May 2027")
 * - Quick Add Chips ("+₹100", "+₹500", "+₹1k")
 * - Circular Progress Ring ("8%")
 * - Top-right circular pushpin button
 */
@Composable
fun GoalPaperCard(
    goal: SavingsGoal,
    currency: String,
    indexLabel: String,
    onAddMoney: (Long) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isComplete = goal.savedAmountMinor >= goal.targetAmountMinor && goal.targetAmountMinor > 0

    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    // Goals palette matching theme
    val cardBackground = if (isDark) Color(0xFF161320) else colors.surface
    val cardBorder = if (isDark) Color(0xFF28233A) else colors.surfaceHigh
    val accentColor = if (isDark) Color(0xFFA78BFA) else colors.accent
    val spineTextColor = if (isDark) Color(0xFF7D72B8) else colors.accent
    val badgeBackground = if (isDark) Color(0xFF28233C) else colors.accent.copy(alpha = 0.15f)
    val pinBg = if (isDark) Color(0xFF28223E) else colors.accent.copy(alpha = 0.12f)

    PaperNoteCard(
        noteId = goal.id,
        typeName = "Goals",
        indexLabel = indexLabel,
        cardBackground = cardBackground,
        cardBorder = cardBorder,
        accentColor = accentColor,
        spineTextColor = spineTextColor,
        badgeBackground = badgeBackground,
        isPinned = goal.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        noteName = goal.name,
        onClick = onClick,
        onLongClick = onLongClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Title on left, Pin / Arrange button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )

                if (isArrangeMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move Up",
                                tint = if (canMoveUp) accentColor else Color(0xFF504B63),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move Down",
                                tint = if (canMoveDown) accentColor else Color(0xFF504B63),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(pinBg)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin goal",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Row 2: Amounts & chips on left, Circular Ring on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Amount row: "₹1,000 of ₹12,000"
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Money.formatMinorWhole(goal.savedAmountMinor, currency),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = " of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                        )
                    }

                    // Pace & Target Date
                    if (goal.monthlyPaceMinor > 0L || goal.targetDateMonthYear.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        val paceText = if (goal.monthlyPaceMinor > 0L) "≈ ${Money.formatMinorWhole(goal.monthlyPaceMinor, currency)}/mo" else ""
                        val targetText = if (goal.targetDateMonthYear.isNotBlank()) "Target ${goal.targetDateMonthYear}" else ""
                        val sep = if (paceText.isNotBlank() && targetText.isNotBlank()) " · " else ""
                        Text(
                            text = "$paceText$sep$targetText",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Quick "+₹100", "+₹500", "+₹1k" chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(100_00L to "+₹100", 500_00L to "+₹500", 1000_00L to "+₹1k").forEach { (amount, label) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) Color(0xFF241F35) else colors.surfaceHigh,
                                modifier = Modifier.clickable { onAddMoney(amount) },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFFC4B8FA) else colors.accent,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Circular Progress Ring ("8%")
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isComplete) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.2f),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else {
                        val progressFraction = (goal.progressPercent / 100f).coerceIn(0f, 1f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Track
                            drawCircle(
                                color = if (isDark) Color(0xFF252136) else colors.surfaceHigh,
                                style = Stroke(width = 4.5.dp.toPx()),
                            )
                            // Progress arc
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = progressFraction * 360f,
                                useCenter = false,
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${goal.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Cap Bento Card (Matching screenshot "Bill Cap"):
 * - Title + Pin button top-right
 * - "₹1,750 spent of ₹2,000 limit  ₹250 left"
 * - Horizontal Limit Progress Bar (amber fill)
 */
@Composable
fun CapPaperCard(
    cap: CategoryCap,
    currency: String,
    indexLabel: String,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isOver = cap.spentMinor > cap.limitMinor
    val fraction = if (cap.limitMinor > 0) (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f) else 0f
    val remaining = maxOf(0L, cap.limitMinor - cap.spentMinor)

    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    // Caps palette matching theme
    val cardBackground = if (isDark) Color(0xFF1E1710) else colors.surface
    val cardBorder = if (isDark) Color(0xFF332415) else colors.surfaceHigh
    val accentColor = if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
    val spineTextColor = if (isDark) Color(0xFFA66E1C) else Color(0xFFB45309)
    val badgeBackground = if (isDark) Color(0xFF342514) else Color(0xFFF59E0B).copy(alpha = 0.15f)
    val pinBg = if (isDark) Color(0xFF342514) else Color(0xFFF59E0B).copy(alpha = 0.12f)

    PaperNoteCard(
        noteId = cap.id,
        typeName = "Caps",
        indexLabel = indexLabel,
        cardBackground = cardBackground,
        cardBorder = cardBorder,
        accentColor = accentColor,
        spineTextColor = spineTextColor,
        badgeBackground = badgeBackground,
        isPinned = cap.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        noteName = "${cap.categoryName} Cap",
        onClick = onClick,
        onLongClick = onLongClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Title on left, Pin / Arrange button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${cap.categoryName} Cap",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )

                if (isArrangeMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move Up",
                                tint = if (canMoveUp) accentColor else Color(0xFF5A452E),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move Down",
                                tint = if (canMoveDown) accentColor else Color(0xFF5A452E),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(pinBg)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin cap",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Row 2: "₹1,750 spent of ₹2,000 limit  ₹250 left"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = Money.formatMinorWhole(cap.spentMinor, currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                )
                Text(
                    text = " spent of ${Money.formatMinorWhole(cap.limitMinor, currency)} limit  ",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                )
                Text(
                    text = if (isOver) "OVER LIMIT" else "${Money.formatMinorWhole(remaining, currency)} left",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) Color(0xFFFE8B77) else accentColor,
                    fontSize = 14.5.sp,
                )
            }

            Spacer(Modifier.height(14.dp))

            // Horizontal Limit Meter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isDark) Color(0xFF2E2215) else colors.surfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isOver) Color(0xFFFE8B77) else accentColor),
                )
            }
        }
    }
}

/**
 * 3. Quit Streak Bento Card (Matching screenshot "Cigarette"):
 * - Title + Pin button top-right
 * - "₹15 saved so far" + "≈ ₹15/day cost avoided"
 * - "↻ Reset streak" action button
 * - Rounded Square Badge ("1" / "day clean") on right
 */
@Composable
fun QuitPaperCard(
    tracker: QuitTracker,
    currency: String,
    indexLabel: String,
    onResetStreak: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    // Quit palette matching theme
    val cardBackground = if (isDark) Color(0xFF0F1B17) else colors.surface
    val cardBorder = if (isDark) Color(0xFF193229) else colors.surfaceHigh
    val accentColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val spineTextColor = if (isDark) Color(0xFF136B51) else Color(0xFF047857)
    val badgeBackground = if (isDark) Color(0xFF173329) else Color(0xFF10B981).copy(alpha = 0.15f)
    val pinBg = if (isDark) Color(0xFF173329) else Color(0xFF10B981).copy(alpha = 0.12f)

    PaperNoteCard(
        noteId = tracker.id,
        typeName = "Quit",
        indexLabel = indexLabel,
        cardBackground = cardBackground,
        cardBorder = cardBorder,
        accentColor = accentColor,
        spineTextColor = spineTextColor,
        badgeBackground = badgeBackground,
        isPinned = tracker.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        noteName = tracker.title,
        onClick = onClick,
        onLongClick = onLongClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Title on left, Pin / Arrange button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tracker.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )

                if (isArrangeMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move Up",
                                tint = if (canMoveUp) accentColor else Color(0xFF254B3E),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move Down",
                                tint = if (canMoveDown) accentColor else Color(0xFF254B3E),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(pinBg)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin quit tracker",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Row 2: Left saved & reset streak + Right day clean box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${Money.formatMinorWhole(tracker.savedAmountMinor, currency)} saved so far",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "≈ ${Money.formatMinorWhole(tracker.dailyCostMinor, currency)}/day cost avoided",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )

                    Spacer(Modifier.height(10.dp))

                    // Reset streak button: "↻ Reset streak"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetStreak)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Reset streak",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Rounded Square Badge ("1" / "day clean")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF142922) else Color(0xFF10B981).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF1C3B31) else Color(0xFF10B981).copy(alpha = 0.25f)),
                    modifier = Modifier.size(width = 56.dp, height = 54.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "${tracker.daysClean}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                            ),
                            color = accentColor,
                        )
                        Text(
                            text = if (tracker.daysClean == 1) "day clean" else "days clean",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFF5FA892) else Color(0xFF047857),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4. Habit Bento Card (Matching dark gold theme):
 */
@Composable
fun HabitPaperCard(
    habit: FinancialHabit,
    currency: String,
    indexLabel: String,
    onToggleToday: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDoneToday = habit.isCompletedToday()

    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    val cardBackground = if (isDark) Color(0xFF1B1912) else colors.surface
    val cardBorder = if (isDark) Color(0xFF302B1E) else colors.surfaceHigh
    val accentColor = if (isDark) Color(0xFFD4B982) else Color(0xFFD97706)
    val spineTextColor = if (isDark) Color(0xFF998357) else Color(0xFFB45309)
    val badgeBackground = if (isDark) Color(0xFF332B18) else Color(0xFFF59E0B).copy(alpha = 0.15f)
    val pinBg = if (isDark) Color(0xFF332B18) else Color(0xFFF59E0B).copy(alpha = 0.12f)

    PaperNoteCard(
        noteId = habit.id,
        typeName = "Habits",
        indexLabel = indexLabel,
        cardBackground = cardBackground,
        cardBorder = cardBorder,
        accentColor = accentColor,
        spineTextColor = spineTextColor,
        badgeBackground = badgeBackground,
        isPinned = habit.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        noteName = habit.title,
        onClick = onClick,
        onLongClick = onLongClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )

                if (isArrangeMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move Up",
                                tint = if (canMoveUp) accentColor else Color(0xFF50462D),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move Down",
                                tint = if (canMoveDown) accentColor else Color(0xFF50462D),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(pinBg)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin habit",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF282319),
                ) {
                    Text(
                        text = "🔥 ${habit.streakDays}d streak",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                val pillText = if (habit.targetPillAmountMinor > 0L) {
                    if (isDoneToday) "✓ Saved ${Money.formatMinorCompact(habit.targetPillAmountMinor, currency)}"
                    else "+ Save ${Money.formatMinorCompact(habit.targetPillAmountMinor, currency)}"
                } else {
                    if (isDoneToday) "✓ Zero Spend logged"
                    else "Mark Zero Spend"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDoneToday) accentColor else Color(0xFF282319),
                    border = BorderStroke(1.dp, if (isDoneToday) accentColor else Color(0xFF3D3425)),
                    modifier = Modifier.clickable(onClick = onToggleToday),
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDoneToday) Color(0xFF1A1811) else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
