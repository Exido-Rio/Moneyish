package com.aditya.moneyish

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.splash.BrandSplash
import com.aditya.moneyish.core.design.splash.BrandSplashState
import com.aditya.moneyish.core.design.splash.SplashColors
import com.aditya.moneyish.core.design.splash.SplashTiming
import com.aditya.moneyish.core.navigation.MoneyishNavHost
import com.aditya.moneyish.core.widget.WidgetUpdater
import com.aditya.moneyish.feature.home.HomeViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // 1. System splash screen install before super.onCreate()
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Dismiss system splash immediately when first Compose frame renders
        splashScreen.setKeepOnScreenCondition { false }

        enableEdgeToEdge()

        setContent {
            MoneyishTheme {
                val isColdStart = remember { !BrandSplashState.hasShownSplash }
                var showSplash by remember { mutableStateOf(isColdStart) }

                // Collect Home data readiness from Room in parallel with the splash animation
                val homeViewModel: HomeViewModel = koinViewModel()
                val isDataReady by homeViewModel.isDataReady.collectAsStateWithLifecycle()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SplashColors.Background),
                ) {
                // Main navigation host initializes underneath so Home data and UI are warm
                val initialPage = intent?.getIntExtra("target_page", 2) ?: 2
                MoneyishNavHost(
                    navController = rememberNavController(),
                    initialPage = if (initialPage in 0..4) initialPage else 2,
                )

                    // In-app animated logo splash overlay (cold start only)
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = EnterTransition.None,
                        exit = fadeOut(animationSpec = tween(SplashTiming.CROSSFADE_DURATION_MS)),
                    ) {
                        BrandSplash(
                            isDataReady = isDataReady,
                            onSplashComplete = {
                                BrandSplashState.hasShownSplash = true
                                showSplash = false
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdater.updateAll(this)
    }
}
