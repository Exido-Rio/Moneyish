package com.aditya.moneyish

import android.app.Activity
import android.app.KeyguardManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.design.LiquidGlassConfig
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.LiquidAuroraBackdrop
import com.aditya.moneyish.core.design.components.NAV_PAGE_COUNT
import com.aditya.moneyish.core.design.components.NAV_PAGE_HOME
import com.aditya.moneyish.core.design.components.ProvideAuroraBackdrop
import com.aditya.moneyish.core.design.components.consumePointerPasses
import com.aditya.moneyish.core.design.components.liquidBackdropSource
import com.aditya.moneyish.core.design.components.rememberLiquidBackdropSourceState
import com.aditya.moneyish.core.design.splash.BrandSplash
import com.aditya.moneyish.core.design.splash.BrandSplashState
import com.aditya.moneyish.core.design.splash.SplashColors
import com.aditya.moneyish.core.design.splash.SplashTiming
import com.aditya.moneyish.core.navigation.MoneyishNavHost
import com.aditya.moneyish.core.notifications.NotificationActionReceiver
import com.aditya.moneyish.core.widget.WidgetUpdater
import com.aditya.moneyish.feature.home.HomeViewModel
import com.aditya.moneyish.feature.onboarding.OnboardingScreen
import com.aditya.moneyish.feature.onboarding.OnboardingViewModel
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    private val settingsRepository: SettingsRepository by inject()
    private var pendingEditTransactionId by mutableStateOf<Long?>(null)

    private fun extractEditTransactionId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(NotificationActionReceiver.EXTRA_EDIT_TRANSACTION_ID, -1L) ?: -1L
        return id.takeIf { it > 0L }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractEditTransactionId(intent)?.let { id ->
            pendingEditTransactionId = id
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 1. System splash screen install before super.onCreate()
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        pendingEditTransactionId = extractEditTransactionId(intent)

        // Dismiss system splash immediately when first Compose frame renders
        splashScreen.setKeepOnScreenCondition { false }

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val uiPrefs = remember { context.getSharedPreferences("moneyish_ui", Context.MODE_PRIVATE) }
            val initialThemeMode = remember { uiPrefs.getString("theme_mode", "DARK") ?: "DARK" }

            val themeMode by settingsRepository.observeThemeMode().collectAsStateWithLifecycle(initialValue = initialThemeMode)
            val liquidGlassConfig by settingsRepository.observeLiquidGlassConfig()
                .collectAsStateWithLifecycle(initialValue = com.aditya.moneyish.core.design.LiquidGlassConfig())

            LaunchedEffect(themeMode) {
                uiPrefs.edit().putString("theme_mode", themeMode).apply()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val uiModeManager = context.getSystemService(UiModeManager::class.java)
                    val nightMode = when (themeMode.uppercase()) {
                        "LIGHT" -> UiModeManager.MODE_NIGHT_NO
                        "SYSTEM" -> UiModeManager.MODE_NIGHT_AUTO
                        else -> UiModeManager.MODE_NIGHT_YES
                    }
                    uiModeManager?.setApplicationNightMode(nightMode)
                }
            }

            MoneyishTheme(
                themeMode = themeMode,
                isLiquidGlassEnabled = liquidGlassConfig.enabled,
                liquidGlassConfig = liquidGlassConfig,
            ) {
                val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
                val isDark = when (themeMode.uppercase()) {
                    "LIGHT" -> false
                    "SYSTEM" -> systemInDark
                    else -> true
                }

                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    androidx.compose.runtime.SideEffect {
                        val window = (view.context as Activity).window
                        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                            isAppearanceLightStatusBars = !isDark
                            isAppearanceLightNavigationBars = !isDark
                        }
                    }
                }

                val securityPrefs = remember { context.getSharedPreferences("moneyish_security", Context.MODE_PRIVATE) }
                val initialAppLock = remember { securityPrefs.getBoolean("app_lock_enabled", false) }
                val initialTimeoutSeconds = remember { securityPrefs.getInt("app_lock_timeout_seconds", 0) }

                // App Lock State: Synchronous initialValue from SharedPreferences, Flow synced with Room
                val appLockEnabled by settingsRepository.observeAppLockEnabled()
                    .collectAsStateWithLifecycle(initialValue = initialAppLock)
                val appLockTimeoutSeconds by settingsRepository.observeAppLockTimeoutSeconds()
                    .collectAsStateWithLifecycle(initialValue = initialTimeoutSeconds)

                val lastBgTimestamp = remember { securityPrefs.getLong("last_background_timestamp", 0L) }
                val shouldLockInitially = remember {
                    if (!initialAppLock) false
                    else if (initialTimeoutSeconds == 0 || lastBgTimestamp == 0L) true
                    else (System.currentTimeMillis() - lastBgTimestamp) >= (initialTimeoutSeconds * 1000L)
                }

                var isSessionUnlocked by remember { mutableStateOf(!shouldLockInitially) }
                var isAuthenticating by remember { mutableStateOf(false) }

                // Keep securityPrefs in sync with Room Flow updates
                LaunchedEffect(appLockEnabled) {
                    securityPrefs.edit().putBoolean("app_lock_enabled", appLockEnabled).apply()
                    if (!appLockEnabled) {
                        isSessionUnlocked = true
                    }
                }

                LaunchedEffect(appLockTimeoutSeconds) {
                    securityPrefs.edit().putInt("app_lock_timeout_seconds", appLockTimeoutSeconds).apply()
                }

                // If app lock is enabled, splash is skipped so security gate is front and center
                val isColdStart = remember { !BrandSplashState.hasShownSplash }
                var showSplash by remember { mutableStateOf(isColdStart && !initialAppLock) }

                val keyguardManager = remember {
                    context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                }

                val authLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) { result ->
                    isAuthenticating = false
                    if (result.resultCode == Activity.RESULT_OK) {
                        isSessionUnlocked = true
                        securityPrefs.edit().putLong("last_background_timestamp", 0L).apply()
                    }
                }

                val launchUnlock: () -> Unit = {
                    if (keyguardManager?.isDeviceSecure == true) {
                        val intent = keyguardManager.createConfirmDeviceCredentialIntent(
                            "Unlock Moneyish",
                            "Confirm your fingerprint, face, or device PIN to continue",
                        )
                        if (intent != null) {
                            isAuthenticating = true
                            authLauncher.launch(intent)
                        } else {
                            isSessionUnlocked = true
                        }
                    } else {
                        isSessionUnlocked = true
                    }
                }

                // Launch unlock prompt immediately when app lock is active and session is locked
                LaunchedEffect(appLockEnabled, isSessionUnlocked) {
                    if (appLockEnabled && !isSessionUnlocked && !isAuthenticating) {
                        launchUnlock()
                    }
                }

                // Re-lock the session based on configured timeout when backgrounded
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, appLockEnabled, appLockTimeoutSeconds) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (appLockEnabled && !isAuthenticating) {
                            when (event) {
                                Lifecycle.Event.ON_STOP -> {
                                    val now = System.currentTimeMillis()
                                    securityPrefs.edit().putLong("last_background_timestamp", now).apply()
                                    if (appLockTimeoutSeconds == 0) {
                                        isSessionUnlocked = false
                                    }
                                }
                                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                                    if (appLockTimeoutSeconds > 0 && isSessionUnlocked) {
                                        val lastBg = securityPrefs.getLong("last_background_timestamp", 0L)
                                        if (lastBg > 0L) {
                                            val elapsed = System.currentTimeMillis() - lastBg
                                            if (elapsed >= appLockTimeoutSeconds * 1000L) {
                                                isSessionUnlocked = false
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                // Collect Home data readiness and onboarding resolution from Room in parallel
                val homeViewModel: HomeViewModel = koinViewModel()
                val isDataReady by homeViewModel.isDataReady.collectAsStateWithLifecycle()

                val onboardingViewModel: OnboardingViewModel = koinViewModel()
                val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
                val initialOnboardingCompleted = remember { uiPrefs.getBoolean("onboarding_completed", false) }

                LaunchedEffect(onboardingState.resolved, onboardingState.completed) {
                    if (onboardingState.resolved) {
                        uiPrefs.edit().putBoolean("onboarding_completed", onboardingState.completed).apply()
                    }
                }

                val showOnboarding = if (!onboardingState.resolved) {
                    !initialOnboardingCompleted
                } else {
                    !onboardingState.completed
                }

                val auroraBackdropState = rememberLiquidBackdropSourceState()
                ProvideAuroraBackdrop(auroraBackdropState) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MoneyishTheme.colors.background),
                    ) {
                        // Ambient fluid aurora lighting recorded into a shared GPU backdrop layer
                        LiquidAuroraBackdrop(
                            modifier = Modifier.then(
                                if (liquidGlassConfig.enabled) {
                                    Modifier.liquidBackdropSource(auroraBackdropState)
                                } else {
                                    Modifier
                                },
                            ),
                        )

                        // Main navigation host or first-run onboarding initializes underneath splash
                        val navController = rememberNavController()
                        val initialPage = intent?.getIntExtra("target_page", NAV_PAGE_HOME) ?: NAV_PAGE_HOME
                        AnimatedContent(
                            targetState = showOnboarding,
                            transitionSpec = {
                                fadeIn(tween(MotionTokens.DurationBase)) togetherWith
                                    fadeOut(tween(MotionTokens.DurationShort))
                            },
                            label = "onboarding_gate",
                        ) { isOnboarding ->
                            if (isOnboarding) {
                                OnboardingScreen(
                                    onFinished = {},
                                    viewModel = onboardingViewModel,
                                )
                            } else {
                                MoneyishNavHost(
                                    navController = navController,
                                    initialPage = if (initialPage in 0 until NAV_PAGE_COUNT) initialPage else NAV_PAGE_HOME,
                                    pendingEditTransactionId = if (isSessionUnlocked) pendingEditTransactionId else null,
                                    onConsumePendingEditTransaction = { pendingEditTransactionId = null },
                                )
                            }
                        }

                        // In-app animated logo splash overlay (cold start only, when app lock is off)
                        AnimatedVisibility(
                            visible = showSplash && !appLockEnabled,
                            enter = EnterTransition.None,
                            exit = fadeOut(animationSpec = tween(SplashTiming.CROSSFADE_DURATION_MS)) +
                                scaleOut(
                                    targetScale = 1.035f,
                                    animationSpec = tween(
                                        durationMillis = SplashTiming.CROSSFADE_DURATION_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ),
                        ) {
                            BrandSplash(
                                isDataReady = isDataReady && onboardingState.resolved,
                                isDark = isDark,
                                onSplashComplete = {
                                    BrandSplashState.hasShownSplash = true
                                    showSplash = false
                                },
                            )
                        }

                        // App Lock Security Gate Overlay:
                        // Instant opaque display (no fadeIn transparency window), smooth fadeOut upon unlock
                        AnimatedVisibility(
                            visible = appLockEnabled && !isSessionUnlocked,
                            enter = EnterTransition.None,
                        exit = fadeOut(animationSpec = tween(200)),
                    ) {
                        AppLockGateScreen(onUnlock = launchUnlock)
                    }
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

@Composable
private fun AppLockGateScreen(
    onUnlock: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .consumePointerPasses(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.income.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.income,
                    modifier = Modifier.size(42.dp),
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Moneyish is Locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Protected by device biometric & PIN encryption.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(36.dp))

            Button(
                onClick = onUnlock,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = "Unlock",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
