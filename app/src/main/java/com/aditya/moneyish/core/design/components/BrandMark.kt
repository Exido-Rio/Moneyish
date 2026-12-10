package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Canonical geometry and brand color specification shared across
 * [BrandMark], [com.aditya.moneyish.core.design.splash.BrandSplash], and vector resources.
 */
object BrandLogoSpec {
    val MintHighlight = Color(0xFF83EEAC)
    val MintMid = Color(0xFF6AD998)
    val MintDeep = Color(0xFF45C682)
    val InkDark = Color(0xFF0B0E0C)
    val InnerRingColor = Color(0x380B0A0C)
    val TopBevelColor = Color(0x47FFFFFF)

    const val INNER_RING_RATIO = 66f / 80f
    const val INNER_RING_STROKE_RATIO = 3f / 160f
    const val SMALL_TILDE_STROKE_RATIO = 0.115f
    const val LARGE_TILDE_STROKE_RATIO = 0.10f

    fun mintBrush(diameterPx: Float): Brush = Brush.linearGradient(
        colors = listOf(MintHighlight, MintMid, MintDeep),
        start = Offset(diameterPx * 0.12f, diameterPx * 0.08f),
        end = Offset(diameterPx * 0.88f, diameterPx * 0.92f),
    )

    /**
     * Normalized [0..1] cubic Bezier coordinates matching M34,88 C46,56 68,56 80,80 C92,104 114,104 126,72
     * in a 160x160 viewport:
     * [x0, y0, c1x, c1y, c2x, c2y, midX, midY, c3x, c3y, c4x, c4y, xEnd, yEnd]
     */
    fun normalizedTildePoints(): FloatArray = floatArrayOf(
        34f / 160f, 88f / 160f,
        46f / 160f, 56f / 160f,
        68f / 160f, 56f / 160f,
        80f / 160f, 80f / 160f,
        92f / 160f, 104f / 160f,
        114f / 160f, 104f / 160f,
        126f / 160f, 72f / 160f,
    )

    fun buildTildePath(diameterPx: Float): Path {
        val pts = normalizedTildePoints()
        return Path().apply {
            moveTo(pts[0] * diameterPx, pts[1] * diameterPx)
            cubicTo(
                pts[2] * diameterPx,
                pts[3] * diameterPx,
                pts[4] * diameterPx,
                pts[5] * diameterPx,
                pts[6] * diameterPx,
                pts[7] * diameterPx,
            )
            cubicTo(
                pts[8] * diameterPx,
                pts[9] * diameterPx,
                pts[10] * diameterPx,
                pts[11] * diameterPx,
                pts[12] * diameterPx,
                pts[13] * diameterPx,
            )
        }
    }
}

/**
 * The Moneyish mark: minted emerald-mint coin, recessed inner ring, and crisp dark "~" wave.
 * Stays high-contrast in both Light and Dark themes.
 */
@Composable
fun BrandMark(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val diameter = minOf(w, h)
        val center = Offset(w / 2f, h / 2f)
        val radius = diameter / 2f

        // 1. Mint Luster Coin Fill
        drawCircle(
            brush = BrandLogoSpec.mintBrush(diameter),
            radius = radius,
            center = center,
        )

        // 2. Subtle top bevel highlight
        val bevelRadius = radius * 0.965f
        val bevelTopLeft = Offset(center.x - bevelRadius, center.y - bevelRadius)
        drawArc(
            color = BrandLogoSpec.TopBevelColor,
            startAngle = -142f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = bevelTopLeft,
            size = Size(bevelRadius * 2f, bevelRadius * 2f),
            style = Stroke(width = (diameter * 0.018f).coerceAtLeast(1f), cap = StrokeCap.Round),
        )

        // 3. Recessed Inner Ring
        drawCircle(
            color = BrandLogoSpec.InnerRingColor,
            radius = radius * BrandLogoSpec.INNER_RING_RATIO,
            center = center,
            style = Stroke(width = (diameter * BrandLogoSpec.INNER_RING_STROKE_RATIO).coerceAtLeast(1f)),
        )

        // 4. Canonical Moneyish "~" Wave
        val strokeRatio = if (diameter < 96f) {
            BrandLogoSpec.SMALL_TILDE_STROKE_RATIO
        } else {
            BrandLogoSpec.LARGE_TILDE_STROKE_RATIO
        }
        drawPath(
            path = BrandLogoSpec.buildTildePath(diameter),
            color = BrandLogoSpec.InkDark,
            style = Stroke(
                width = diameter * strokeRatio,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
