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
import com.aditya.moneyish.feature.home.HomePager

/**
 * Single-activity navigation shell. Crisp fade + subtle horizontal shift
 * (8% of width) keeps transitions premium without bounce.
 */
@Composable
fun MoneyishNavHost(
    navController: NavHostController,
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
            HomePager()
        }
        // Later phases wire these routes to their features:
        // Routes.ACTIVITY (phase 3), Routes.INSIGHTS (4), Routes.OUTLOOK (5),
        // Routes.CAPTURE (6), Routes.TRAVEL (7), Routes.SETTINGS (8).
    }
}
