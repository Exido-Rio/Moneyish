package com.aditya.moneyish.core.design.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.money.Money
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Represents a single category segment on the thin outer rim arc.
 */
data class RimSlice(
    val categoryId: Long?,
    val name: String,
    val fraction: Float,
    val color: Color,
    val otherCategoryIds: Set<Long> = emptySet(),
)

/**
 * 240° "Drain"-style tachometer segmented arc gauge:
 * - Remaining budget lights the ticks: starts full at month start and drains as spent.
 * - Single status colour for all lit ticks:
 *     >= 40% remaining -> Green (income)
 *     15% - 40%        -> Smooth lerp Green to Amber
 *     < 15%            -> Smooth lerp Amber to Coral
 *     Over budget      -> 0 lit ticks, center shows "₹X over" in Coral
 * - Pace notch: Bright white tick at (1 - daysElapsed / daysInMonth) of the arc.
 * - Category rim: 3.5dp arc just outside ticks with top 4 categories + grey "Other".
 *   Tapping a category chip highlights its segment and dims others.
 * - Lit and unlit ticks are the same size, with rounded caps and soft radial glow.
 * - Respects system reduce-motion settings.
 */
@Composable
fun DrainGauge(
    remainingFraction: Float,
    elapsedFraction: Float,
    amountText: String,
    budgetText: String,
    isOverBudget: Boolean = false,
    overAmountText: String = "",
    categoryRimSlices: List<RimSlice> = emptyList(),
    selectedCategoryId: Long? = null,
    talkBackDescription: String? = null,
    onCenterClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    height: Dp = Dimens.gaugeHeightCompact,
    amountMinor: Long? = null,
    currencyCode: String = "INR",
) {
    val colors = MoneyishTheme.colors
    val context = LocalContext.current

    // Check system animation / reduce-motion scale
    val reduceMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    // Smooth entry sweep / stagger animation
    val animProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(remainingFraction, isOverBudget) {
        if (reduceMotion) {
            animProgress.snapTo(1f)
        } else {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = MotionTokens.springStandard(),
            )
        }
    }

    // Status colour computation via smooth lerp across monthly budget thresholds:
    // >= 40% : green
    // 15% - 40% : smooth lerp green -> amber
    // < 15% : smooth lerp amber -> coral
    // Over budget : coral
    val targetStatusColor = when {
        isOverBudget -> colors.spend
        remainingFraction >= 0.40f -> colors.income
        remainingFraction >= 0.15f -> {
            val t = ((0.40f - remainingFraction) / (0.40f - 0.15f)).coerceIn(0f, 1f)
            lerp(colors.income, colors.travel, t)
        }
        else -> {
            val t = ((0.15f - remainingFraction) / 0.15f).coerceIn(0f, 1f)
            lerp(colors.travel, colors.spend, t)
        }
    }

    val animatedStatusColor by animateColorAsState(
        targetValue = targetStatusColor,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 350),
        label = "gaugeStatusColor",
    )

    val a11yDesc = talkBackDescription ?: if (isOverBudget) {
        "Over budget: $overAmountText. All budget consumed."
    } else {
        "$amountText left of $budgetText."
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = a11yDesc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 280.dp, height = height)) {
            val w = size.width
            val cx = w / 2f
            val cy = 114.dp.toPx()

            val outerRadius = 104.dp.toPx()
            val tickLength = 22.dp.toPx()
            val innerRadius = outerRadius - tickLength
            val tickWidth = 4.6.dp.toPx()

            val totalTicks = 44
            val startAngle = 150f
            val sweepAngle = 240f

            // 1. Soft Ambient Radial Pace Glow behind the fan
            if (!isOverBudget && remainingFraction > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedStatusColor.copy(alpha = 0.14f * animProgress.value),
                            animatedStatusColor.copy(alpha = 0.04f * animProgress.value),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = outerRadius * 1.18f,
                    ),
                    radius = outerRadius * 1.18f,
                    center = Offset(cx, cy),
                )
            }

            // 2. Category Rim: 3.5dp arc just outside the ticks (outerRadius + 6dp)
            val rimRadius = outerRadius + 6.dp.toPx()
            val rimStroke = Dimens.gaugeRimStroke.toPx()
            val rimTopLeft = Offset(cx - rimRadius, cy - rimRadius)
            val rimSize = Size(rimRadius * 2f, rimRadius * 2f)

            if (categoryRimSlices.isEmpty()) {
                // Neutral faint track when no spending yet
                drawArc(
                    color = colors.gaugeRimTrack,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = rimTopLeft,
                    size = rimSize,
                    style = Stroke(width = rimStroke, cap = StrokeCap.Round),
                )
            } else {
                // Draw slices proportionally along the 240° sweep
                val totalFraction = categoryRimSlices.sumOf { it.fraction.toDouble() }.toFloat().coerceAtLeast(0.001f)
                var curAngle = startAngle

                for (slice in categoryRimSlices) {
                    val rawSweep = (slice.fraction / totalFraction) * sweepAngle
                    if (rawSweep <= 0f) continue

                    val isSelected = selectedCategoryId != null && (slice.categoryId == selectedCategoryId || selectedCategoryId in slice.otherCategoryIds)
                    val isDimmed = selectedCategoryId != null && !isSelected

                    val sliceColor = when {
                        isSelected -> slice.color.copy(alpha = 1.0f)
                        isDimmed -> slice.color.copy(alpha = 0.20f)
                        else -> slice.color
                    }

                    if (isSelected) {
                        // Soft glow aura for highlighted category
                        drawArc(
                            color = slice.color.copy(alpha = 0.45f),
                            startAngle = curAngle,
                            sweepAngle = rawSweep,
                            useCenter = false,
                            topLeft = rimTopLeft,
                            size = rimSize,
                            style = Stroke(width = rimStroke * 2.2f, cap = StrokeCap.Round),
                        )
                    }

                    drawArc(
                        color = sliceColor,
                        startAngle = curAngle,
                        sweepAngle = rawSweep,
                        useCenter = false,
                        topLeft = rimTopLeft,
                        size = rimSize,
                        style = Stroke(
                            width = if (isSelected) rimStroke * 1.25f else rimStroke,
                            cap = StrokeCap.Round,
                        ),
                    )

                    curAngle += rawSweep
                }
            }

            // 3. Pace Notch Index at (1 - daysElapsed / daysInMonth) of the arc
            val paceNotchIndex = ((1f - elapsedFraction.coerceIn(0f, 1f)) * (totalTicks - 1))
                .roundToInt()
                .coerceIn(0, totalTicks - 1)

            // 4. Lit ticks calculation (drains as spending increases)
            // Starts at totalTicks (full) and decreases toward 0.
            // Over budget -> 0 lit ticks.
            val targetLitCount = if (isOverBudget) {
                0
            } else {
                (remainingFraction.coerceIn(0f, 1f) * totalTicks).roundToInt().coerceIn(0, totalTicks)
            }

            val inactiveTickColor = colors.surfaceHigh

            // 5. Draw Ticks with Staggered Spring Lighting
            for (i in 0 until totalTicks) {
                val posRatio = i.toFloat() / (totalTicks - 1).toFloat()
                val angleDeg = startAngle + (posRatio * sweepAngle)
                val angleRad = (angleDeg * PI / 180f).toFloat()

                val cosA = cos(angleRad)
                val sinA = sin(angleRad)

                val pInner = Offset(cx + innerRadius * cosA, cy + innerRadius * sinA)
                val pOuter = Offset(cx + outerRadius * cosA, cy + outerRadius * sinA)

                val isPaceNotch = i == paceNotchIndex

                // Smooth sequential staggered lighting per tick
                val tickStep = if (targetLitCount > 0) {
                    ((animProgress.value * targetLitCount) - i).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val isLit = !isOverBudget && (tickStep > 0f)

                if (isPaceNotch) {
                    // Bright white pace notch with soft luminous aura
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 2.2f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 1.2f,
                        cap = StrokeCap.Round,
                    )
                } else if (isLit) {
                    // Lit tick with soft outer glow underlay and uniform rounded solid tick
                    val alpha = tickStep
                    drawLine(
                        color = animatedStatusColor.copy(alpha = 0.32f * alpha),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 2.0f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = animatedStatusColor.copy(alpha = alpha),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                } else {
                    // Unlit sleek dark slate tick of identical size with rounded caps
                    drawLine(
                        color = inactiveTickColor,
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // 6. Central Hero Typography with Smooth Animated Count-Up
        val displayedAmountText = when {
            isOverBudget -> overAmountText
            reduceMotion -> amountText
            amountMinor != null && amountMinor > 0L -> {
                val currentMinor = (amountMinor * animProgress.value).toLong()
                Money.formatMinorCompact(currentMinor, currencyCode)
            }
            else -> {
                val digits = amountText.filter { it.isDigit() }.toLongOrNull()
                val prefix = amountText.takeWhile { !it.isDigit() }
                if (digits != null && digits > 0L && animProgress.value < 1f) {
                    val currentDigits = (digits * animProgress.value).toLong()
                    "$prefix${String.format(Locale.US, "%,d", currentDigits)}"
                } else {
                    amountText
                }
            }
        }

        val amountFontSize = when {
            displayedAmountText.length > 10 -> 21.sp
            displayedAmountText.length > 8 -> 25.sp
            displayedAmountText.length > 6 -> 28.sp
            else -> 32.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(top = 10.dp, start = 20.dp, end = 20.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onCenterClick?.invoke() },
                ),
        ) {
            Text(
                text = if (isOverBudget) "OVER BUDGET" else "LEFT TO SPEND",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverBudget) colors.spend else colors.textSecondary,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = displayedAmountText,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (isOverBudget) colors.spend else colors.textPrimary,
                fontSize = amountFontSize,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                softWrap = false,
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = budgetText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                fontSize = 12.sp,
            )
        }

        // Small floating pill beside/top of rim showing selected category & percentage
        val selectedSlice = remember(categoryRimSlices, selectedCategoryId) {
            if (selectedCategoryId != null) {
                categoryRimSlices.firstOrNull { it.categoryId == selectedCategoryId || selectedCategoryId in it.otherCategoryIds }
            } else null
        }

        if (selectedSlice != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surface,
                border = BorderStroke(0.8.dp, selectedSlice.color.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(selectedSlice.color, CircleShape),
                    )
                    Text(
                        text = "${selectedSlice.name} · ${(selectedSlice.fraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// PREVIEWS
// ─────────────────────────────────────────────────────────────

private val previewRimPalette = listOf(
    Color(0xB3B0A6F7),
    Color(0xB36FD6C8),
    Color(0xB3D49AEE),
    Color(0xB37FB2F0),
    Color(0x66808088),
)

private val sampleRimSlices = listOf(
    RimSlice(categoryId = 1, name = "Food", fraction = 0.45f, color = previewRimPalette[0]),
    RimSlice(categoryId = 2, name = "Lifestyle", fraction = 0.30f, color = previewRimPalette[1]),
    RimSlice(categoryId = 3, name = "Transport", fraction = 0.15f, color = previewRimPalette[2]),
    RimSlice(categoryId = null, name = "Other", fraction = 0.10f, color = previewRimPalette[4]),
)

@Preview(name = "1. Start of Month", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun StartOfMonthPreview() {
    MoneyishTheme {
        DrainGauge(
            remainingFraction = 0.95f,
            elapsedFraction = 0.03f,
            amountText = "₹6,650",
            budgetText = "of ₹7,000 budget",
            categoryRimSlices = emptyList(),
        )
    }
}

@Preview(name = "2. On Pace", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun OnPacePreview() {
    MoneyishTheme {
        DrainGauge(
            remainingFraction = 0.60f,
            elapsedFraction = 0.40f,
            amountText = "₹4,200",
            budgetText = "of ₹7,000 budget",
            categoryRimSlices = sampleRimSlices,
        )
    }
}

@Preview(name = "3. Low Budget (<15%)", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun LowBudgetPreview() {
    MoneyishTheme {
        DrainGauge(
            remainingFraction = 0.12f,
            elapsedFraction = 0.75f,
            amountText = "₹840",
            budgetText = "of ₹7,000 budget",
            categoryRimSlices = sampleRimSlices,
        )
    }
}

@Preview(name = "4. Over Budget", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun OverBudgetPreview() {
    MoneyishTheme {
        DrainGauge(
            remainingFraction = 0.0f,
            elapsedFraction = 0.80f,
            amountText = "₹0",
            budgetText = "of ₹5,000 budget",
            isOverBudget = true,
            overAmountText = "₹800 over",
            categoryRimSlices = sampleRimSlices,
        )
    }
}

@Preview(
    name = "5. Large Font Accessibility",
    showBackground = true,
    backgroundColor = 0xFF08080B,
    fontScale = 1.5f,
)
@Composable
private fun LargeFontAccessibilityPreview() {
    MoneyishTheme {
        DrainGauge(
            remainingFraction = 0.55f,
            elapsedFraction = 0.40f,
            amountText = "₹3,850",
            budgetText = "of ₹7,000 budget",
            categoryRimSlices = sampleRimSlices,
        )
    }
}

