package com.aditya.moneyish.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-precision tachometer / speedometer segmented tick arch gauge.
 * Replaces the generic circular donut with radiating neon-lit segments.
 */
@Composable
fun TachometerArchGauge(
    fraction: Float,
    amountText: String,
    budgetText: String,
    statusText: String,
    isOverBudget: Boolean = false,
    modifier: Modifier = Modifier,
    height: Dp = 230.dp,
) {
    val colors = MoneyishTheme.colors
    val targetFraction = fraction.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = MotionTokens.springStandard(),
        label = "tachometerProgress",
    )

    // Color gradient / state
    val activeColor = when {
        isOverBudget -> colors.spend
        fraction >= 0.85f -> colors.travel
        else -> colors.income
    }
    val inactiveColor = Color(0xFF22222B)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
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

                for (i in 0 until totalTicks) {
                    val progressRatio = i.toFloat() / (totalTicks - 1).toFloat()
                    val angleDeg = startAngle + (progressRatio * sweepAngle)
                    val angleRad = (angleDeg * PI / 180f).toFloat()

                    val cosA = cos(angleRad)
                    val sinA = sin(angleRad)

                    val p1 = Offset(cx + innerRadius * cosA, cy + innerRadius * sinA)
                    val p2 = Offset(cx + outerRadius * cosA, cy + outerRadius * sinA)

                    val isActive = progressRatio <= animatedProgress

                    // Soft ambient glow for active ticks
                    if (isActive) {
                        drawLine(
                            color = activeColor.copy(alpha = 0.35f),
                            start = p1,
                            end = p2,
                            strokeWidth = tickWidth * 1.8f,
                            cap = StrokeCap.Round,
                        )
                    }

                    drawLine(
                        color = if (isActive) activeColor else inactiveColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Central typography inside the dome
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(
                    text = "LEFT TO SPEND",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isOverBudget) colors.spend else colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = budgetText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }

        // Pacing status pill
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceHigh,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(activeColor, CircleShape),
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

