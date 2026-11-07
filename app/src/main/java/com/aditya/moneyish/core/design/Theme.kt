package com.aditya.moneyish.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * Dark-only theme (v1 decision). Semantic tokens are exposed through
 * [MoneyishTheme.colors] for anything Material's colorScheme cannot carry
 * (domain accents like `spend`/`income`/`travel`).
 */
private fun buildColorScheme(t: MoneyishColors) = darkColorScheme(
    primary = t.ctaCream,
    onPrimary = t.onCtaCream,
    primaryContainer = t.surfaceHigh,
    onPrimaryContainer = t.textPrimary,
    secondary = t.accent,
    onSecondary = t.onCtaCream,
    tertiary = t.travel,
    onTertiary = t.onCtaCream,
    background = t.background,
    onBackground = t.textPrimary,
    surface = t.surface,
    onSurface = t.textPrimary,
    surfaceVariant = t.surfaceHigh,
    onSurfaceVariant = t.textSecondary,
    surfaceContainerLowest = t.background,
    surfaceContainerLow = t.surface,
    surfaceContainer = t.surface,
    surfaceContainerHigh = t.surfaceHigh,
    surfaceContainerHighest = t.surfaceHigh,
    error = t.spend,
    onError = t.onCtaCream,
    outline = t.textTertiary,
    outlineVariant = t.surfaceHigh,
    inverseSurface = t.ctaCream,
    inverseOnSurface = t.onCtaCream,
    scrim = Color.Black,
)

private val DarkScheme = buildColorScheme(DarkMoneyishColors)

@Composable
fun MoneyishTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMoneyishColors provides DarkMoneyishColors) {
        MaterialTheme(
            colorScheme = DarkScheme,
            typography = MoneyishTypography,
            shapes = MoneyishShapes,
            content = content,
        )
    }
}

/** Accessor for semantic tokens: `MoneyishTheme.colors.spend` etc. */
object MoneyishTheme {
    val colors: MoneyishColors
        @Composable get() = LocalMoneyishColors.current
}
