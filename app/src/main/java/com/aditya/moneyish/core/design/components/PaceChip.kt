package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme

enum class PaceStatus {
    ON_PACE,
    SLIGHTLY_OVER,
    OVER_PACE,
    NO_BUDGET,
}

@Composable
fun PaceChip(
    spentFraction: Float?,
    elapsedFraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    val status = when {
        spentFraction == null -> PaceStatus.NO_BUDGET
        elapsedFraction <= 0.01f -> PaceStatus.ON_PACE
        else -> {
            val paceRatio = spentFraction / elapsedFraction
            when {
                paceRatio <= 1.0f -> PaceStatus.ON_PACE
                paceRatio <= 1.25f -> PaceStatus.SLIGHTLY_OVER
                else -> PaceStatus.OVER_PACE
            }
        }
    }

    val (label, stateColor) = when (status) {
        PaceStatus.ON_PACE -> "On pace" to colors.income
        PaceStatus.SLIGHTLY_OVER -> "Slightly over pace" to colors.travel
        PaceStatus.OVER_PACE -> "Over pace" to colors.spend
        PaceStatus.NO_BUDGET -> "Tap to set budget" to colors.textTertiary
    }

    Surface(
        shape = RoundedCornerShape(Dimens.radiusPill),
        color = colors.surfaceHigh,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.space14, vertical = Dimens.space6),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(stateColor, CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
            )
        }
    }
}

