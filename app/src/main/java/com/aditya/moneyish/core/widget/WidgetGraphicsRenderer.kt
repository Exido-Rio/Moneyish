package com.aditya.moneyish.core.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.roundToInt

object WidgetGraphicsRenderer {

    // Multi-stop gradient stops matching tokens spec:
    // 0.00 #3346F0, 0.17 #2E62EB, 0.30 #16A5C2, 0.45 #12A07A, 0.62 #139A68, 0.76 #5B34E6, 0.90 #F0561C, 1.00 #F0561C
    private val GRADIENT_STOPS = floatArrayOf(0.00f, 0.17f, 0.30f, 0.45f, 0.62f, 0.76f, 0.90f, 1.00f)
    private val GRADIENT_COLORS = intArrayOf(
        Color.parseColor("#3346F0"),
        Color.parseColor("#2E62EB"),
        Color.parseColor("#16A5C2"),
        Color.parseColor("#12A07A"),
        Color.parseColor("#139A68"),
        Color.parseColor("#5B34E6"),
        Color.parseColor("#F0561C"),
        Color.parseColor("#F0561C"),
    )

    fun interpolateGradientColor(t: Float): Int {
        val clamped = t.coerceIn(0f, 1f)
        for (i in 0 until GRADIENT_STOPS.size - 1) {
            val s0 = GRADIENT_STOPS[i]
            val s1 = GRADIENT_STOPS[i + 1]
            if (clamped in s0..s1) {
                val ratio = if (s1 > s0) (clamped - s0) / (s1 - s0) else 0f
                return blendColors(GRADIENT_COLORS[i], GRADIENT_COLORS[i + 1], ratio)
            }
        }
        return GRADIENT_COLORS.last()
    }

