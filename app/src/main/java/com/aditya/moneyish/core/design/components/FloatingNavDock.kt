package com.aditya.moneyish.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.aditya.moneyish.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme

// Constant indices for the 5-page order: Control (0) · Calendar (1) · Home (2) · Insights (3) · Settings (4)
const val NAV_PAGE_CONTROL = 0
const val NAV_PAGE_CALENDAR = 1
const val NAV_PAGE_HOME = 2
const val NAV_PAGE_INSIGHTS = 3
const val NAV_PAGE_SETTINGS = 4

/**
 * Apple-style Floating Navigation Bar:
 * - One floating pill with five slots matching page order: Control · Calendar · [+] · Insights · Settings
 * - Center slot is [+] where Home sits in the page order. Home has no tab icon.
 * - When on Home, the 4 surrounding icons are dim and [+] is the resting state.
 * - Tapping the currently active tab icon navigates Home.
 * - [+] opens the Add sheet over the current page from every page.
 * - TalkBack announcements: "Control, tab 1 of 4", "Calendar, tab 2 of 4", etc.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingNavDock(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    onOpenAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPressAdd: (() -> Unit)? = null,
) {
    val colors = MoneyishTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isGlass = com.aditya.moneyish.core.design.LocalLiquidGlassEnabled.current
        val isDark = colors.background.luminance() < 0.5f
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = if (isGlass) Color.Transparent else colors.surface.copy(alpha = 0.94f),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .then(
                    if (isGlass) Modifier
                    else Modifier.shadow(
                        elevation = if (isDark) 16.dp else 10.dp,
                        shape = RoundedCornerShape(34.dp),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.12f),
                    ),
                )
                .liquidGlass(
                    shape = RoundedCornerShape(34.dp),
                    sampleOverlayContent = true,
                    tintOverride = if (!isDark) Color(0xFFFDFDFF) else null,
                )
                .consumePointerPasses(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Slot 0: Focus (Tab 1 of 4)
                DockItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_focus_target),
                    label = "Focus, tab 1 of 4",
                    isSelected = currentPage == NAV_PAGE_CONTROL,
                    onClick = {
                        if (currentPage == NAV_PAGE_CONTROL) {
                            onSelectPage(NAV_PAGE_HOME)
                        } else {
                            onSelectPage(NAV_PAGE_CONTROL)
                        }
                    },
                )

                // Slot 1: Calendar (Tab 2 of 4)
                DockItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_nav_calendar_apple),
                    label = "Calendar, tab 2 of 4",
                    isSelected = currentPage == NAV_PAGE_CALENDAR,
                    onClick = {
                        if (currentPage == NAV_PAGE_CALENDAR) {
                            onSelectPage(NAV_PAGE_HOME)
                        } else {
                            onSelectPage(NAV_PAGE_CALENDAR)
                        }
                    },
                )

                // Slot 2: Center [+] Action FAB (Resting state on Home)
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.income)
                        .combinedClickable(
                            onClick = onOpenAdd,
                            onLongClick = onLongPressAdd,
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = "Add spend"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color(0xFF07190F),
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Slot 3: Insights (Tab 3 of 4)
                DockItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_nav_insights_apple),
                    label = "Insights, tab 3 of 4",
                    isSelected = currentPage == NAV_PAGE_INSIGHTS,
                    onClick = {
                        if (currentPage == NAV_PAGE_INSIGHTS) {
                            onSelectPage(NAV_PAGE_HOME)
                        } else {
                            onSelectPage(NAV_PAGE_INSIGHTS)
                        }
                    },
                )

                // Slot 4: Settings (Tab 4 of 4)
                DockItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_nav_settings_apple),
                    label = "Settings, tab 4 of 4",
                    isSelected = currentPage == NAV_PAGE_SETTINGS,
                    onClick = {
                        if (currentPage == NAV_PAGE_SETTINGS) {
                            onSelectPage(NAV_PAGE_HOME)
                        } else {
                            onSelectPage(NAV_PAGE_SETTINGS)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val unselectedTint = if (isDark) colors.textTertiary else colors.textSecondary
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.10f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dockScale",
    )
    val tint by animateColorAsState(
        targetValue = if (isSelected) colors.income else unselectedTint,
        label = "dockTint",
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .scale(scale)
            .semantics {
                role = Role.Tab
                contentDescription = label
            },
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

@androidx.compose.ui.tooling.preview.Preview(name = "Nav Dock - On Home (Resting +)", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun FloatingNavDockHomePreview() {
    MoneyishTheme {
        FloatingNavDock(
            currentPage = NAV_PAGE_HOME,
            onSelectPage = {},
            onOpenAdd = {},
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Nav Dock - On Calendar", showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun FloatingNavDockCalendarPreview() {
    MoneyishTheme {
        FloatingNavDock(
            currentPage = NAV_PAGE_CALENDAR,
            onSelectPage = {},
            onOpenAdd = {},
        )
    }
}
