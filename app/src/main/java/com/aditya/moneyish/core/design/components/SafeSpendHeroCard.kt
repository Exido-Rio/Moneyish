package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme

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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusCard),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF23222D)),
        onClick = { onClick?.invoke() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.space18),
            verticalArrangement = Arrangement.spacedBy(Dimens.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Safe to spend today",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Text(
                    text = daysLeftText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }

            Text(
                text = safeTodayText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (isZeroOrNegative) colors.spend else colors.textPrimary,
            )

            Spacer(Modifier.height(Dimens.space4))

            // Smooth horizontal progress bar — turns amber or coral when reaching ₹0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.progressHeight)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh),
            ) {
                val fillRatio = if (isZeroOrNegative) 1f else spentFraction.coerceIn(0f, 1f)
                if (fillRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillRatio)
                            .height(Dimens.progressHeight)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = spentTodayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
