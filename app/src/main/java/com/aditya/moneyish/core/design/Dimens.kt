package com.aditya.moneyish.core.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized spacing, radii, and component sizing tokens for Moneyish.
 * Avoid raw dp literals in feature composables.
 */
object Dimens {
    // Spacing
    val space2: Dp = 2.dp
    val space4: Dp = 4.dp
    val space6: Dp = 6.dp
    val space8: Dp = 8.dp
    val space10: Dp = 10.dp
    val space12: Dp = 12.dp
    val space14: Dp = 14.dp
    val space16: Dp = 16.dp
    val space18: Dp = 18.dp
    val space20: Dp = 20.dp
    val space24: Dp = 24.dp
    val space32: Dp = 32.dp

    // Corner Radii
    val radiusSm: Dp = 10.dp
    val radiusMd: Dp = 16.dp
    val radiusCard: Dp = 22.dp
    val radiusDock: Dp = 34.dp
    val radiusPill: Dp = 20.dp

    // Component Dimensions
    val touchTargetMin: Dp = 48.dp
    val iconSm: Dp = 16.dp
    val iconMd: Dp = 20.dp
    val iconLg: Dp = 24.dp
    val discSm: Dp = 34.dp
    val discMd: Dp = 40.dp
    val fabSize: Dp = 48.dp
    val gaugeHeight: Dp = 230.dp
    val gaugeHeightCompact: Dp = 190.dp
    val gaugeRimStroke: Dp = 3.5.dp
    val dockBottomPadding: Dp = 96.dp
    val progressHeight: Dp = 6.dp
}

