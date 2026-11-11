package com.aditya.moneyish.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 240° Tachometer segmented arc gauge with position-based coloring:
 * - 0% to 60%: Mint green (#4FE0A9)
 * - 60% to 85%: Amber (#FBBF24)
 * - 85% to 100%: Coral (#FE8B77)
 * - Pace Notch: Distinct bright indicator at calendar elapsed ratio
 * - Over budget: Lights every tick in coral, showing "₹X over"
 */
@Composable
fun SegmentedGauge(
    spentFraction: Float,
    elapsedFraction: Float,
    amountText: String,
    budgetText: String,
    isOverBudget: Boolean = false,
    overAmountText: String = "",
    talkBackDescription: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    height: Dp = Dimens.gaugeHeight,
) {
    val colors = MoneyishTheme.colors
    val target = if (isOverBudget) 1f else spentFraction.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = MotionTokens.springStandard(),
        label = "gaugeProgress",
    )

    val inactiveTickColor = Color(0xFF22222B)
    val paceNotchColor = Color(0xFFFFFFFF)

    val a11yDesc = talkBackDescription ?: if (isOverBudget) {
        "Over budget: $overAmountText. All budget consumed."
    } else {
        "$amountText left of $budgetText. ${(spentFraction * 100).toInt()}% spent, ${(elapsedFraction * 100).toInt()}% of month elapsed."
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(clickableModifier)
            .semantics { contentDescription = a11yDesc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 280.dp, height = height)) {
            val w = size.width
            val h = size.height

            val cx = w / 2f
            val cy = h * 0.58f

            val outerRadius = w * 0.46f
            val innerRadius = outerRadius - 16.dp.toPx()
            val tickWidth = 3.8.dp.toPx()

            val totalTicks = 44
            val startAngle = 150f
            val sweepAngle = 240f

            val paceNotchIndex = (elapsedFraction.coerceIn(0f, 1f) * (totalTicks - 1)).roundToInt()

            for (i in 0 until totalTicks) {
                val posRatio = i.toFloat() / (totalTicks - 1).toFloat()
                val angleDeg = startAngle + (posRatio * sweepAngle)
                val angleRad = (angleDeg * PI / 180f).toFloat()

                val cosA = cos(angleRad)
                val sinA = sin(angleRad)

                val isPaceNotch = i == paceNotchIndex
                val extraOuter = if (isPaceNotch) 3.5.dp.toPx() else 0f
                val extraInner = if (isPaceNotch) -1.5.dp.toPx() else 0f

                val p1 = Offset(cx + (innerRadius + extraInner) * cosA, cy + (innerRadius + extraInner) * sinA)
                val p2 = Offset(cx + (outerRadius + extraOuter) * cosA, cy + (outerRadius + extraOuter) * sinA)

                val isActive = isOverBudget || (posRatio <= animatedProgress)

                // 1. Determine position-based color
                val tickColor = when {
                    isOverBudget -> colors.spend
                    posRatio <= 0.60f -> colors.income
                    posRatio <= 0.85f -> colors.travel
                    else -> colors.spend
                }

                if (isActive) {
                    // Ambient outer glow for illuminated ticks
                    drawLine(
                        color = tickColor.copy(alpha = 0.35f),
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth * 1.8f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = tickColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawLine(
                        color = inactiveTickColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                }

                // Render Pace Notch if not over budget
                if (isPaceNotch && !isOverBudget) {
                    drawLine(
                        color = paceNotchColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth * 1.1f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Central hero typography
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = Dimens.space16),
        ) {
            Text(
                text = if (isOverBudget) "OVER BUDGET" else "LEFT TO SPEND",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverBudget) colors.spend else colors.textSecondary,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(Dimens.space4))
            Text(
                text = if (isOverBudget) overAmountText else amountText,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (isOverBudget) colors.spend else colors.textPrimary,
            )
            Spacer(Modifier.height(Dimens.space4))
            Text(
                text = budgetText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }
}

