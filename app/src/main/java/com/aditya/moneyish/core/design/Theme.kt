package com.aditya.moneyish.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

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

@Serializable
enum class GlassAmbientMode {
    MINIMAL_BATTERY,
    LIVE_FLOW,
}

@Serializable
enum class GlassBackdropStyle(val label: String) {
    PURE("Pure"),
    SILK_GLOW("Silk Glow"),
    AURORA("Aurora"),
}

enum class GlassPreset(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    CRYSTAL("Crystal"),
}

@Immutable
@Serializable
data class LiquidGlassConfig(
    val enabled: Boolean = false,
    val vibrancy: Float = 1.25f,
    val blurRadiusDp: Float = 18f,
    val refractionHeightDp: Float = 12f,
    val refractionAmountDp: Float = 24f,
    val chromaticAberration: Boolean = true,
    val depthEffect: Boolean = true,
    val tintOpacity: Float = 0.24f,
    val specularIntensity: Float = 0.80f,
    val ambientMode: GlassAmbientMode = GlassAmbientMode.MINIMAL_BATTERY,
    val backdropStyle: GlassBackdropStyle = GlassBackdropStyle.SILK_GLOW,
) {
    fun clamped(): LiquidGlassConfig = copy(
        vibrancy = vibrancy.coerceIn(0.5f, 1.8f),
        blurRadiusDp = blurRadiusDp.coerceIn(0f, 36f),
        refractionHeightDp = refractionHeightDp.coerceIn(0f, 28f),
        refractionAmountDp = refractionAmountDp.coerceIn(0f, 50f),
        tintOpacity = tintOpacity.coerceIn(0.05f, 0.65f),
        specularIntensity = specularIntensity.coerceIn(0f, 1f),
    )

    companion object {
        fun forPreset(
            preset: GlassPreset,
            enabled: Boolean = true,
            ambientMode: GlassAmbientMode = GlassAmbientMode.MINIMAL_BATTERY,
            backdropStyle: GlassBackdropStyle = GlassBackdropStyle.SILK_GLOW,
        ): LiquidGlassConfig = when (preset) {
            GlassPreset.SUBTLE -> LiquidGlassConfig(
                enabled = enabled,
                vibrancy = 1.10f,
                blurRadiusDp = 14f,
                refractionHeightDp = 8f,
                refractionAmountDp = 12f,
                chromaticAberration = false,
                depthEffect = true,
                tintOpacity = 0.34f,
                specularIntensity = 0.55f,
                ambientMode = ambientMode,
                backdropStyle = backdropStyle,
            )
            GlassPreset.BALANCED -> LiquidGlassConfig(
                enabled = enabled,
                vibrancy = 1.25f,
                blurRadiusDp = 18f,
                refractionHeightDp = 12f,
                refractionAmountDp = 24f,
                chromaticAberration = true,
                depthEffect = true,
                tintOpacity = 0.24f,
                specularIntensity = 0.80f,
                ambientMode = ambientMode,
                backdropStyle = backdropStyle,
            )
            GlassPreset.CRYSTAL -> LiquidGlassConfig(
                enabled = enabled,
                vibrancy = 1.45f,
                blurRadiusDp = 10f,
                refractionHeightDp = 18f,
                refractionAmountDp = 38f,
                chromaticAberration = true,
                depthEffect = true,
                tintOpacity = 0.14f,
                specularIntensity = 1.0f,
                ambientMode = ambientMode,
                backdropStyle = backdropStyle,
            )
        }
    }
}

/**
 * Experimental Liquid Glass UI gate.
 *
 * Kept disabled for the initial public/open-source release while the glass surface pass is
 * refined and scoped strictly to floating chrome (navigation dock, floating action pills, and
 * transient overlays) instead of scrollable content cards and settings lists.
 */
const val LIQUID_GLASS_FEATURE_ENABLED: Boolean = false

val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

@Composable
fun MoneyishTheme(
    themeMode: String = "DARK",
    isLiquidGlassEnabled: Boolean = false,
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(enabled = isLiquidGlassEnabled),
    content: @Composable () -> Unit,
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "SYSTEM" -> systemInDark
        else -> true // "DARK"
    }

    val effectiveConfig = liquidGlassConfig.clamped().copy(
        enabled = LIQUID_GLASS_FEATURE_ENABLED && (isLiquidGlassEnabled || liquidGlassConfig.enabled),
    )
    val colors = if (isDark) DarkMoneyishColors else LightMoneyishColors
    val colorScheme = buildColorScheme(colors, isDark)

    CompositionLocalProvider(
        LocalMoneyishColors provides colors,
        LocalLiquidGlassEnabled provides effectiveConfig.enabled,
        LocalLiquidGlassConfig provides effectiveConfig,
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

    val liquidGlassConfig: LiquidGlassConfig
        @Composable get() = LocalLiquidGlassConfig.current
}
