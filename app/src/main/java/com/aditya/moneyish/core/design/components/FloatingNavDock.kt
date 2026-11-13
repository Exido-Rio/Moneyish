package com.aditya.moneyish.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme

@Composable
fun FloatingNavDock(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = colors.surface.copy(alpha = 0.94f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF262531)),
            modifier = Modifier.shadow(16.dp, RoundedCornerShape(34.dp), spotColor = Color.Black),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // 1. Home (page 1)
                DockItem(
                    icon = Icons.Rounded.Home,
                    isSelected = currentPage == 1,
                    onClick = { onSelectPage(1) },
                )

                // 2. Activity (page 0)
                DockItem(
                    icon = Icons.Rounded.CalendarMonth,
                    isSelected = currentPage == 0,
                    onClick = { onSelectPage(0) },
                )

                // 3. Center (+) Action FAB
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.income)
                        .clickable(onClick = onOpenAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Transaction",
                        tint = Color(0xFF07190F),
                        modifier = Modifier.size(26.dp),
                    )
                }

                // 4. Insights (page 2)
                DockItem(
                    icon = Icons.Rounded.BarChart,
                    isSelected = currentPage == 2,
                    onClick = { onSelectPage(2) },
                )

                // 5. Settings (page 3)
                DockItem(
                    icon = Icons.Rounded.Settings,
                    isSelected = currentPage == 3,
                    onClick = {
                        onSelectPage(3)
                        onOpenSettings()
                    },
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val tint by animateColorAsState(
        targetValue = if (isSelected) colors.income else colors.textTertiary,
        label = "dockIconTint",
    )
    val bg = if (isSelected) colors.surfaceHigh else Color.Transparent

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

