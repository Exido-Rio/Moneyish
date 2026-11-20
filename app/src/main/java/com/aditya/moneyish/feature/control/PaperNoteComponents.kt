package com.aditya.moneyish.feature.control

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyType
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlinx.coroutines.launch
import kotlin.random.Random

// Authentic dark ink tokens for paper notes
val InkPrimary = Color(0xFF16151F)
val InkSecondary = Color(0xFF4C4958)
val InkMuted = Color(0xFF757284)
val StampCrimson = Color(0xFFC92A2A)

/**
 * Custom Torn / Perforated shape with jagged bottom edge:
 * Seeded by note ID so the teeth are 100% stable across recompositions.
 */
class TornPaperShape(
    private val seed: Int,
    private val cornerRadius: Float = 28f,
    private val toothWidth: Float = 20f,
    private val toothDepth: Float = 10f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path().apply {
            val w = size.width
            val h = size.height
            val rng = Random(seed)

            // Top-left corner
            moveTo(0f, cornerRadius)
            quadraticTo(0f, 0f, cornerRadius, 0f)

            // Top edge to top-right
            lineTo(w - cornerRadius, 0f)
            quadraticTo(w, 0f, w, cornerRadius)

            // Right edge down to torn bottom
            val bottomStart = h - toothDepth - 4f
            lineTo(w, bottomStart)

            // Jagged bottom edge (from right to left)
            var curX = w
            while (curX > 0f) {
                val step = (toothWidth * (0.85f + rng.nextFloat() * 0.35f)).coerceAtLeast(10f)
                val nextX = (curX - step).coerceAtLeast(0f)
                val midX = (curX + nextX) / 2f
                val jaggedY = h - (rng.nextFloat() * toothDepth)
                lineTo(midX, jaggedY)
                lineTo(nextX, bottomStart)
                curX = nextX
            }

            // Left edge up to top-left
            lineTo(0f, cornerRadius)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Procedural paper grain texture drawn via noise pattern on Canvas.
 */
fun DrawScope.drawPaperGrain(seed: Int, alpha: Float = 0.045f) {
    val rng = Random(seed)
    val dotCount = (size.width * size.height / 380f).toInt().coerceIn(120, 600)
    for (i in 0 until dotCount) {
        val x = rng.nextFloat() * size.width
        val y = rng.nextFloat() * size.height
        val radius = 0.6f + rng.nextFloat() * 1.0f
        val shade = if (rng.nextBoolean()) Color.Black.copy(alpha = alpha) else Color.White.copy(alpha = alpha * 1.5f)
        drawCircle(color = shade, radius = radius, center = Offset(x, y))
    }
}

/**
 * Base Paper Note Container:
 * - Torn jagged bottom edge
 * - Translucent tape strip at the top
 * - Folded corner when pinned
 * - Subtle ±1° paper tilt (off with reduce-motion)
 * - Vertical ticket left stub with type name and index
 * - Tap anywhere on body to invoke [onClick] (expand detail)
 */
@Composable
fun PaperNoteCard(
    noteId: String,
    typeName: String,
    indexLabel: String,
    baseColor: Color,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val seed = remember(noteId) { noteId.hashCode() }
    val tiltAngle = remember(seed) { ((seed % 3) - 1) * 0.75f }

    // Tab pastel mixed 10% toward dark surface for calm organic feel
    val paperColor = remember(baseColor) {
        baseColor.copy(alpha = 0.88f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationZ = tiltAngle
            }
            .shadow(
                elevation = 8.dp,
                shape = TornPaperShape(seed),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(TornPaperShape(seed))
            .background(paperColor)
            .clickable(onClick = onClick)
            .drawBehind {
                drawPaperGrain(seed)

                // Left ticket perforation dotted line
                val perfX = 36.dp.toPx()
                drawLine(
                    color = InkMuted.copy(alpha = 0.40f),
                    start = Offset(perfX, 8f),
                    end = Offset(perfX, size.height - 14f),
                    strokeWidth = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                )

                // Top-right folded corner flap if pinned
                if (isPinned) {
                    val foldSize = 22.dp.toPx()
                    val foldPath = Path().apply {
                        moveTo(size.width - foldSize, 0f)
                        lineTo(size.width, foldSize)
                        lineTo(size.width - foldSize, foldSize)
                        close()
                    }
                    // Drop shadow behind fold
                    drawPath(
                        path = foldPath,
                        color = Color.Black.copy(alpha = 0.15f),
                    )
                    // Lighter folded flap
                    drawPath(
                        path = foldPath,
                        color = Color.White.copy(alpha = 0.35f),
                    )
                }
            },
    ) {
        // Translucent tape strip at top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .size(width = 46.dp, height = 10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.28f)),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            // Left vertical ticket stub
            Column(
                modifier = Modifier
                    .width(36.dp)
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = InkPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.size(18.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Vertical rotated type name (unbounded single-line box prevents letters wrapping below)
                Box(
                    modifier = Modifier
                        .height(55.dp)
                        .width(34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = typeName.uppercase(),
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = InkSecondary,
                        modifier = Modifier
                            .wrapContentSize(unbounded = true)
                            .graphicsLayer {
                                rotationZ = -90f
                            },
                    )
                }
            }

            // Main Note Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            ) {
                // Top control bar: Arrange buttons or Pin / Overflow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (isArrangeMode) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = canMoveUp,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move Up",
                                tint = if (canMoveUp) InkPrimary else InkMuted.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = canMoveDown,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move Down",
                                tint = if (canMoveDown) InkPrimary else InkMuted.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        // Pin Button
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isPinned) InkPrimary.copy(alpha = 0.12f) else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTogglePin),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (isPinned) "Unpin" else "Pin",
                                    tint = if (isPinned) InkPrimary else InkMuted,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (isPinned) "Pinned" else "Pin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPinned) InkPrimary else InkMuted,
                                )
                            }
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete",
                                tint = InkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                content()
            }
        }
    }
}

