package com.aditya.moneyish.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Capped at 2 rows by default (max 4 slots).
 * When items > 4:
 * - Slot 4 is "+N More ›"
 * - Tapping "+N More ›" expands the grid inline with a smooth spring animation to show all categories
 * - Shows a "Show less ‹" pill to collapse back to 2 rows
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

    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!isExpanded) {
            val hasOverflow = items.size > 4
            val displayItems = if (hasOverflow) items.take(3) else items.take(4)
            val overflowCount = if (hasOverflow) items.size - 3 else 0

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
                            onClick = {
                                isExpanded = true
                                onMoreClick?.invoke()
                            },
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
        } else {
            // Expanded state: render all categories in rows of 2
            val chunked = items.chunked(2)
            chunked.forEachIndexed { _, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryPill(
                        item = rowItems[0],
                        isSelected = selectedCategoryId == rowItems[0].categoryId,
                        onClick = { onCategoryClick?.invoke(rowItems[0].categoryId) },
                        modifier = Modifier.weight(1f),
                    )
                    if (rowItems.size == 2) {
                        CategoryPill(
                            item = rowItems[1],
                            isSelected = selectedCategoryId == rowItems[1].categoryId,
                            onClick = { onCategoryClick?.invoke(rowItems[1].categoryId) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        // Odd last item: place "Show less" in the 2nd slot!
                        LessPill(
                            onClick = { isExpanded = false },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // If even number of items, add a row for "Show less"
            if (items.size % 2 == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LessPill(
                        onClick = { isExpanded = false },
                        modifier = Modifier.weight(1f),
                    )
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
    val colors = MoneyishTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) item.dotColor.copy(alpha = 0.85f) else colors.surfaceHigh,
        label = "chipBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) item.dotColor.copy(alpha = 0.15f) else colors.surface,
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
                color = colors.textPrimary,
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
                color = colors.textSecondary,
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
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, colors.surfaceHigh, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+$count More ›",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
            )
        }
    }
}

@Composable
private fun LessPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, colors.surfaceHigh, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Show less ‹",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
            )
        }
    }
}