    /**
     * Renders the 22-bar fan gauge for Left to Spend (2x2).
     * 180 degrees arc from left horizontal to right horizontal, outer radius 62dp, inner radius 0.56 x outer radius.
     */
    fun renderLeftToSpendGaugeBitmap(
        context: Context,
        spentPaise: Long,
        budgetPaise: Long,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val outerRadiusDp = 80f
        val outerRadiusPx = outerRadiusDp * density
        val innerRadiusPx = 0.56f * outerRadiusPx

        val widthPx = (2f * outerRadiusPx).roundToInt()
        val heightPx = (outerRadiusPx + 4f * density).roundToInt()
        val cx = widthPx / 2f
        val cy = outerRadiusPx // baseline of the 180-deg semicircle

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val totalBars = 22
        val fraction = if (budgetPaise > 0) spentPaise.toFloat() / budgetPaise.toFloat() else 1f
        val isOver = spentPaise >= budgetPaise || budgetPaise <= 0
        val litBars = if (isOver) totalBars else (totalBars * fraction.coerceIn(0f, 1f)).roundToInt()

        // Angular width: about 0.74 x the step
        val barAngularWidth = 0.74f * (180f / totalBars)
        val stepDeg = (180f - barAngularWidth) / (totalBars - 1)

        val halfAngleRad = Math.toRadians((barAngularWidth / 2.0)).toFloat()
        val innerHalfW = innerRadiusPx * kotlin.math.tan(halfAngleRad)
        val outerHalfW = outerRadiusPx * kotlin.math.tan(halfAngleRad)

        // Base wedge path pointing straight up from (cx, cy)
        val wedgePath = Path().apply {
            moveTo(cx - innerHalfW, cy - innerRadiusPx)
            lineTo(cx - outerHalfW, cy - outerRadiusPx + outerHalfW)
            arcTo(
                RectF(
                    cx - outerHalfW,
                    cy - outerRadiusPx,
                    cx + outerHalfW,
                    cy - outerRadiusPx + 2f * outerHalfW,
                ),
                180f,
                180f,
                false,
            )
            lineTo(cx + innerHalfW, cy - innerRadiusPx)
            close()
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val unlitBaseColor = Color.parseColor("#3B3A40")

        for (i in 0 until totalBars) {
            val angleDeg = 180f - (barAngularWidth / 2f) - (i * stepDeg)
            val isLit = i < litBars

            val baseColor = if (isLit) {
                val t = if (litBars > 1) i.toFloat() / (litBars - 1) else 0f
                interpolateGradientColor(t)
            } else {
                unlitBaseColor
            }

            // Opacity along bar: 5% at inner end, easing to 100% by 62% of length (smoothstep)
            val color0 = setAlpha(baseColor, 0.05f)
            val color25 = setAlpha(baseColor, 0.28f)
            val color50 = setAlpha(baseColor, 0.80f)
            val color62 = setAlpha(baseColor, 1.00f)
            val color100 = setAlpha(baseColor, 1.00f)

            paint.shader = LinearGradient(
                cx,
                cy - innerRadiusPx,
                cx,
                cy - outerRadiusPx,
                intArrayOf(color0, color25, color50, color62, color100),
                floatArrayOf(0.00f, 0.25f, 0.50f, 0.62f, 1.00f),
                Shader.TileMode.CLAMP,
            )

            val rotationDeg = 90f - angleDeg
            canvas.save()
            canvas.rotate(rotationDeg, cx, cy)
            canvas.drawPath(wedgePath, paint)
            canvas.restore()
        }

        return bitmap
    }

    /**
     * Renders the 26-bar segmented horizontal meter for Remaining + Next Bill (4x2).
     * 26 bars, each 3.2dp wide with a 2.6dp gap, 22dp tall, fully rounded.
     */
    fun renderSegmentedBarBitmap(
        context: Context,
        spentPaise: Long,
        budgetPaise: Long,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val totalBars = 26
        val barWidthPx = 3.6f * density
        val barGapPx = 2.4f * density
        val barHeightPx = 28f * density
        val cornerRadiusPx = barWidthPx / 2f // fully rounded

        val widthPx = ((totalBars * 3.6f + (totalBars - 1) * 2.4f) * density).roundToInt()
        val heightPx = barHeightPx.roundToInt()

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val fraction = if (budgetPaise > 0) spentPaise.toFloat() / budgetPaise.toFloat() else 1f
        val isOver = spentPaise >= budgetPaise || budgetPaise <= 0
        val litBars = if (isOver) totalBars else (totalBars * fraction.coerceIn(0f, 1f)).roundToInt()
        val unlitColor = Color.parseColor("#2A2A31")

        for (i in 0 until totalBars) {
            val left = i * (barWidthPx + barGapPx)
            val right = left + barWidthPx
            val top = 0f
            val bottom = barHeightPx

            val isLit = i < litBars
            val color = if (isLit) {
                val t = if (litBars > 1) i.toFloat() / (litBars - 1) else 0f
                interpolateGradientColor(t)
            } else {
                unlitColor
            }
            paint.color = color
            canvas.drawRoundRect(left, top, right, bottom, cornerRadiusPx, cornerRadiusPx, paint)
        }

        return bitmap
    }

    /**
     * Renders the Goal radial bar ring with soft glow and head indicator.
     */
    fun renderGoalRingBitmap(
        context: Context,
        outerRadiusDp: Float,  // 47f for 4x2, 38f for 2x2
        totalBars: Int,        // 44 for 4x2, 40 for 2x2
        progress: Float,       // saved / target
        isComplete: Boolean = false,
        glowRadiusDp: Float,   // 72f for 4x2, 58f for 2x2
        bitmapWidthDp: Float,  // 128f for 4x2, 100f for 2x2
        bitmapHeightDp: Float, // 128f for 4x2, 100f for 2x2
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val widthPx = (bitmapWidthDp * density).roundToInt()
        val heightPx = (bitmapHeightDp * density).roundToInt()
        val cx = widthPx / 2f
        val cy = heightPx / 2f

        val outerRadiusPx = outerRadiusDp * density
        val innerRadiusPx = 0.66f * outerRadiusPx
        val glowRadiusPx = glowRadiusDp * density

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Soft radial glow behind the ring
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                glowRadiusPx,
                intArrayOf(
                    Color.parseColor("#4D8B5CF6"), // ~30% alpha of #8B5CF6
                    Color.parseColor("#208B5CF6"),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0.0f, 0.65f, 1.0f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, glowRadiusPx, glowPaint)

        // 2. Bar geometry calculation
        val litBars = if (isComplete || progress >= 1f) {
            totalBars
        } else {
            (totalBars * progress.coerceIn(0f, 1f)).roundToInt()
        }

        val stepDeg = 360f / totalBars
        val barAngularWidth = 0.68f * stepDeg
        val halfAngleRad = Math.toRadians((barAngularWidth / 2.0)).toFloat()
        val innerHalfW = innerRadiusPx * kotlin.math.tan(halfAngleRad)
        val normalOuterHalfW = outerRadiusPx * kotlin.math.tan(halfAngleRad)

        val headExtraRadiusPx = 4f * density
        val headOuterRadiusPx = outerRadiusPx + headExtraRadiusPx
        val headOuterHalfW = headOuterRadiusPx * kotlin.math.tan(halfAngleRad)

        // Normal wedge path pointing straight up
        val normalPath = Path().apply {
            moveTo(cx - innerHalfW, cy - innerRadiusPx)
            lineTo(cx - normalOuterHalfW, cy - outerRadiusPx + normalOuterHalfW)
            arcTo(
                RectF(
                    cx - normalOuterHalfW,
                    cy - outerRadiusPx,
                    cx + normalOuterHalfW,
                    cy - outerRadiusPx + 2f * normalOuterHalfW,
                ),
                180f,
                180f,
                false,
            )
            lineTo(cx + innerHalfW, cy - innerRadiusPx)
            close()
        }

        // Head bar wedge path (4dp longer outward)
        val headPath = Path().apply {
            moveTo(cx - innerHalfW, cy - innerRadiusPx)
            lineTo(cx - headOuterHalfW, cy - headOuterRadiusPx + headOuterHalfW)
            arcTo(
                RectF(
                    cx - headOuterHalfW,
                    cy - headOuterRadiusPx,
                    cx + headOuterHalfW,
                    cy - headOuterRadiusPx + 2f * headOuterHalfW,
                ),
                180f,
                180f,
                false,
            )
            lineTo(cx + innerHalfW, cy - innerRadiusPx)
            close()
        }

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val unlitColor = 0xE62A2A33.toInt() // #2A2A33 at 90% opacity
        val violetStart = Color.parseColor("#5B34E6")
        val violetEnd = Color.parseColor("#C9A7FF")
        val headTipColor = Color.parseColor("#EADFFF")

        for (i in 0 until totalBars) {
            val angleDeg = -90f + (i + 0.5f) * stepDeg
            val isLit = i < litBars
            val isHead = isLit && (i == litBars - 1)

            if (!isLit) {
                barPaint.shader = null
                barPaint.color = unlitColor
                canvas.save()
                canvas.rotate(angleDeg + 90f, cx, cy)
                canvas.drawPath(normalPath, barPaint)
                canvas.restore()
            } else {
                val t = if (litBars > 1) i.toFloat() / (litBars - 1) else 1f
                val baseColor = blendColors(violetStart, violetEnd, t)
                val startAlphaColor = setAlpha(baseColor, 0.22f)
                val endColor = if (isHead) headTipColor else setAlpha(baseColor, 1.0f)

                val barOuterR = if (isHead) headOuterRadiusPx else outerRadiusPx
                barPaint.shader = LinearGradient(
                    cx,
                    cy - innerRadiusPx,
                    cx,
                    cy - barOuterR,
                    startAlphaColor,
                    endColor,
                    Shader.TileMode.CLAMP,
                )

                canvas.save()
                canvas.rotate(angleDeg + 90f, cx, cy)
                canvas.drawPath(if (isHead) headPath else normalPath, barPaint)
                canvas.restore()
            }
        }

        return bitmap
    }

    /**
     * Renders the Bill Cap meter: 22 vertical rounded bars.
     * Width 3.8dp, gap 2.4dp, height 26dp.
     * Lit bars run from amber #F5A524 to coral #FF7A6B.
     */
    fun renderCapMeterBitmap(
        context: Context,
        usedFraction: Float, // spent / limit
        isOverCap: Boolean = false,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val barWidthPx = 3.8f * density
        val barGapPx = 2.4f * density
        val barHeightPx = 26f * density
        val cornerRadiusPx = barWidthPx / 2f

        val totalBars = 22
        val widthPx = ((totalBars * 3.8f + (totalBars - 1) * 2.4f) * density).roundToInt()
        val heightPx = barHeightPx.roundToInt()

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val litBars = if (isOverCap || usedFraction >= 1f) {
            totalBars
        } else {
            (totalBars * usedFraction.coerceIn(0f, 1f)).roundToInt()
        }

        val unlitColor = Color.parseColor("#2A2A31")
        val amberColor = Color.parseColor("#F5A524")
        val coralColor = Color.parseColor("#FF7A6B")

        for (i in 0 until totalBars) {
            val left = i * (barWidthPx + barGapPx)
            val right = left + barWidthPx
            val top = 0f
            val bottom = barHeightPx

            val isLit = i < litBars
            val color = when {
                isOverCap -> coralColor
                !isLit -> unlitColor
                else -> {
                    val t = if (litBars > 1) i.toFloat() / (litBars - 1) else 0f
                    blendColors(amberColor, coralColor, t)
                }
            }
            paint.color = color
            canvas.drawRoundRect(left, top, right, bottom, cornerRadiusPx, cornerRadiusPx, paint)
        }

        return bitmap
    }

    /**
     * Renders a 64 x 6dp mini progress bar with rounded corners for the Focus list.
     */
    fun renderMiniProgressBar(
        context: Context,
        fraction: Float,
        fillColor: Int,
        widthDp: Float = 64f,
        heightDp: Float = 6f,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val widthPx = (widthDp * density).roundToInt()
        val heightPx = (heightDp * density).roundToInt()
        val cornerRadiusPx = heightPx / 2f

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Track background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#2A2A31")
        }
        canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), cornerRadiusPx, cornerRadiusPx, bgPaint)

        // Progress fill
        val filledPx = (widthPx * fraction.coerceIn(0f, 1f)).roundToInt()
        if (filledPx > 0) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            val minWidth = cornerRadiusPx * 2f
            val drawW = maxOf(filledPx.toFloat(), minWidth).coerceAtMost(widthPx.toFloat())
            canvas.drawRoundRect(0f, 0f, drawW, heightPx.toFloat(), cornerRadiusPx, cornerRadiusPx, fillPaint)
        }

        return bitmap
    }

    private fun blendColors(colorStart: Int, colorEnd: Int, ratio: Float): Int {
        val rClamp = ratio.coerceIn(0f, 1f)
        val inverse = 1f - rClamp
        val a = (Color.alpha(colorStart) * inverse + Color.alpha(colorEnd) * rClamp).toInt()
        val r = (Color.red(colorStart) * inverse + Color.red(colorEnd) * rClamp).toInt()
        val g = (Color.green(colorStart) * inverse + Color.green(colorEnd) * rClamp).toInt()
        val b = (Color.blue(colorStart) * inverse + Color.blue(colorEnd) * rClamp).toInt()
        return Color.argb(a, r, g, b)
    }

    private fun setAlpha(color: Int, alphaFraction: Float): Int {
        val alpha = (255 * alphaFraction.coerceIn(0f, 1f)).roundToInt()
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }
}
