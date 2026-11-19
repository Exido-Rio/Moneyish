package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme

/**
 * Sleek Purple Summary Card matching the Pulsa Apple-style dark gradient.
 * Features:
 * - Smooth dark purple-to-indigo gradient with top-light sheen border
 * - Compact vertical padding (12dp)
 * - Green shield icon + "SAFE TO SPEND TODAY" + "19 days left" badge
 * - Daily safe amount row
 * - Slim 4dp horizontal progress bar
 * - Bottom row: "₹519 spent today" on left, "Tap to log spend >" on right
 */
@Composable
fun SafeSpendHeroCard(
    safeTodayText: String,
    daysLeftText: String,
    spentTodayText: String,
    spentFraction: Float,
    isZeroOrNegative: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors

    val barColor = when {
        isZeroOrNegative -> colors.spend
        spentFraction >= 0.85f -> colors.travel
        else -> colors.income
    }

    val purpleBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x559370F0),
                Color(0x159370F0),
            ),
        ),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick?.invoke() },
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF16122C),
        border = purpleBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF251A46),
                            Color(0xFF151028),
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header Row: Green shield icon + Label + Days Left capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x2210B981)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(14.dp),
                        )
                    }

                    Text(
                        text = "SAFE TO SPEND TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC7BCED),
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x33392A62),
                    border = BorderStroke(0.5.dp, Color(0x44634B9C)),
                ) {
                    Text(
                        text = daysLeftText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8BAF2),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Daily Safe Amount Row
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = safeTodayText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isZeroOrNegative) colors.spend else Color(0xFFF7F6FC),
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp,
                )
                Text(
                    text = "safe today",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAFA2DC),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            // Slim 4dp Horizontal Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF2C224E)),
            ) {
                val fillRatio = if (isZeroOrNegative) 1f else spentFraction.coerceIn(0f, 1f)
                if (fillRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillRatio)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor),
                    )
                }
            }

            // Bottom status row: "₹519 spent today" on left, "Tap to log spend >" on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = spentTodayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAFA2DC),
                    fontSize = 11.5.sp,
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClick?.invoke() }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tap to log spend ›",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD4C8FA),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
