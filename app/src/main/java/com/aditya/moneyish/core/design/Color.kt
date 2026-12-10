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

val LightMoneyishColors = MoneyishColors(
    background = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE5E5EA),
    ctaCream = Color(0xFF10B981),
    onCtaCream = Color(0xFFFFFFFF),
    spend = Color(0xFFEF4444),
    income = Color(0xFF10B981),
    accent = Color(0xFF7C3AED),
    travel = Color(0xFFD97706),
    glowPurple = Color(0xFFF3E8FF),
    tabGoals = Color(0xFF7C3AED),
    tabCaps = Color(0xFFB45309),
    tabQuit = Color(0xFF047857),
    textPrimary = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF636366),
    textTertiary = Color(0xFF8E8E93),
    travelBanner = Color(0xFFFEF3C7),
    travelPill = Color(0xFFFDE68A),
    gaugeRimLavender = Color(0xFF8B5CF6),
    gaugeRimTeal = Color(0xFF14B8A6),
    gaugeRimOrchid = Color(0xFFD946EF),
    gaugeRimSky = Color(0xFF38BDF8),
    gaugeRimSand = Color(0xFFFBBF24),
    gaugeRimOther = Color(0xFF9CA3AF),
    gaugeRimTrack = Color(0xFFE5E7EB),
)

val LocalMoneyishColors = staticCompositionLocalOf { DarkMoneyishColors }
