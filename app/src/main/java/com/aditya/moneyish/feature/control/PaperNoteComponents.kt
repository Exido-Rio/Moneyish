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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.aditya.moneyish.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.liquidGlass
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
    minHeight: Dp = 110.dp,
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
    val isDark = cardBackground.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val baseColor = if (isGlass) Color.Transparent else if (isDark) Color(0xFF141418) else cardBackground
    val strokeColor = if (isDark) Color(0xFF26262C) else Color(0xFFE2E2EA)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = baseColor,
        border = if (isGlass) null else BorderStroke(0.75.dp, strokeColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .liquidGlass(RoundedCornerShape(24.dp), borderWidth = 0.75.dp)
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.16f else 0.08f),
                            accentColor.copy(alpha = if (isDark) 0.02f else 0.01f),
                        ),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Spine (Capsule with index + rotated category label)
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBackground)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                        )

                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .width(32.dp),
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
                }

                Spacer(Modifier.width(12.dp))

                // Main Content Area
                Box(
                    modifier = Modifier.weight(1f),
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * 1. Goal Bento Card:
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
    val accentColor = if (isDark) Color(0xFFB79CFF) else colors.accent
    val spineTextColor = accentColor
    val badgeBackground = if (isDark) Color(0xFF28233C) else colors.accent.copy(alpha = 0.15f)
    val pinBg = accentColor.copy(alpha = 0.20f)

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
        minHeight = 140.dp,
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
            // Row 1: Title on left, Pin button (28dp inside 40dp touch target) on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(pinBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (goal.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (goal.isPinned) "Unpin ${goal.name}" else "Pin ${goal.name}",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Row 2: Amounts & chips on left, 48dp Circular Ring on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Amount row: "₹19,100 of ₹55,000"
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Money.formatMinorWhole(goal.savedAmountMinor, currency),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = " of ${Money.formatMinorWhole(goal.targetAmountMinor, currency)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (isDark) Color(0xFF8A8A93) else colors.textSecondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Pace & Target Date
                    val livePace = goal.liveMonthlyPaceMinor()
                    if (goal.isGoalReached) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Goal reached · 100%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = accentColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (livePace > 0L || goal.targetDateMonthYear.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        val paceText = if (livePace > 0L) "≈ ${Money.formatMinorWhole(livePace, currency)}/mo" else ""
                        val targetText = if (goal.targetDateMonthYear.isNotBlank()) "Target ${goal.targetDateMonthYear}" else ""
                        val sep = if (paceText.isNotBlank() && targetText.isNotBlank()) " · " else ""
                        Text(
                            text = "$paceText$sep$targetText",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isDark) Color(0xFF8A8A93) else colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Quick add chips (30dp tall pill inside >=40dp tap area)
                    val quickAddChips = remember(currency) {
                        val sym = Money.currencySymbol(currency)
                        val kLabel = if (Money.defaultFractionDigits(currency) == 0) {
                            "+${Money.formatMinorWhole(1000_00L, currency)}"
                        } else {
                            "+${sym}1k"
                        }
                        listOf(
                            100_00L to "+${Money.formatMinorWhole(100_00L, currency)}",
                            500_00L to "+${Money.formatMinorWhole(500_00L, currency)}",
                            1000_00L to kLabel,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickAddChips.forEach { (amount, label) ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clickable { onAddMoney(amount) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.16f),
                                    modifier = Modifier.height(30.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = accentColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // 48dp Circular Progress Ring (5dp stroke, #2A2A31 track, round caps)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .semantics {
                            contentDescription = "${goal.progressPercent}% saved toward ${goal.name}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isComplete) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Goal completed",
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else {
                        val progressFraction = (goal.progressPercent / 100f).coerceIn(0f, 1f)
                        Canvas(modifier = Modifier.fillMaxSize().padding(2.5.dp)) {
                            drawCircle(
                                color = if (isDark) Color(0xFF2A2A31) else colors.surfaceHigh,
                                style = Stroke(width = 5.dp.toPx()),
                            )
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = progressFraction * 360f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${goal.progressPercent}%",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Cap Bento Card:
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
    val overMinor = (cap.spentMinor - cap.limitMinor).coerceAtLeast(0L)
    val fraction = if (isOver) 1f else if (cap.limitMinor > 0) (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f) else 0f
    val remaining = maxOf(0L, cap.limitMinor - cap.spentMinor)
    val destructiveRed = Color(0xFFE5484D)

    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    // Caps palette matching theme
    val cardBackground = if (isDark) Color(0xFF1E1710) else colors.surface
    val cardBorder = if (isDark) Color(0xFF332415) else colors.surfaceHigh
    val accentColor = if (isDark) Color(0xFFF5A524) else Color(0xFFD97706)
    val spineTextColor = accentColor
    val badgeBackground = if (isDark) Color(0xFF342514) else Color(0xFFF59E0B).copy(alpha = 0.15f)
    val pinBg = accentColor.copy(alpha = 0.20f)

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
        minHeight = 110.dp,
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
            // Row 1: Title on left, Pin button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${cap.categoryName} Cap",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(pinBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (cap.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (cap.isPinned) "Unpin ${cap.categoryName} Cap" else "Pin ${cap.categoryName} Cap",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Row 2: "₹1,750 spent of ₹2,000 limit" on left, "₹250 left" (or "₹X over") on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Text(
                        text = Money.formatMinorWhole(cap.spentMinor, currency),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = " spent of ${Money.formatMinorWhole(cap.limitMinor, currency)} limit",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isDark) Color(0xFF8A8A93) else colors.textSecondary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isOver) {
                        "${Money.formatMinorWhole(overMinor, currency)} over"
                    } else {
                        "${Money.formatMinorWhole(remaining, currency)} left"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = if (isOver) destructiveRed else accentColor,
                    fontSize = 13.5.sp,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Horizontal Limit Meter (8dp tall, 4dp radius, #2A2A31 track)
            val pctSpent = if (cap.limitMinor > 0) ((cap.spentMinor * 100) / cap.limitMinor).toInt() else 0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isDark) Color(0xFF2A2A31) else colors.surfaceHigh)
                    .semantics {
                        contentDescription = "${cap.categoryName} Cap $pctSpent% spent"
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isOver) destructiveRed else accentColor),
                )
            }
        }
    }
}

