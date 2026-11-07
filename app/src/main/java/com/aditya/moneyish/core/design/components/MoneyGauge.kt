package com.aditya.moneyish.core.design.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens

/**
 * Circular budget gauge (Canvas, no bitmaps — stays smooth at 60/120fps).
 * Fraction = spent / budget. Color follows the over-budget rules from the
 * Phase 5 spec: under 80% income (mint), 80–100% travel (gold),
 * over 100% spend (coral). Progress animates with a gentle spring.
 *
 * A soft "breathing" halo expands from inside to out behind the ring
 * (2.4s cycle), tinted with the current accent.
 */
@Composable
fun MoneyGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val target = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = MotionTokens.springStandard(),
        label = "gaugeProgress",
    )
    val arcColor = when {
        fraction > 1f -> colors.spend
        fraction >= 0.8f -> colors.travel
        else -> colors.income
    }

    // Breathing halo: 0 → 1 loops; radius grows, alpha fades. Inside-to-out.
    val breathe = rememberInfiniteTransition(label = "breathe")
    val breathPhase by breathe.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "breathePhase",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val diameter = size.minDimension - stroke
            val topLeft = Offset(inset, inset)
            val arcSize = Size(diameter, diameter)
            val halfMin = size.minDimension / 2f

            // Breathing halo (drawn first, behind everything).
            drawCircle(
                color = arcColor.copy(alpha = 0.28f * (1f - breathPhase)),
                radius = halfMin * (0.55f + 0.45f * breathPhase),
                center = Offset(size.width / 2f, size.height / 2f),
            )

            // Track
            drawArc(
                color = colors.surfaceHigh,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // Progress
            if (animated > 0.001f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}
