package com.aditya.moneyish.core.design.splash

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.components.BrandLogoSpec
import com.aditya.moneyish.core.design.components.consumePointerPasses
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Brand color tokens for Moneyish Day & Night launch screens.
 */
object SplashColors {
    val Background = Color(0xFF0B0A0C)
    val LightBackground = Color(0xFFF2F2F7)
    val Mint = BrandLogoSpec.MintMid
    val TextCream = Color(0xFFF4EDEA)
    val TextLightPrimary = Color(0xFF14181F)
    val TaglineDark = Color(0xFF9E9EA8)
    val TaglineLight = Color(0xFF636366)
    val NearBlack = BrandLogoSpec.InkDark
    val InnerRing = BrandLogoSpec.InnerRingColor
}

/**
 * Timing constants for the launch choreography (~680ms sequence + 220ms exit).
 */
object SplashTiming {
    const val COIN_SIZE_DP = 144f
    const val COIN_SCALE_PEAK = 1.045f

    const val TILDE_DELAY_MS = 60L
    const val TILDE_DURATION_MS = 400

    const val SHEEN_DELAY_MS = 220L
    const val SHEEN_DURATION_MS = 380

    const val WORDMARK_DELAY_MS = 280L
    const val WORDMARK_DURATION_MS = 300

    const val TOTAL_ANIM_TARGET_MS = 680L
    const val CROSSFADE_DURATION_MS = 220
}

/**
 * Process-level state tracking cold start vs warm resume / configuration changes.
 */
object BrandSplashState {
    @Volatile
    var hasShownSplash: Boolean = false
}

private const val TAG = "MoneyishSplash"
private val InkStrokeEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Animated BrandSplash aligned pixel-for-pixel with Android 12+ system splash on frame 0:
 * 1. Centered 144dp mint coin starts at scale 1.0f matching `ic_splash_coin` viewport -> zero jump.
 * 2. Gentle mint ambient halo bloom + spring breath (1.0f -> 1.045f -> 1.0f).
 * 3. Canonical "~" wave strokes across over 400ms via PathMeasure + inner rim glint sweep.
 * 4. "Moneyish" wordmark + "Your money, lowkey." rise cleanly below center without shifting the coin.
 * 5. Exits only once BOTH animation completion and initial Room load succeed.
 */
