package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme

/**
 * Apple-style Safe-to-Spend Hero Card:
 * - Neutral glass container with subtle status tint (Green on pace, Amber over today, Coral over budget)
 * - Clear visual hierarchy: One prominent hero number + one supporting projection line
 * - Slim progress bar tracking start-of-day allowance consumption
 * - Tapping anywhere on the card routes to Activity (today's transactions)
 * - "+" is the sole spending entry point (no clutter like "Tap to log spend ›")
 */
@Composable
fun SafeSpendHeroCard(
    safeTodayText: String,
    supportingText: String = "",
    daysLeftText: String,
    spentFraction: Float,
    isOverToday: Boolean = false,
    isOverMonthBudget: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors

    val statusColor = when {
        isOverMonthBudget -> colors.spend // Coral
        isOverToday -> colors.travel      // Amber
        else -> colors.income             // Emerald Green
    }

    val glassBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                statusColor.copy(alpha = 0.35f),
                statusColor.copy(alpha = 0.10f),
            ),
        ),
    )

    val a11yDesc = if (isOverToday) {
        "Safe to spend today: $safeTodayText. $supportingText. $daysLeftText."
    } else {
        "Safe to spend today: $safeTodayText. $supportingText. $daysLeftText."
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = { onClick?.invoke() })
            .semantics {
                role = Role.Button
                contentDescription = a11yDesc
            },
        shape = RoundedCornerShape(20.dp),
        color = colors.surface.copy(alpha = 0.90f),
        border = glassBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            statusColor.copy(alpha = 0.08f),
                            Color(0xFF101014),
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Row: Shield icon + Label + Days Left pill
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
                            .background(statusColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }

                    Text(
                        text = "SAFE TO SPEND TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(0.5.dp, Color(0xFF2A2A34)),
                ) {
                    Text(
                        text = daysLeftText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Daily Safe Amount (Hero Number)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = safeTodayText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isOverToday || isOverMonthBudget) statusColor else colors.textPrimary,
                    fontSize = 26.sp,
                    letterSpacing = (-0.5).sp,
                )
                Text(
                    text = if (isOverToday) "over limit" else "safe today",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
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
                    .background(colors.surfaceHigh),
            ) {
                val fillRatio = if (isOverToday || isOverMonthBudget) 1f else spentFraction.coerceIn(0f, 1f)
                if (fillRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillRatio)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(statusColor),
                    )
                }
            }

            // Supporting Line (Single clear projection, e.g. "≈ ₹348/day for the rest of the month")
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                fontSize = 12.sp,
            )
        }
    }
}
