package com.aditya.moneyish.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private fun buildColorScheme(t: MoneyishColors, isDark: Boolean) = if (isDark) {
    darkColorScheme(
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
} else {
    lightColorScheme(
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
}

val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

@Composable
fun MoneyishTheme(
    themeMode: String = "DARK",
    isLiquidGlassEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "SYSTEM" -> systemInDark
        else -> true // "DARK"
    }

    val colors = if (isDark) DarkMoneyishColors else LightMoneyishColors
    val colorScheme = buildColorScheme(colors, isDark)

    CompositionLocalProvider(
        LocalMoneyishColors provides colors,
        LocalLiquidGlassEnabled provides isLiquidGlassEnabled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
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

    val isLiquidGlassEnabled: Boolean
        @Composable get() = LocalLiquidGlassEnabled.current
}
