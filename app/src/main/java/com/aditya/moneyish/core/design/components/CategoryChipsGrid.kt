package com.aditya.moneyish.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme

data class CategoryGridItem(
    val categoryId: Long,
    val name: String,
    val spentText: String,
    val limitText: String? = null,
    val dotColor: Color,
)

/**
 * Strict 2-Column Category Grid matching the Pulsa Apple-style layout.
 * Capped at 2 rows (max 4 slots). If items > 4, the 4th slot is "+N More".
 * Symmetrical 50/50 split where an odd 3rd or 1st pill stays half-width on the left.
 */
@Composable
fun CategoryChipsGrid(
    items: List<CategoryGridItem>,
    selectedCategoryId: Long? = null,
    onCategoryClick: ((Long) -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val hasOverflow = items.size > 4
    val displayItems = if (hasOverflow) items.take(3) else items.take(4)
    val overflowCount = if (hasOverflow) items.size - 3 else 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CategoryPill(
                item = displayItems[0],
                isSelected = selectedCategoryId == displayItems[0].categoryId,
                onClick = { onCategoryClick?.invoke(displayItems[0].categoryId) },
                modifier = Modifier.weight(1f),
            )
            if (displayItems.size >= 2) {
                CategoryPill(
                    item = displayItems[1],
                    isSelected = selectedCategoryId == displayItems[1].categoryId,
                    onClick = { onCategoryClick?.invoke(displayItems[1].categoryId) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Row 2 (if items >= 3 or overflow)
        if (displayItems.size >= 3 || hasOverflow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryPill(
                    item = displayItems[2],
                    isSelected = selectedCategoryId == displayItems[2].categoryId,
                    onClick = { onCategoryClick?.invoke(displayItems[2].categoryId) },
                    modifier = Modifier.weight(1f),
                )
                if (hasOverflow) {
                    MorePill(
                        count = overflowCount,
                        onClick = { onMoreClick?.invoke() },
                        modifier = Modifier.weight(1f),
                    )
                } else if (displayItems.size >= 4) {
                    CategoryPill(
                        item = displayItems[3],
                        isSelected = selectedCategoryId == displayItems[3].categoryId,
                        onClick = { onCategoryClick?.invoke(displayItems[3].categoryId) },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    // Odd 3rd pill stays half-width on the left, never stretching full-width
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(
    item: CategoryGridItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) item.dotColor.copy(alpha = 0.85f) else Color(0xFF242232),
        label = "chipBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) item.dotColor.copy(alpha = 0.15f) else Color(0xFF14131D),
        label = "chipBg",
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(item.dotColor, CircleShape),
            )

            Text(
                text = item.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFEDEDF2),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            val spentStr = if (item.limitText != null) {
                "${item.spentText} / ${item.limitText}"
            } else {
                item.spentText
            }

            Text(
                text = spentStr,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = Color(0xFFB0B0BE),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MorePill(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF161522),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color(0xFF262438), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+$count More ›",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFABA4D0),
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
            )
        }
    }
}
