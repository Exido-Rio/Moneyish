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
)

val DarkMoneyishColors = MoneyishColors(
    background = Color(0xFF0A0A0C),
    surface = Color(0xFF151419),
    surfaceHigh = Color(0xFF1E1E24),
    ctaCream = Color(0xFFF3EDEB),
    onCtaCream = Color(0xFF0A0A0C),
    spend = Color(0xFFFE8B77),
    income = Color(0xFF74DC9D),
    accent = Color(0xFFA99BE8),
    travel = Color(0xFFD7B777),
    glowPurple = Color(0xFF3B3663),
    tabGoals = Color(0xFFC9C0E5),
    tabCaps = Color(0xFFE3D698),
    tabQuit = Color(0xFFBBDAC4),
    textPrimary = Color(0xFFF5F4F6),
    textSecondary = Color(0xFF9A99A2),
    textTertiary = Color(0xFF6E6E76),
    travelBanner = Color(0xFF463E28),
    travelPill = Color(0xFF392B12),
)

val LocalMoneyishColors = staticCompositionLocalOf { DarkMoneyishColors }