@Composable
fun BrandSplash(
    isDataReady: Boolean,
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
) {
    val context = LocalContext.current
    val splashStartRealtime = remember { SystemClock.elapsedRealtime() }

    var isAnimationFinished by remember { mutableStateOf(false) }
    var hasLoggedDataReady by remember { mutableStateOf(false) }

    val animationsDisabled = remember(context) {
        areSystemAnimationsDisabled(context)
    }

    val coinScale = remember { Animatable(1.0f) }
    val auraProgress = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }
    val tildeProgress = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }
    val rimGlintProgress = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }
    val wordmarkProgress = remember { Animatable(if (animationsDisabled) 1.0f else 0.0f) }

    val bgColor = if (isDark) SplashColors.Background else SplashColors.LightBackground
    val wordmarkColor = if (isDark) SplashColors.TextCream else SplashColors.TextLightPrimary
    val taglineColor = if (isDark) SplashColors.TaglineDark else SplashColors.TaglineLight

    BackHandler(enabled = true) { /* Consume back press during cold launch */ }

    LaunchedEffect(Unit) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Splash started at ${splashStartRealtime}ms (isDark=$isDark, animationsDisabled=$animationsDisabled)")
        }

        if (animationsDisabled) {
            isAnimationFinished = true
            return@LaunchedEffect
        }

        // 1. Coin tactile breath: 1.0 -> 1.045 -> 1.0 (starts matched at 1.0 with system splash)
        launch {
            coinScale.animateTo(
                targetValue = SplashTiming.COIN_SCALE_PEAK,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            )
            coinScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }

        // 2. Soft radial mint aura bloom
        launch {
            auraProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            )
        }

        // 3. Ink nib tilde draw via PathMeasure
        launch {
            delay(SplashTiming.TILDE_DELAY_MS)
            tildeProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = SplashTiming.TILDE_DURATION_MS,
                    easing = InkStrokeEasing,
                ),
            )
        }

        // 4. Specular inner rim sheen sweep
        launch {
            delay(SplashTiming.SHEEN_DELAY_MS)
            rimGlintProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = SplashTiming.SHEEN_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }

        // 5. Wordmark + tagline rise & fade independently below center
        launch {
            delay(SplashTiming.WORDMARK_DELAY_MS)
            wordmarkProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = SplashTiming.WORDMARK_DURATION_MS,
                    easing = InkStrokeEasing,
                ),
            )
        }

        // 6. Minimum choreography gate
        launch {
            delay(SplashTiming.TOTAL_ANIM_TARGET_MS)
            isAnimationFinished = true
            if (BuildConfig.DEBUG) {
                val elapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Animation finished in ${elapsed}ms")
            }
        }
    }

    LaunchedEffect(isDataReady) {
        if (isDataReady && !hasLoggedDataReady) {
            hasLoggedDataReady = true
            if (BuildConfig.DEBUG) {
                val elapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Data ready in ${elapsed}ms")
            }
        }
    }

    LaunchedEffect(isAnimationFinished, isDataReady) {
        if (isAnimationFinished && isDataReady) {
            if (BuildConfig.DEBUG) {
                val totalElapsed = SystemClock.elapsedRealtime() - splashStartRealtime
                Log.d(TAG, "Handoff to Home completed in ${totalElapsed}ms")
            }
            onSplashComplete()
        }
    }

    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .consumePointerPasses(),
        contentAlignment = Alignment.Center,
    ) {
        // Soft ambient mint bloom behind centered coin
        val auraT = auraProgress.value
        if (auraT > 0.01f) {
            val auraPeak = (if (isDark) 0.22f else 0.26f) * kotlin.math.sin(auraT * Math.PI).toFloat()
                .coerceAtLeast(if (auraT >= 1f) 0f else 0.06f)
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size((SplashTiming.COIN_SIZE_DP * (1.25f + 0.45f * auraT)).dp),
            ) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to SplashColors.Mint.copy(alpha = (auraPeak + (if (isDark) 0.07f else 0.09f)).coerceIn(0f, 0.30f)),
                        0.55f to SplashColors.Mint.copy(alpha = (auraPeak * 0.4f).coerceIn(0f, 0.14f)),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )
            }
        }

        // Coin pinned strictly at screen center to match OS SplashScreen frame 0
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(SplashTiming.COIN_SIZE_DP.dp)
                .semantics { contentDescription = "Moneyish" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val diameter = minOf(w, h)
                val coinRadius = diameter / 2f

                scale(coinScale.value) {
                    // 1. Mint Luster Coin Base
                    drawCircle(
                        brush = BrandLogoSpec.mintBrush(diameter),
                        radius = coinRadius,
                        center = center,
                    )

                    // 2. Subtle top-left bevel highlight matching ic_splash_coin
                    val bevelRadius = coinRadius * 0.965f
                    val bevelTopLeft = Offset(center.x - bevelRadius, center.y - bevelRadius)
                    drawArc(
                        color = BrandLogoSpec.TopBevelColor,
                        startAngle = -142f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = bevelTopLeft,
                        size = Size(bevelRadius * 2f, bevelRadius * 2f),
                        style = Stroke(width = diameter * 0.017f, cap = StrokeCap.Round),
                    )

                    // 3. Recessed Inner Ring
                    val ringRadius = coinRadius * BrandLogoSpec.INNER_RING_RATIO
                    val ringStroke = diameter * BrandLogoSpec.INNER_RING_STROKE_RATIO
                    drawCircle(
                        color = BrandLogoSpec.InnerRingColor,
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = ringStroke),
                    )

                    // 4. Sweeping Inner Rim Glint
                    val glintT = rimGlintProgress.value
                    if (glintT in 0.02f..0.98f) {
                        val glintAlpha = kotlin.math.sin(glintT * Math.PI).toFloat() * 0.65f
                        val glintTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                        drawArc(
                            color = Color.White.copy(alpha = glintAlpha),
                            startAngle = -150f + glintT * 190f,
                            sweepAngle = 56f,
                            useCenter = false,
                            topLeft = glintTopLeft,
                            size = Size(ringRadius * 2f, ringRadius * 2f),
                            style = Stroke(width = ringStroke * 1.4f, cap = StrokeCap.Round),
                        )
                    }

                    // 5. Pen-Drawn Canonical "~" Wave
                    if (tildeProgress.value > 0f) {
                        val fullTilde = BrandLogoSpec.buildTildePath(diameter)
                        pathMeasure.setPath(fullTilde, false)
                        val segmentPath = Path()
                        pathMeasure.getSegment(
                            startDistance = 0f,
                            stopDistance = pathMeasure.length * tildeProgress.value,
                            destination = segmentPath,
                            startWithMoveTo = true,
                        )

                        drawPath(
                            path = segmentPath,
                            color = BrandLogoSpec.InkDark,
                            style = Stroke(
                                width = diameter * BrandLogoSpec.LARGE_TILDE_STROKE_RATIO,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }

        // Wordmark anchored independently below the centered coin
        val wmT = wordmarkProgress.value
        val wmOffsetDp = ((1f - wmT) * 10f).dp
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (112.dp + wmOffsetDp))
                .alpha(wmT),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Moneyish",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                letterSpacing = (-0.5).sp,
                color = wordmarkColor,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Your money, lowkey.",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = taglineColor,
            )
        }
    }
}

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
