package com.aditya.moneyish.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.FloatingNavDock
import com.aditya.moneyish.core.navigation.Routes
import com.aditya.moneyish.feature.activity.ActivityScreen
import com.aditya.moneyish.feature.insights.InsightsScreen
import com.aditya.moneyish.feature.settings.SettingsHubScreen
import com.aditya.moneyish.feature.settings.SettingsViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private const val PAGE_ACTIVITY = 0
private const val PAGE_HOME = 1
private const val PAGE_INSIGHTS = 2
private const val PAGE_SETTINGS = 3
private const val PAGE_COUNT = 4

/**
 * Swipeable hub with docked floating navigation bar:
 * - Activity (calendar, page 0)
 * - Home (tachometer dashboard, page 1)
 * - Insights (analytics, page 2)
 * - Settings (hub, page 3)
 * - (+) Center action launches the flick-to-save keypad from anywhere!
 */
@Composable
fun HomePager(
    modifier: Modifier = Modifier,
    onOpenSettingsRoute: (String) -> Unit = {},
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
                    onOpenSettings = {
                        scope.launch { pagerState.animateScrollToPage(PAGE_SETTINGS) }
                    },
                    onEditTransaction = { id -> editFromActivity = id },
                    onNavigateToActivity = {
                        scope.launch { pagerState.animateScrollToPage(PAGE_ACTIVITY) }
                    },
                    onOpenKeypad = { showAddKeypad = true },
                )
                PAGE_INSIGHTS -> InsightsScreen(
                    onOpenMoneyFlow = { onOpenSettingsRoute(Routes.MONEY_FLOW) },
                )
                PAGE_SETTINGS -> {
                    val settingsVm: SettingsViewModel = koinViewModel()
                    SettingsHubScreen(
                        viewModel = settingsVm,
                        onBack = {
                            scope.launch { pagerState.animateScrollToPage(PAGE_HOME) }
                        },
                        onNavigate = onOpenSettingsRoute,
                    )
                }
            }
        }

        editFromActivity?.let { editId ->
            AddEditSheet(editId = editId, onDismiss = { editFromActivity = null })
        }

        // Subtle vertical dark gradient fade behind the floating navigation bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.30f to colors.background.copy(alpha = 0.35f),
                            0.60f to colors.background.copy(alpha = 0.80f),
                            0.85f to colors.background.copy(alpha = 0.96f),
                            1.0f to colors.background,
                        ),
                    ),
                ),
        )

        // Floating Pill Navigation Dock (Bottom centered)
        FloatingNavDock(
            currentPage = pagerState.currentPage,
            onSelectPage = { page ->
                scope.launch { pagerState.animateScrollToPage(page) }
            },
            onOpenAdd = { showAddKeypad = true },
            onOpenSettings = {
                scope.launch { pagerState.animateScrollToPage(PAGE_SETTINGS) }
            },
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
