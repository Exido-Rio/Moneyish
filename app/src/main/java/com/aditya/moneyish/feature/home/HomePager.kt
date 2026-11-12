package com.aditya.moneyish.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.FloatingNavDock
import com.aditya.moneyish.feature.activity.ActivityScreen
import com.aditya.moneyish.feature.insights.InsightsScreen
import kotlinx.coroutines.launch

private const val PAGE_ACTIVITY = 0
private const val PAGE_HOME = 1
private const val PAGE_INSIGHTS = 2
private const val PAGE_COUNT = 3

/**
 * Swipeable hub with docked floating navigation bar:
 * - Activity (calendar, left)
 * - Home (tachometer dashboard, center)
 * - Insights (analytics, right)
 * - (+) Center action launches the flick-to-save keypad from anywhere!
 */
@Composable
fun HomePager(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val colors = MoneyishTheme.colors
    val pagerState = rememberPagerState(initialPage = PAGE_HOME) { PAGE_COUNT }
    val scope = rememberCoroutineScope()

    var editFromActivity by remember { mutableStateOf<Long?>(null) }
    var showAddKeypad by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                PAGE_ACTIVITY -> ActivityScreen(
                    onEditTransaction = { id -> editFromActivity = id },
                )
                PAGE_HOME -> HomeScreenV2(
                    onOpenSettings = onOpenSettings,
                    onEditTransaction = { id -> editFromActivity = id },
                    onNavigateToActivity = {
                        scope.launch { pagerState.animateScrollToPage(PAGE_ACTIVITY) }
                    },
                )
                PAGE_INSIGHTS -> InsightsScreen()
            }
        }

        editFromActivity?.let { editId ->
            AddEditSheet(editId = editId, onDismiss = { editFromActivity = null })
        }

        // Floating Pill Navigation Dock (Bottom centered)
        FloatingNavDock(
            currentPage = pagerState.currentPage,
            onSelectPage = { page ->
                scope.launch { pagerState.animateScrollToPage(page) }
            },
            onOpenAdd = { showAddKeypad = true },
            onOpenSettings = onOpenSettings,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Flick-to-save keypad overlay
        AnimatedVisibility(
            visible = showAddKeypad,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            AmountKeypad(onDismiss = { showAddKeypad = false })
        }
    }
}
