package com.aditya.moneyish.core.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Motion language: short and crisp (Apple-minimal), no bounce.
 * Screen transitions 220ms, emphasized (gauge/tree draw-ins) 300ms.
 */
object MotionTokens {
    const val DurationShort = 150
    const val DurationBase = 220
    const val DurationEmphasized = 300

    /** Material "emphasized" curve — fast start, gentle settle. */
    val EaseEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Standard ease for small moves. */
    val EaseStandard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    fun <T> short() = tween<T>(DurationShort, easing = EaseStandard)
    fun <T> base() = tween<T>(DurationBase, easing = EaseStandard)
    fun <T> emphasized() = tween<T>(DurationEmphasized, easing = EaseEmphasized)

    /** Gentle spring for drags and gestures; no bounce. */
    fun <T> springStandard(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}
