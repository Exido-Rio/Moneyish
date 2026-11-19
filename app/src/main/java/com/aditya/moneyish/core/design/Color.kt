package com.aditya.moneyish.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic color tokens — the ONLY colors any composable may reference.
 * No component may use a raw hex.
 *
 * v1 palette (final, confirmed 2026-11-07). Changing the palette is a
 * one-file edit: replace the values in [DarkMoneyishColors] below.
 */
@Immutable
data class MoneyishColors(
    // Surfaces
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    // Primary CTA
    val ctaCream: Color,
    val onCtaCream: Color,
    // Domain accents
    val spend: Color,
    val income: Color,
    val accent: Color,
    val travel: Color,
    val glowPurple: Color,
    // Insights pastel side-tabs
    val tabGoals: Color,
    val tabCaps: Color,
    val tabQuit: Color,
    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // Special travel surfaces
    val travelBanner: Color,
    val travelPill: Color,
    // Drain gauge category rim tokens (non-conflicting with green/amber/red, ~70% opacity)
    val gaugeRimLavender: Color,
    val gaugeRimTeal: Color,
    val gaugeRimOrchid: Color,
    val gaugeRimSky: Color,
    val gaugeRimSand: Color,
    val gaugeRimOther: Color,
    val gaugeRimTrack: Color,
)

val DarkMoneyishColors = MoneyishColors(
    background = Color(0xFF08080B),
    surface = Color(0xFF131318),
    surfaceHigh = Color(0xFF1C1C24),
    ctaCream = Color(0xFF38E588),
    onCtaCream = Color(0xFF06180E),
    spend = Color(0xFFFE8B77),
    income = Color(0xFF34D399),
    accent = Color(0xFFA78BFA),
    travel = Color(0xFFFBBF24),
    glowPurple = Color(0xFF28233C),
    tabGoals = Color(0xFFC9C0E5),
    tabCaps = Color(0xFFE3D698),
    tabQuit = Color(0xFFBBDAC4),
    textPrimary = Color(0xFFF6F6F8),
    textSecondary = Color(0xFF9E9EA8),
    textTertiary = Color(0xFF6B6B76),
    travelBanner = Color(0xFF382E15),
    travelPill = Color(0xFF28200D),
    gaugeRimLavender = Color(0xB3B0A6F7),
    gaugeRimTeal = Color(0xB36FD6C8),
    gaugeRimOrchid = Color(0xB3D49AEE),
    gaugeRimSky = Color(0xB37FB2F0),
    gaugeRimSand = Color(0xB3E4D597),
    gaugeRimOther = Color(0x66808088),
    gaugeRimTrack = Color(0x22808088),
)

val LocalMoneyishColors = staticCompositionLocalOf { DarkMoneyishColors }
