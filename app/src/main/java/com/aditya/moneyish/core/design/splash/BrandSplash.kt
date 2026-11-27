package com.aditya.moneyish.core.design.splash

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aditya.moneyish.core.design.components.consumePointerPasses
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.design.InterFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Brand color tokens locked to Moneyish brand identity specification.
 */
object SplashColors {
    val Background = Color(0xFF0B0A0C)
    val Mint = Color(0xFF74DC9D)
    val TextCream = Color(0xFFF4EDEA)
    val NearBlack = Color(0xFF0B0A0C)
    val InnerRing = Color(0x380B0A0C) // 22% alpha of #0B0A0C
}

/**
 * Timing constants for the animated splash.
 * Adjust here to tweak the animation choreographies.
 */
object SplashTiming {
    const val COIN_SCALE_START = 0.92f
    const val COIN_SPRING_DAMPING = 0.75f
    const val COIN_SPRING_STIFFNESS = 140f // Gentle spring

    const val TILDE_DELAY_MS = 150L
    const val TILDE_DURATION_MS = 500

    const val WORDMARK_DELAY_MS = 500L
    const val WORDMARK_DURATION_MS = 300

    const val TOTAL_ANIM_TARGET_MS = 900L
    const val CROSSFADE_DURATION_MS = 250
}

/**
 * Process-level state tracking cold start vs warm resume / orientation changes.
 */
object BrandSplashState {
    @Volatile
    var hasShownSplash: Boolean = false
}

private const val TAG = "MoneyishSplash"

/**
 * In-app animated BrandSplash composable:
 * 1. Frame 0 visually matches the system splash (same #0B0A0C background, 160dp mint coin centered).
 * 2. Coin eases from 92% to 100% with a gentle spring.
 * 3. At +150ms the near-black tilde draws itself like a pen stroke over 500ms using PathMeasure.
 * 4. At +500ms the "Moneyish" cream wordmark fades in over 300ms.
 * 5. Runs in parallel with Room data load; exits only when BOTH animation completes and data is ready.
 * 6. Crossfades into Home over 250ms.
 */
@Composable
fun BrandSplash(
    isDataReady: Boolean,
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val splashStartRealtime = remember { SystemClock.elapsedRealtime() }

    var isAnimationFinished by remember { mutableStateOf(false) }
    var hasLoggedDataReady by remember { mutableStateOf(false) }

    // Check system animation settings (skip if animations disabled in Developer Options)
    val animationsDisabled = remember(context) {
        areSystemAnimationsDisabled(context)
    }

    val coinScale = remember { Animatable(if (animationsDisabled) 1.0f else SplashTiming.COIN_SCALE_START) }
    val tildeProgress = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }
    val wordmarkAlpha = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }

    // Intercept and ignore back press during splash
    BackHandler(enabled = true) { /* Consume back press */ }

    // Initial Splash Start Log
    LaunchedEffect(Unit) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Splash started at ${splashStartRealtime}ms (animationsDisabled=$animationsDisabled)")
        }

        if (animationsDisabled) {
            isAnimationFinished = true
            return@LaunchedEffect
        }

        // 1. Coin spring ease: 92% -> 100%
        launch {
            coinScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = SplashTiming.COIN_SPRING_DAMPING,
                    stiffness = SplashTiming.COIN_SPRING_STIFFNESS,
                ),
            )
        }

        // 2. Tilde draw: at +150ms over 500ms
        launch {
            delay(SplashTiming.TILDE_DELAY_MS)
            tildeProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = SplashTiming.TILDE_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }

        // 3. Wordmark fade: at +500ms over 300ms
        launch {
            delay(SplashTiming.WORDMARK_DELAY_MS)
            wordmarkAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = SplashTiming.WORDMARK_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }

        // 4. Track completion of the ~900ms animation choreography
        launch {
            delay(SplashTiming.TOTAL_ANIM_TARGET_MS)
            isAnimationFinished = true
            if (BuildConfig.DEBUG) {
                val elapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Animation finished in ${elapsed}ms")
            }
        }
    }

    // Log when Room data is ready
    LaunchedEffect(isDataReady) {
        if (isDataReady && !hasLoggedDataReady) {
            hasLoggedDataReady = true
            if (BuildConfig.DEBUG) {
                val elapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Data ready in ${elapsed}ms")
            }
        }
    }

    // Check dual exit gate: animation finished AND data is ready
    LaunchedEffect(isAnimationFinished, isDataReady) {
        if (isAnimationFinished && isDataReady) {
            if (BuildConfig.DEBUG) {
                val totalElapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Handoff to Home completed in ${totalElapsed}ms")
            }
            onSplashComplete()
        }
    }

    // Tilde geometry in 160x160 viewport: M34,88 C46,56 68,56 80,80 C92,104 114,104 126,72
    val tildePath = remember {
        Path().apply {
            moveTo(34f, 88f)
            cubicTo(46f, 56f, 68f, 56f, 80f, 80f)
            cubicTo(92f, 104f, 114f, 104f, 126f, 72f)
        }
    }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashColors.Background)
            .consumePointerPasses(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Animated Coin with Inner Ring & PathMeasure Tilde
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .semantics { contentDescription = "Moneyish" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    scale(coinScale.value) {
                        val coinRadius = size.minDimension / 2f
                        val centerOffset = center

                        // 1. Mint Coin Fill
                        drawCircle(
                            color = SplashColors.Mint,
                            radius = coinRadius,
                            center = centerOffset,
                        )

                        // 2. Thin Inner Ring (radius 66/80 of coin, stroke 3/160 of coin width, 22% alpha)
                        val innerRingRadius = coinRadius * (66f / 80f)
                        val innerRingStroke = size.width * (3f / 160f)
                        drawCircle(
                            color = SplashColors.InnerRing,
                            radius = innerRingRadius,
                            center = centerOffset,
                            style = Stroke(width = innerRingStroke),
                        )

                        // 3. Thick Near-Black Tilde Path (drawn dynamically via PathMeasure)
                        if (tildeProgress.value > 0f) {
                            pathMeasure.setPath(tildePath, false)
                            val pathLength = pathMeasure.length
                            val segmentPath = Path()
                            pathMeasure.getSegment(
                                startDistance = 0f,
                                stopDistance = pathLength * tildeProgress.value,
                                destination = segmentPath,
                                startWithMoveTo = true,
                            )

                            val scaleFactor = size.width / 160f
                            val strokeWidth = 16f * scaleFactor

                            withTransform({
                                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
                            }) {
                                drawPath(
                                    path = segmentPath,
                                    color = SplashColors.NearBlack,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Cream Wordmark ("Moneyish", Inter semibold 32sp)
            Text(
                text = "Moneyish",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                color = SplashColors.TextCream,
                modifier = Modifier.alpha(wordmarkAlpha.value),
            )
        }
    }
}

/**
 * Checks system animation setting (Settings.Global.ANIMATOR_DURATION_SCALE).
 */
private fun areSystemAnimationsDisabled(context: Context): Boolean {
    return runCatching {
        val durationScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f,
        )
        durationScale == 0f
    }.getOrDefault(false)
}

