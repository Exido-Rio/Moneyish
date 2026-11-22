package com.aditya.moneyish.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import kotlin.math.roundToInt

// Gauge stops specified by mockup:
// 0.00 #3346F0, 0.17 #2E62EB, 0.30 #16A5C2, 0.45 #12A07A, 0.62 #139A68, 0.76 #5B34E6, 0.90 #F0561C, 1.00 #F0561C
private val GaugeColorStops = listOf(
    0.00f to Color(0xFF3346F0),
    0.17f to Color(0xFF2E62EB),
    0.30f to Color(0xFF16A5C2),
    0.45f to Color(0xFF12A07A),
    0.62f to Color(0xFF139A68),
    0.76f to Color(0xFF5B34E6),
    0.90f to Color(0xFFF0561C),
    1.00f to Color(0xFFF0561C),
)

private val UnspentBarColor = Color(0xFF3B3A40)
private val CoralPaceColor = Color(0xFFFF7A6B)
private val MintPaceColor = Color(0xFF2ED8A3)

private fun interpolateGaugeColor(t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    for (i in 0 until GaugeColorStops.size - 1) {
        val (p1, c1) = GaugeColorStops[i]
        val (p2, c2) = GaugeColorStops[i + 1]
        if (clamped in p1..p2) {
            val localT = if (p2 > p1) (clamped - p1) / (p2 - p1) else 0f
            return lerp(c1, c2, localT)
        }
    }
    return GaugeColorStops.last().second
}

/**
 * 180° Radial Fan Gauge matching home-redesign-v5.png:
 * - 34 radial bars spanning 180 degrees from left horizontal to right horizontal.
 * - Outer radius = 148dp, inner radius = 0.56 * outer radius (~82.9dp).
 * - Constant angular width ~4.1°, gap ~1.23°, rounded outer end (radius ~5dp).
 * - Radial fade along bar: 100% on outer ~40%, smoothstep easing to ~4% at inner end.
 * - Gradient stops along arc for spent bars; unspent bars are #3B3A40.
 * - Center text shows "Spent", currency symbol, and amount with tabular figures.
 * - Bottom row: left percentage, center pace pill, right limit text.
 */
