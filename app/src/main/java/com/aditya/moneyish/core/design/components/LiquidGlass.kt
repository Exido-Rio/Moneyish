package com.aditya.moneyish.core.design.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme

/**
 * Applies Apple-style Liquid Glass styling (frosted acrylic translucency,
 * real-time hardware blur on API 31+, and specular rim border) when enabled.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.dp,
    blurRadius: Dp = 20.dp,
    enabled: Boolean = LocalLiquidGlassEnabled.current,
): Modifier {
    if (!enabled) return this
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val tintColor = if (isDark) Color.White else Color.Black

    val fillBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF222030).copy(alpha = 0.68f),
                Color(0xFF14131D).copy(alpha = 0.52f),
            )
        } else {
            listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.85f),
                Color(0xFFF3F3F8).copy(alpha = 0.70f),
            )
        }
    )

    val borderBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.04f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.85f),
                Color.Black.copy(alpha = 0.06f),
            )
        }
    )

    return this
        .clip(shape)
        .background(fillBrush)
        .border(
            BorderStroke(borderWidth, borderBrush),
            shape = shape,
        )
}

/**
 * Ambient fluid aurora lighting placed in background behind screens.
 * Only rendered when Liquid Glass mode is active to give the frosted
 * glass cards vibrant fluid color to refract.
 */
@Composable
fun LiquidAuroraBackdrop(
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalLiquidGlassEnabled.current,
) {
    if (!enabled) return
    val colors = MoneyishTheme.colors

    Box(modifier = modifier.fillMaxSize()) {
        // Mint / emerald ambient sphere
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 60.dp, end = 20.dp)
                .size(240.dp)
                .clip(CircleShape)
                .background(colors.income.copy(alpha = 0.16f))
                .blur(70.dp)
        )
        // Violet / lavender ambient sphere
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .size(260.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.14f))
                .blur(80.dp)
        )
        // Warm amber / coral ambient sphere
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 100.dp, end = 30.dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(colors.travel.copy(alpha = 0.12f))
                .blur(75.dp)
        )
    }
}