/**
 * 1. Goal Paper Note (Lavender paper):
 * - Target & Saved amounts
 * - Circular Progress Ring
 * - Monthly Pace & Target Date
 * - "Add Money" Action Button
 * - "DONE" Rubber Stamp when 100% complete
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
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isComplete = goal.savedAmountMinor >= goal.targetAmountMinor && goal.targetAmountMinor > 0

    PaperNoteCard(
        noteId = goal.id,
        typeName = "Goals",
        indexLabel = indexLabel,
        baseColor = colors.tabGoals,
        isPinned = goal.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        onClick = onClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${Money.formatMinor(goal.savedAmountMinor, currency)} of ${Money.formatMinor(goal.targetAmountMinor, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary,
                )
                if (goal.monthlyPaceMinor > 0L) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "≈ ${Money.formatMinorCompact(goal.monthlyPaceMinor, currency)}/mo · Target ${goal.targetDateMonthYear}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                    )
                }
            }

            // Circular Progress Ring or DONE Stamp
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .padding(2.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isComplete) {
                    // Crimson "DONE" Rubber Stamp
                    Box(
                        modifier = Modifier
                            .graphicsLayer { rotationZ = -14f }
                            .clip(RoundedCornerShape(4.dp))
                            .background(StampCrimson.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .drawBehind {
                                drawRect(
                                    color = StampCrimson,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "DONE",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                            ),
                            color = StampCrimson,
                        )
                    }
                } else {
                    // Progress ring
                    val progressFraction = (goal.progressPercent / 100f).coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Track
                        drawCircle(
                            color = InkPrimary.copy(alpha = 0.12f),
                            style = Stroke(width = 4.dp.toPx()),
                        )
                        // Progress arc
                        drawArc(
                            color = InkPrimary,
                            startAngle = -90f,
                            sweepAngle = progressFraction * 360f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "${goal.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick "Add money" buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(100_00L to "+₹100", 500_00L to "+₹500", 1000_00L to "+₹1k").forEach { (amount, label) ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkPrimary.copy(alpha = 0.09f),
                    modifier = Modifier.clickable { onAddMoney(amount) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * 2. Cap Paper Note (Pastel Sand paper):
 * - Category spending cap
 * - Horizontal Limit Meter
 * - Over-limit warning status
 */
