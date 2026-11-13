package com.aditya.moneyish.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class CategoryArcSlice(
    val categoryId: Long,
    val name: String,
    val amountMinor: Long,
    val color: Color,
)

@Composable
fun PremiumFanGauge(
    spentFraction: Float,
    elapsedFraction: Float,
    amountText: String,
    budgetText: String,
    categorySlices: List<CategoryArcSlice>,
    selectedCategoryId: Long? = null,
    isOverBudget: Boolean = false,
    overAmountText: String = "",
    talkBackDescription: String? = null,
    onCenterClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    height: Dp = 185.dp,
) {
    val colors = MoneyishTheme.colors

    // Smooth entry sweep animation
    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        )
    }

    val targetProgress = if (isOverBudget) 1f else spentFraction.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "targetProgress",
    )

    val currentFill = animatedProgress * sweepProgress.value

    // Status color for subtle ambient glow
    val statusColor = when {
        isOverBudget -> colors.spend
        spentFraction > elapsedFraction + 0.15f -> colors.spend
        spentFraction > elapsedFraction -> colors.travel
        else -> colors.income
    }

    val animatedGlowColor by animateColorAsState(
        targetValue = statusColor,
        animationSpec = tween(durationMillis = 400),
        label = "animatedGlowColor",
    )

    val a11yDesc = talkBackDescription ?: if (isOverBudget) {
        "Over budget: $overAmountText."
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
            val h = size.height

            val cx = w / 2f
            val cy = 114.dp.toPx()

            val outerRadius = 104.dp.toPx()
            val tickWidth = 4.8.dp.toPx()

            val totalTicks = 44
            val startAngle = 150f
            val sweepAngle = 240f

            // 1. Ambient Radial Pace Glow behind the fan
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedGlowColor.copy(alpha = 0.14f),
                        animatedGlowColor.copy(alpha = 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = outerRadius * 1.15f,
                ),
                radius = outerRadius * 1.15f,
                center = Offset(cx, cy),
            )

            // Pace marker index anchoring the elapsed days of the month (e.g. Day 12 / 30 = tick 17)
            val paceIndex = (elapsedFraction * (totalTicks - 1)).roundToInt().coerceIn(0, totalTicks - 1)

            // Month-days proportional filling math:
            // Fill bars across the elapsed month portion (pace marker) so gauge has a rich multi-color fan,
            // or extend further if spending has blown past the calendar pace.
            val budgetSpentTicks = if (spentFraction > 0f) {
                (currentFill * totalTicks).roundToInt().coerceAtLeast(1)
            } else {
                0
            }
            val targetPaceTicks = (paceIndex * sweepProgress.value).roundToInt()
            val totalFillTicks = if (spentFraction <= 0f) {
                0
            } else {
                maxOf(budgetSpentTicks, targetPaceTicks).coerceIn(categorySlices.size, totalTicks)
            }

            // Distribute active ticks across categories by their percentage of spend till date
            val totalCategorySpend = categorySlices.sumOf { it.amountMinor }.coerceAtLeast(1L)
            val sliceForTickMap: Map<Int, CategoryArcSlice> = if (categorySlices.isEmpty() || totalFillTicks == 0) {
                emptyMap()
            } else if (totalFillTicks <= categorySlices.size) {
                (0 until totalFillTicks).associateWith { i -> categorySlices[i] }
            } else {
                val numCats = categorySlices.size
                val extraTicks = totalFillTicks - numCats
                val extras = categorySlices.map { slice ->
                    ((slice.amountMinor.toFloat() / totalCategorySpend.toFloat()) * extraTicks).roundToInt()
                }.toMutableList()

                var currentExtraSum = extras.sum()
                var adjIdx = 0
                while (currentExtraSum < extraTicks) {
                    extras[adjIdx % extras.size]++
                    currentExtraSum++
                    adjIdx++
                }
                while (currentExtraSum > extraTicks && extras.any { it > 0 }) {
                    val maxIdx = extras.indexOfFirst { it == extras.maxOrNull() }
                    if (extras[maxIdx] > 0) {
                        extras[maxIdx]--
                        currentExtraSum--
                    } else break
                }

                val mapping = mutableMapOf<Int, CategoryArcSlice>()
                var currentTick = 0
                for (catIdx in categorySlices.indices) {
                    val count = 1 + extras[catIdx]
                    repeat(count) {
                        if (currentTick < totalFillTicks) {
                            mapping[currentTick] = categorySlices[catIdx]
                            currentTick++
                        }
                    }
                }
                mapping
            }

            val peakLength = 25.5.dp.toPx()
            val minLength = 12.5.dp.toPx()
            val paceNeedleLength = 27.0.dp.toPx()
            val baseLeftLength = 20.5.dp.toPx()

            for (i in 0 until totalTicks) {
                val posRatio = i.toFloat() / (totalTicks - 1).toFloat()
                val angleDeg = startAngle + (posRatio * sweepAngle)
                val angleRad = (angleDeg * PI / 180f).toFloat()

                val cosA = cos(angleRad)
                val sinA = sin(angleRad)

                // Dynamic Pulsa Tapering:
                // Active side and pace marker are noticeably longer, extending deeper inward toward the center amount.
                // Right inactive side smoothly tapers down to short slate ticks.
                val length = when {
                    i == paceIndex -> paceNeedleLength
                    i < paceIndex -> {
                        val progress = i.toFloat() / paceIndex.coerceAtLeast(1)
                        baseLeftLength + (peakLength - baseLeftLength) * progress
                    }
                    else -> {
                        val rightProgress = (i - paceIndex).toFloat() / (totalTicks - 1 - paceIndex).coerceAtLeast(1)
                        val t = rightProgress.coerceIn(0f, 1f)
                        val taper = (1f - t) * (1f - t)
                        minLength + (peakLength - minLength) * taper
                    }
                }

                val pInner = Offset(cx + (outerRadius - length) * cosA, cy + (outerRadius - length) * sinA)
                val pOuter = Offset(cx + outerRadius * cosA, cy + outerRadius * sinA)

                if (i == paceIndex) {
                    // White Pace Needle: Anchors the "On pace" calendar marker
                    // Slightly longer and thicker with a soft luminous white aura glow
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 2.5f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 1.35f,
                        cap = StrokeCap.Round,
                    )
                } else if (i < totalFillTicks) {
                    // Active colored category tick with smooth multi-color jewel glow
                    val sliceForTick = sliceForTickMap[i] ?: categorySlices.firstOrNull()

                    val rawColor = if (isOverBudget) {
                        colors.spend
                    } else {
                        sliceForTick?.color ?: colors.income
                    }

                    val isEmphasized = (selectedCategoryId == null || sliceForTick?.categoryId == selectedCategoryId)
                    val tickColor = if (isEmphasized) rawColor else rawColor.copy(alpha = 0.22f)
                    val glowAlpha = if (isEmphasized) 0.38f else 0.05f

                    // Soft glow underlay in that category's distinct jewel color
                    drawLine(
                        color = tickColor.copy(alpha = glowAlpha),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth * 2.4f,
                        cap = StrokeCap.Round,
                    )
                    // Solid rounded tick
                    drawLine(
                        color = tickColor,
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                } else {
                    // Inactive sleek dark slate tick smoothly tapering down
                    drawLine(
                        color = Color(0xFF22212C),
                        start = pInner,
                        end = pOuter,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // 2. Central Hero Typography (Clean, polished, matching Pulsa)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(top = 10.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onCenterClick?.invoke() },
                ),
        ) {
            Text(
                text = if (isOverBudget) "OVER BUDGET" else "LEFT TO SPEND",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverBudget) colors.spend else Color(0xFF9E9EA8),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = if (isOverBudget) overAmountText else amountText,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (isOverBudget) colors.spend else Color(0xFFF6F6F8),
                fontSize = 32.sp,
                letterSpacing = (-0.5).sp,
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = budgetText,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8E8E9A),
                fontSize = 12.sp,
            )
        }
    }
}
