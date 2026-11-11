package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme

data class CategoryChipItem(
    val categoryId: Long,
    val name: String,
    val spentText: String,
    val targetText: String? = null,
    val iconKey: String? = null,
)

@Composable
fun CategoryChipRow(
    items: List<CategoryChipItem>,
    onChipClick: ((CategoryChipItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    if (items.isEmpty()) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Dimens.space20),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        items(items) { item ->
            val tileColor = CategoryColors.tileColor(item.categoryId, item.iconKey)
            val clickableModifier = if (onChipClick != null) {
                Modifier.clickable { onChipClick(item) }
            } else Modifier

            Surface(
                shape = RoundedCornerShape(Dimens.radiusPill),
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF23222D)),
                modifier = clickableModifier,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.space12, vertical = Dimens.space6),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(tileColor, CircleShape),
                    )

                    val label = if (item.targetText != null) {
                        "${item.name} ${item.spentText} / ${item.targetText}"
                    } else {
                        "${item.name} ${item.spentText}"
                    }

                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