@Composable
fun CapPaperCard(
    cap: CategoryCap,
    currency: String,
    indexLabel: String,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {},
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isOver = cap.spentMinor > cap.limitMinor
    val fraction = if (cap.limitMinor > 0) (cap.spentMinor.toFloat() / cap.limitMinor.toFloat()).coerceIn(0f, 1f) else 0f
    val remaining = maxOf(0L, cap.limitMinor - cap.spentMinor)

    PaperNoteCard(
        noteId = cap.id,
        typeName = "Caps",
        indexLabel = indexLabel,
        baseColor = colors.tabCaps,
        isPinned = cap.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        onClick = onClick,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${cap.categoryName} Cap",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                )
                Text(
                    text = if (isOver) "OVER LIMIT" else "${Money.formatMinorCompact(remaining, currency)} left",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) StampCrimson else InkSecondary,
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "${Money.formatMinor(cap.spentMinor, currency)} spent of ${Money.formatMinor(cap.limitMinor, currency)} limit",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )

            Spacer(Modifier.height(8.dp))

            // Horizontal Limit Meter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(InkPrimary.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isOver) StampCrimson else InkPrimary),
                )
            }
        }
    }
}

/**
 * 3. Quit Paper Note (Pastel Mint paper):
 * - Habit to quit (e.g. cigarettes, takeout)
 * - Bold Ink Streak Stamp ("N DAYS CLEAN")
 * - Money saved tracker & reset streak action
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
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    PaperNoteCard(
        noteId = tracker.id,
        typeName = "Quit",
        indexLabel = indexLabel,
        baseColor = colors.tabQuit,
        isPinned = tracker.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        onClick = onClick,
        isArrangeMode = isArrangeMode,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tracker.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Money.formatMinor(tracker.savedAmountMinor, currency)} saved so far",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary,
                )
                Text(
                    text = "≈ ${Money.formatMinorCompact(tracker.dailyCostMinor, currency)}/day cost avoided",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                )
            }

            // Bold Ink Streak Stamp
            Box(
                modifier = Modifier
                    .graphicsLayer { rotationZ = -6f }
                    .clip(RoundedCornerShape(6.dp))
                    .background(InkPrimary.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${tracker.daysClean}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                        ),
                        color = InkPrimary,
                    )
                    Text(
                        text = "DAYS CLEAN",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.6.sp),
                        fontWeight = FontWeight.Bold,
                        color = InkSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Reset streak button
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = InkPrimary.copy(alpha = 0.08f),
            modifier = Modifier.clickable(onClick = onResetStreak),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "Reset streak",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                )
            }
        }
    }
}

/**
 * 4. Habit Paper Note (Parchment paper):
 * - Financial daily habit with Money Pills!
 * - One-tap money pill completion for today
 * - Streak badge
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
    isArrangeMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val parchmentColor = Color(0xFFEFE6CD)
    val isDoneToday = habit.isCompletedToday()

    PaperNoteCard(
        noteId = habit.id,
        typeName = "Habits",
        indexLabel = indexLabel,
        baseColor = parchmentColor,
        isPinned = habit.isPinned,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        onClick = onClick,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = InkPrimary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "🔥 ${habit.streakDays}d streak",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Money Pill Selector: Click to mark as done today
            val pillText = if (habit.targetPillAmountMinor > 0L) {
                if (isDoneToday) "✓ Saved ${Money.formatMinorCompact(habit.targetPillAmountMinor, currency)} today"
                else "+ Save ${Money.formatMinorCompact(habit.targetPillAmountMinor, currency)} today"
            } else {
                if (isDoneToday) "✓ Zero Spend logged today"
                else "Mark Zero Spend today"
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDoneToday) InkPrimary else InkPrimary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, InkPrimary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleToday),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDoneToday) Color.White else InkPrimary,
                    )
                }
            }
        }
    }
}
