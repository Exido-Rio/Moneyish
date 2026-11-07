package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme

/**
 * The Moneyish mark, drawn with tokens: mint disc (income token) with the
 * dark "~" squiggle. Vector-drawn — crisp at any size, no bitmap assets.
 * Tagline: "Your money, lowkey."
 */
@Composable
fun BrandMark(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    val colors = MoneyishTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val inset = w * 0.06f

        drawCircle(color = colors.income, radius = (w - 2 * inset) / 2f, center = Offset(w / 2f, h / 2f))

        val y = h * 0.52f
        val amp = h * 0.22f
        val path = Path().apply {
            moveTo(w * 0.26f, y)
            cubicTo(w * 0.36f, y - amp, w * 0.44f, y - amp, w * 0.50f, y)
            cubicTo(w * 0.56f, y + amp, w * 0.64f, y + amp, w * 0.74f, y)
        }
        drawPath(
            path = path,
            color = colors.onCtaCream,
            style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