@Composable
fun RadialFanGauge(
    spentMinor: Long,
    limitMinor: Long,
    currencySymbol: String,
    spentText: String,
    limitText: String,
    isOverPace: Boolean,
    isOverBudget: Boolean,
    overAmountText: String,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    outerRadius: Dp = 148.dp,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    val totalBars = 34
    val density = LocalDensity.current
    val outerRadiusPx = with(density) { outerRadius.toPx() }
    val innerRadiusPx = outerRadiusPx * 0.56f

    val unspentBarColor = if (isDark) UnspentBarColor else colors.surfaceHigh
    val centerLabelColor = if (isDark) Color(0xFFA9A9B2) else colors.textSecondary
    val centerCurrencyColor = if (isDark) Color(0xFFB9B9C3) else colors.textSecondary
    val centerAmountColor = if (isDark) Color(0xFFF2F2F4) else colors.textPrimary
    val overAmountColor = if (isDark) CoralPaceColor else colors.spend
    val bottomLabelColor = if (isDark) Color(0xFF9A9AA3) else colors.textSecondary

    // Fraction calculation
    val spentFraction = if (limitMinor > 0L) {
        (spentMinor.toFloat() / limitMinor.toFloat()).coerceAtLeast(0f)
    } else 0f
    val spentPct = (spentFraction * 100f).roundToInt()

    val targetSpentBars = when {
        isOverBudget -> totalBars
        limitMinor > 0L -> (spentFraction * totalBars).roundToInt().coerceIn(0, totalBars)
        else -> 0
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(targetSpentBars) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500),
        )
    }

    val activeSpentBars = (targetSpentBars * animProgress.value).roundToInt().coerceIn(0, totalBars)

    // Gauge height: outerRadius (148dp) + spacing (36dp) + bottom labels height (~28dp) = ~212dp
    val totalHeight = outerRadius + 64.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight),
        contentAlignment = Alignment.TopCenter,
    ) {
        // 1. Radial fan Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(outerRadius + 8.dp),
        ) {
            val cx = size.width / 2f
            val cy = outerRadiusPx // Center point baseline of the 180° arc

            // 34 bars spanning from 180° (left) to 0° (right)
            val barAngularWidth = 4.1f
            val stepDeg = (180f - barAngularWidth) / 33f // ~5.33° per step, gap ~1.23°

            val halfAngleRad = Math.toRadians((barAngularWidth / 2f).toDouble()).toFloat()
            val innerHalfW = innerRadiusPx * kotlin.math.tan(halfAngleRad)
            val outerHalfW = outerRadiusPx * kotlin.math.tan(halfAngleRad) // ~5.3dp radius

            // Base wedge path pointing straight up from inner to outer radius
            val wedgePath = Path().apply {
                moveTo(cx - innerHalfW, cy - innerRadiusPx)
                lineTo(cx - outerHalfW, cy - outerRadiusPx + outerHalfW)
                arcTo(
                    rect = Rect(
                        left = cx - outerHalfW,
                        top = cy - outerRadiusPx,
                        right = cx + outerHalfW,
                        bottom = cy - outerRadiusPx + 2f * outerHalfW,
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(cx + innerHalfW, cy - innerRadiusPx)
                close()
            }

            for (i in 0 until totalBars) {
                // Angle starts at ~178° on left and sweeps to ~2° on right
                val angleDeg = 180f - (barAngularWidth / 2f) - (i * stepDeg)
                val isSpent = i < activeSpentBars

                val barColor = if (isSpent) {
                    val t = if (activeSpentBars > 1) {
                        i.toFloat() / (activeSpentBars - 1).toFloat()
                    } else 0f
                    interpolateGaugeColor(t)
                } else {
                    unspentBarColor
                }

                // Radial fade: full opacity on outer ~40%, easing to ~4% at inner end
                val radialBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to barColor.copy(alpha = 0.04f),
                        0.56f to barColor.copy(alpha = 0.04f),
                        0.74f to barColor.copy(alpha = 0.40f),
                        0.84f to barColor.copy(alpha = 0.88f),
                        1.00f to barColor.copy(alpha = 1.00f),
                    ),
                    center = Offset(cx, cy),
                    radius = outerRadiusPx,
                )

                withTransform({
                    // Rotate so the bar drawn pointing up is placed at angleDeg
                    rotate(degrees = 90f - angleDeg, pivot = Offset(cx, cy))
                }) {
                    drawPath(path = wedgePath, brush = radialBrush)
                }
            }
        }

        // 2. Centre typography: "Spent", currency symbol, and amount
        // Number baseline rests exactly on the fan's centre line (y = outerRadius)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .offset(y = outerRadius - 76.dp)
                .clickable(onClick = onCenterClick),
        ) {
            Text(
                text = "Spent",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = centerLabelColor,
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = currencySymbol,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = centerCurrencyColor,
                    modifier = Modifier.padding(bottom = 6.dp, end = 2.dp),
                )
                Text(
                    text = spentText,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 42.sp,
                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                        color = centerAmountColor,
                    ),
                )
            }

            if (isOverBudget && overAmountText.isNotBlank()) {
                Text(
                    text = overAmountText,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                        color = overAmountColor,
                    ),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        // 3. Bottom metric ends & status pill (36dp below baseline)
        Row(
            modifier = Modifier
                .offset(y = outerRadius + 24.dp)
                .width(outerRadius * 2)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left end text: "98% spent"
            Text(
                text = "$spentPct% spent",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = bottomLabelColor,
            )

            // Centered pace status pill (28dp tall)
            val pillColor = if (isOverPace) CoralPaceColor else MintPaceColor
            val pillText = if (isOverPace) "Over pace" else "On track"

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = pillColor.copy(alpha = if (isDark) 0.14f else 0.12f),
                border = androidx.compose.foundation.BorderStroke(1.dp, pillColor.copy(alpha = if (isDark) 0.40f else 0.30f)),
                modifier = Modifier.height(28.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(3.6.dp)
                            .clip(CircleShape)
                            .background(pillColor),
                    )
                    Text(
                        text = pillText,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (isDark) Color.White else colors.textPrimary,
                    )
                }
            }

            // Right end text: "₹7,500 limit"
            Text(
                text = "$limitText limit",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = bottomLabelColor,
            )
        }
    }
}
