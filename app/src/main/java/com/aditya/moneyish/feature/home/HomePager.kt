package com.aditya.moneyish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.ProvideOverlayBackdrop
import com.aditya.moneyish.core.design.components.liquidBackdropSource
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.design.components.rememberLiquidBackdropSourceState
import com.aditya.moneyish.core.design.components.FloatingNavDock
import com.aditya.moneyish.core.design.components.NAV_PAGE_CALENDAR
import com.aditya.moneyish.core.design.components.NAV_PAGE_CONTROL
import com.aditya.moneyish.core.design.components.NAV_PAGE_COUNT
import com.aditya.moneyish.core.design.components.NAV_PAGE_HOME
import com.aditya.moneyish.core.design.components.NAV_PAGE_INSIGHTS
import com.aditya.moneyish.core.navigation.Routes
import com.aditya.moneyish.feature.activity.ActivityScreen
import com.aditya.moneyish.feature.control.ControlScreen
import com.aditya.moneyish.feature.insights.InsightsScreen
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

// Page order: Home (0, default) · Focus (1) · Calendar (2) · Insights (3)
private const val PAGE_COUNT = NAV_PAGE_COUNT

/**
 * Swipeable hub with docked floating navigation bar:
 * - Pages: Home (0) · Focus (1) · Calendar (2) · Insights (3)
 * - App defaults to and always opens on Home (page 0)
 * - Bottom bar: one floating pill with five slots: Home · Focus · [+] · Calendar · Insights
 * - Settings opens from the top-right gear button on Home via [Routes.SETTINGS]
 * - System Back on any non-Home page returns to Home; Back on Home exits
 * - Non-adjacent jumps use direct page switch
 * - [+] opens Add sheet over the current page from every page, returning to that page after saving
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePager(
    modifier: Modifier = Modifier,
    initialPage: Int = NAV_PAGE_HOME,
    pendingEditTransactionId: Long? = null,
    onConsumePendingEditTransaction: () -> Unit = {},
    onOpenSettingsRoute: (String) -> Unit = {},
    homeViewModel: HomeViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val haptic = LocalHapticFeedback.current
    val safeInitialPage = initialPage.coerceIn(0, PAGE_COUNT - 1)
    val pagerState = rememberPagerState(initialPage = safeInitialPage) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var editFromActivity by remember { mutableStateOf<Long?>(null) }
    var showAddKeypad by remember { mutableStateOf(false) }
    var prefillNote by remember { mutableStateOf<String?>(null) }
    var showQuickRecentSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pendingEditTransactionId) {
        if (pendingEditTransactionId != null) {
            editFromActivity = pendingEditTransactionId
            onConsumePendingEditTransaction()
        }
    }

    // System back returns to Home if not on Home; on Home it exits the app
    BackHandler(enabled = pagerState.currentPage != NAV_PAGE_HOME) {
        scope.launch {
            pagerState.animateScrollToPage(NAV_PAGE_HOME)
        }
    }

    // Top 3 recent payee/note names for optional long-press (+)
    val topRecentNames = remember(homeUiState.recent) {
        homeUiState.recent
            .mapNotNull { it.transaction.note?.trim()?.ifBlank { null } }
            .distinct()
            .take(3)
    }

    fun handlePageSelection(target: Int) {
        val clamped = target.coerceIn(0, PAGE_COUNT - 1)
        scope.launch {
            if (clamped == pagerState.currentPage) {
                return@launch
            } else if (abs(clamped - pagerState.currentPage) > 1) {
                // Non-adjacent page jump uses direct switch
                pagerState.scrollToPage(clamped)
            } else {
                pagerState.animateScrollToPage(clamped)
            }
        }
    }

    val isGlass = LocalLiquidGlassEnabled.current
    val overlayBackdropState = rememberLiquidBackdropSourceState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isGlass) Color.Transparent else colors.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isGlass) Modifier.liquidBackdropSource(overlayBackdropState) else Modifier),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    NAV_PAGE_HOME -> HomeScreenV2(
                        onOpenSettings = {
                            onOpenSettingsRoute(Routes.SETTINGS)
                        },
                        onOpenReminders = {
                            onOpenSettingsRoute(Routes.SETTINGS_REMINDERS)
                        },
                        onEditTransaction = { id -> editFromActivity = id },
                        onNavigateToActivity = {
                            handlePageSelection(NAV_PAGE_CALENDAR)
                        },
                        onOpenKeypad = {
                            prefillNote = null
                            showAddKeypad = true
                        },
                    )
                    NAV_PAGE_CONTROL -> ControlScreen(
                        onOpenGoals = { handlePageSelection(NAV_PAGE_INSIGHTS) },
                        onOpenCaps = { handlePageSelection(NAV_PAGE_INSIGHTS) },
                        onOpenQuit = { handlePageSelection(NAV_PAGE_INSIGHTS) },
                        onOpenHabits = { handlePageSelection(NAV_PAGE_INSIGHTS) },
                    )
                    NAV_PAGE_CALENDAR -> ActivityScreen(
                        onEditTransaction = { id -> editFromActivity = id },
                    )
                    NAV_PAGE_INSIGHTS -> InsightsScreen(
                        onOpenMoneyFlow = { onOpenSettingsRoute(Routes.MONEY_FLOW) },
                        onOpenFocus = { handlePageSelection(NAV_PAGE_CONTROL) },
                        onOpenCashFlow = { handlePageSelection(NAV_PAGE_CALENDAR) },
                        onOpenYourMoney = { onOpenSettingsRoute(Routes.SETTINGS_YOUR_MONEY) },
                    )
                }
            }
        }

        editFromActivity?.let { editId ->
            AddEditSheet(editId = editId, onDismiss = { editFromActivity = null })
        }

        // Subtle vertical gradient fade behind non-glass floating nav bar
        // In Liquid Glass mode, scrolled content stays un-scrimmed so it blurs & refracts cleanly inside the dock
        if (!isGlass) {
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
        }

        // Snackbar Host for 5-second Undo
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 76.dp),
        )

        // Floating Pill Navigation Dock (samples live scrolling pager content when glass is active)
        ProvideOverlayBackdrop(if (isGlass) overlayBackdropState else null) {
            FloatingNavDock(
                currentPage = pagerState.currentPage,
                onSelectPage = ::handlePageSelection,
                onOpenAdd = {
                    prefillNote = null
                    showAddKeypad = true
                },
                onLongPressAdd = {
                    if (topRecentNames.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showQuickRecentSheet = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Long-press Quick Recent Payees Bottom Sheet
        if (showQuickRecentSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQuickRecentSheet = false },
                containerColor = liquidGlassSheetContainerColor(colors.surface),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Quick Log Recent Spend",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    topRecentNames.forEach { name ->
                        Surface(
                            onClick = {
                                prefillNote = name
                                showQuickRecentSheet = false
                                showAddKeypad = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = name,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            )
                        }
                    }
                }
            }
        }

        // Add / Edit Transaction Keypad Sheet (handles fly-in, spark count-up & inline Undo inside itself)
        if (showAddKeypad) {
            AmountKeypad(
                prefillNote = prefillNote,
                onDismiss = {
                    showAddKeypad = false
                    prefillNote = null
                },
                onSaved = { _ ->
                    prefillNote = null
                },
            )
        }
    }
}