/**
 * 3. Quit Streak Bento Card:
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
    val accentColor = if (isDark) Color(0xFF2ED8A3) else Color(0xFF059669)
    val spineTextColor = accentColor
    val badgeBackground = if (isDark) Color(0xFF173329) else Color(0xFF10B981).copy(alpha = 0.15f)
    val pinBg = accentColor.copy(alpha = 0.20f)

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
        minHeight = 124.dp,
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
            // Row 1: Title on left, Pin button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tracker.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(pinBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (tracker.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                            ),
                            contentDescription = if (tracker.isPinned) "Unpin ${tracker.title}" else "Pin ${tracker.title}",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Row 2: Left saved & reset streak + Right day clean tile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${Money.formatMinorWhole(tracker.savedAmountMinor, currency)} saved so far",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "≈ ${Money.formatMinorWhole(tracker.dailyCostMinor, currency)}/day cost avoided",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isDark) Color(0xFF8A8A93) else colors.textSecondary,
                        fontSize = 12.sp,
                    )

                    Spacer(Modifier.height(8.dp))

                    // Reset streak pill button: 36dp tall pill, >=40dp touch target
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onResetStreak),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.16f),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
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
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = accentColor,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Bordered "days clean" tile (72x50dp, mint 14% fill, radius 14dp)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, if (isDark) Color(0xFF1C3B31) else accentColor.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp)
                        .height(50.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "${tracker.daysClean}",
                            style = TextStyle(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 24.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = accentColor,
                        )
                        Text(
                            text = if (tracker.daysClean == 1) "day clean" else "days clean",
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = if (isDark) Color(0xFF8A8A93) else Color(0xFF047857),
                            maxLines = 1,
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
    val spineTextColor = accentColor
    val badgeBackground = if (isDark) Color(0xFF332B18) else Color(0xFFF59E0B).copy(alpha = 0.15f)
    val pinBg = accentColor.copy(alpha = 0.20f)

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
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(pinBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(
                                    if (habit.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
                                ),
                                contentDescription = "Pin habit",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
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
                    color = if (isDark) Color(0xFF282319) else colors.surfaceHigh,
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
                    color = if (isDoneToday) accentColor else if (isDark) Color(0xFF282319) else colors.surfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isDoneToday) accentColor else if (isDark) Color(0xFF3D3425) else colors.surfaceHigh,
                    ),
                    modifier = Modifier.clickable(onClick = onToggleToday),
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDoneToday) {
                            if (isDark) Color(0xFF1A1811) else Color.White
                        } else {
                            colors.textPrimary
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
