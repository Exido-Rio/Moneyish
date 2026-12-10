package com.aditya.moneyish.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.NAV_PAGE_HOME
import com.aditya.moneyish.feature.home.HomePager
import com.aditya.moneyish.feature.moneyflow.MoneyFlowScreen
import com.aditya.moneyish.feature.onboarding.OnboardingScreen
import com.aditya.moneyish.feature.settings.AppearanceScreen
import com.aditya.moneyish.feature.settings.BankAppsCaptureScreen
import com.aditya.moneyish.feature.settings.HelpAboutScreen
import com.aditya.moneyish.feature.settings.LoggingFasterScreen
import com.aditya.moneyish.feature.settings.RemindersScreen
import com.aditya.moneyish.feature.settings.SettingsHubScreen
import com.aditya.moneyish.feature.settings.SettingsViewModel
import com.aditya.moneyish.feature.settings.YourMoneyScreen
import org.koin.androidx.compose.koinViewModel

/**
 * Single-activity navigation shell. Crisp fade + subtle horizontal shift
 * (8% of width) keeps transitions premium without bounce.
 */
@Composable
fun MoneyishNavHost(
    navController: NavHostController,
    initialPage: Int = NAV_PAGE_HOME,
    pendingEditTransactionId: Long? = null,
    onConsumePendingEditTransaction: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val enter = fadeIn(tween(MotionTokens.DurationBase, easing = MotionTokens.EaseEmphasized)) +
        slideInHorizontally(tween(MotionTokens.DurationBase, easing = MotionTokens.EaseEmphasized)) { it / 8 }
    val exit = fadeOut(tween(MotionTokens.DurationShort, easing = MotionTokens.EaseStandard)) +
        slideOutHorizontally(tween(MotionTokens.DurationShort, easing = MotionTokens.EaseStandard)) { -it / 12 }
    val popEnter = fadeIn(tween(MotionTokens.DurationBase, easing = MotionTokens.EaseEmphasized)) +
        slideInHorizontally(tween(MotionTokens.DurationBase, easing = MotionTokens.EaseEmphasized)) { -it / 12 }
    val popExit = fadeOut(tween(MotionTokens.DurationShort, easing = MotionTokens.EaseStandard)) +
        slideOutHorizontally(tween(MotionTokens.DurationShort, easing = MotionTokens.EaseStandard)) { it / 8 }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
        enterTransition = { enter },
        exitTransition = { exit },
        popEnterTransition = { popEnter },
        popExitTransition = { popExit },
    ) {
        composable(Routes.HOME) {
            HomePager(
                initialPage = initialPage,
                pendingEditTransactionId = pendingEditTransactionId,
                onConsumePendingEditTransaction = onConsumePendingEditTransaction,
                onOpenSettingsRoute = { route -> navController.navigate(route) },
            )
        }

        composable(Routes.MONEY_FLOW) {
            MoneyFlowScreen(
                onClose = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = koinViewModel()
            SettingsHubScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
        }

        composable(Routes.SETTINGS_YOUR_MONEY) {
            val vm: SettingsViewModel = koinViewModel()
            YourMoneyScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS_APPEARANCE) {
            val vm: SettingsViewModel = koinViewModel()
            AppearanceScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS_LOGGING) {
            val vm: SettingsViewModel = koinViewModel()
            LoggingFasterScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onNavigateToBankApps = { navController.navigate(Routes.SETTINGS_BANK_APPS) },
            )
        }

        composable(Routes.SETTINGS_BANK_APPS) {
            val vm: SettingsViewModel = koinViewModel()
            BankAppsCaptureScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS_REMINDERS) {
            val vm: SettingsViewModel = koinViewModel()
            RemindersScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS_HELP) {
            HelpAboutScreen(
                onBack = { navController.popBackStack() },
                onReplayOnboarding = { navController.navigate(Routes.ONBOARDING) },
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                isReplay = true,
                onFinished = { navController.popBackStack() },
            )
        }
    }
}
