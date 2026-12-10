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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * - Neutral card surface matching other cards (no green tint, no green border)
 * - Small status dot (Green healthy, Calm Amber over/low) + caps label
 * - Prominent hero number visual anchor ("₹X left today", "₹X over today", "₹0 safe today")
 * - "N days left" chip on the right
 * - Slim progress bar tracking allowance consumption (hidden when allowance is 0)
 * - Tapping anywhere on the card routes to Activity (>= 44dp touch target)
 */
@Composable
fun SafeSpendHeroCard(
    heroText: String = "",
    safeTodayText: String = heroText,
    heroColor: Color = MoneyishTheme.colors.textPrimary,
    dotColor: Color = MoneyishTheme.colors.income,
    daysLeftText: String,
    progressLabel: String? = null,
    spentFraction: Float = 0f,
    barColor: Color = dotColor,
    isLow: Boolean = false,
    showProgressBar: Boolean = true,
    supportingText: String = "",
    contentDescriptionText: String = "",
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors
    val displayHero = heroText.ifEmpty { safeTodayText }
    val effectiveDotColor = if (isLow) colors.travel else dotColor
    val effectiveHeroColor = if (heroColor != colors.textPrimary) heroColor else colors.textPrimary

    val a11yDesc = contentDescriptionText.ifEmpty {
        "Safe to spend today: $displayHero. $supportingText. $daysLeftText."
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
        color = colors.surface,
        border = BorderStroke(1.dp, colors.surfaceHigh),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Row: Label with small dot + Days Left pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(effectiveDotColor, CircleShape),
                    )

                    Text(
                        text = "SAFE TO SPEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(0.5.dp, colors.surfaceHigh),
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

            // Big Number Visual Anchor ("₹X left today", "₹X over today", "₹0 safe today")
            Text(
                text = displayHero,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = effectiveHeroColor,
                fontSize = 28.sp,
                letterSpacing = (-0.5).sp,
            )

            // Small line: "₹used of ₹allowance used"
            if (showProgressBar && !progressLabel.isNullOrBlank()) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                )
            }

            // Slim 4dp Horizontal Progress Bar (Hidden when allowance is 0)
            if (showProgressBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.surfaceHigh),
                ) {
                    val fillRatio = spentFraction.coerceIn(0f, 1f)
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
            }

            // Supporting Line ("From tomorrow: ₹Y/day", bills set aside, etc.)
            if (supportingText.isNotBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
