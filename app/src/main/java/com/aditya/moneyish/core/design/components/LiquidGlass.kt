package com.aditya.moneyish.core.design.components

/*
 * Experimental Liquid Glass rendering engine (AGSL lens refraction, GPU blur & backdrop sampling).
 *
 * Status: Temporarily paused and hidden from user-facing toggles via
 * `LIQUID_GLASS_FEATURE_ENABLED = false` in `Theme.kt`. Kept in-tree for a future release where
 * glass styling will be scoped strictly to floating chrome (navigation dock, floating action pills,
 * and transient overlays) rather than scrollable content cards and settings lists.
 */

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.aditya.moneyish.core.design.GlassAmbientMode
import com.aditya.moneyish.core.design.GlassBackdropStyle
import com.aditya.moneyish.core.design.LiquidGlassConfig
import com.aditya.moneyish.core.design.LocalLiquidGlassConfig
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val LENS_REFRACTION_AGSL = """
uniform shader content;
uniform float2 size;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float chromaticAberration;

float radiusAt(float2 p, float4 r) {
    r.xy = (p.x > 0.0) ? r.yz : r.xw;
    r.x  = (p.y > 0.0) ? r.y : r.x;
    return r.x;
}

float sdRoundedBox(float2 p, float2 b, float4 r) {
    float rad = radiusAt(p, r);
    float2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

float2 gradSdRoundedBox(float2 p, float2 b, float4 r) {
    float e = 1.0;
    float dx = sdRoundedBox(p + float2(e, 0.0), b, r) - sdRoundedBox(p - float2(e, 0.0), b, r);
    float dy = sdRoundedBox(p + float2(0.0, e), b, r) - sdRoundedBox(p - float2(0.0, e), b, r);
    float2 g = float2(dx, dy);
    float len = length(g);
    return len > 0.0001 ? g / len : float2(0.0, 0.0);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float maxR = min(halfSize.x, halfSize.y);
    float4 clampedR = clamp(cornerRadii, float4(0.0), float4(maxR));
    float dist = sdRoundedBox(p, halfSize, clampedR);
    if (dist > 0.0 || refractionHeight <= 0.5 || refractionAmount <= 0.01) {
        return content.eval(coord);
    }

    float depth = -dist;
    if (depth >= refractionHeight) {
        return content.eval(coord);
    }

    float edgeT = clamp(1.0 - depth / refractionHeight, 0.0, 1.0);
    float lensCurve = edgeT * edgeT * (3.0 - 2.0 * edgeT);
    float2 normal = gradSdRoundedBox(p, halfSize, clampedR);
    float2 offset = -normal * refractionAmount * lensCurve;
    float2 samplePos = clamp(coord + offset, float2(0.5), size - float2(0.5));

    if (chromaticAberration > 0.5) {
        float2 caShift = normal * (refractionAmount * 0.16 * lensCurve);
        float2 posR = clamp(samplePos + caShift, float2(0.5), size - float2(0.5));
        float2 posB = clamp(samplePos - caShift, float2(0.5), size - float2(0.5));
        half rCh = content.eval(posR).r;
        half gCh = content.eval(samplePos).g;
        half bCh = content.eval(posB).b;
        half aCh = content.eval(samplePos).a;
        return half4(rCh, gCh, bCh, aCh);
    }
    return content.eval(samplePos);
}
"""

@Stable
class LiquidBackdropSourceState(
    val layer: GraphicsLayer,
) {
    var coordinates: LayoutCoordinates? by mutableStateOf(null)
    var hasRecordedFrame: Boolean by mutableStateOf(false)
}

@Composable
fun rememberLiquidBackdropSourceState(): LiquidBackdropSourceState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropSourceState(layer) }
}

/**
 * Provides the root aurora backdrop layer (drawn once in MainActivity or inside full-screen Dialogs)
 * and optional overlay backdrop layer (drawn in HomePager so FloatingNavDock refracts scrolling content).
 */
val LocalAuroraBackdropState = staticCompositionLocalOf<LiquidBackdropSourceState?> { null }
val LocalOverlayBackdropState = staticCompositionLocalOf<LiquidBackdropSourceState?> { null }

@Composable
fun ProvideAuroraBackdrop(
    state: LiquidBackdropSourceState,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAuroraBackdropState provides state, content = content)
}

@Composable
fun ProvideOverlayBackdrop(
    state: LiquidBackdropSourceState?,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalOverlayBackdropState provides state, content = content)
}

/**
 * Captures the decorated composable into [state.layer] without changing visual output.
 */
fun Modifier.liquidBackdropSource(state: LiquidBackdropSourceState): Modifier =
    this
        .onGloballyPositioned { coords ->
            state.coordinates = coords
        }
        .drawWithContent {
            state.layer.record {
                this@drawWithContent.drawContent()
            }
            state.hasRecordedFrame = true
            drawLayer(state.layer)
        }

/**
 * Helper to return transparent background when Liquid Glass UI is active so screens reveal
 * the shared aurora backdrop, while preserving exact Dark/Light solid backgrounds when OFF.
 */
@Composable
fun glassScreenBackground(defaultColor: Color): Color =
    if (LocalLiquidGlassEnabled.current) Color.Transparent else defaultColor

/**
 * Helper to return transparent surface fill when Liquid Glass UI is active on cards that also
 * apply `.liquidGlass(...)`, preserving exact solid surface colors when OFF.
 */
@Composable
fun glassSurfaceColor(defaultColor: Color): Color =
    if (LocalLiquidGlassEnabled.current) Color.Transparent else defaultColor

@RequiresApi(Build.VERSION_CODES.S)
private fun buildApi31GlassRenderEffect(
    config: LiquidGlassConfig,
    widthPx: Float,
    heightPx: Float,
    rTL: Float,
    rTR: Float,
    rBR: Float,
    rBL: Float,
    densityScale: Float,
): RenderEffect? {
    var effect: AndroidRenderEffect? = null

    val blurPx = (config.blurRadiusDp * densityScale).coerceAtLeast(0f)
    if (blurPx >= 0.5f) {
        effect = AndroidRenderEffect.createBlurEffect(
            blurPx,
            blurPx,
            Shader.TileMode.MIRROR,
        )
    }

    if (kotlin.math.abs(config.vibrancy - 1f) >= 0.02f) {
        val matrix = ColorMatrix().apply { setSaturation(config.vibrancy) }
        val cf = ColorMatrixColorFilter(matrix)
        effect = if (effect != null) {
            AndroidRenderEffect.createColorFilterEffect(cf, effect)
        } else {
            AndroidRenderEffect.createColorFilterEffect(cf)
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        widthPx >= 4f &&
        heightPx >= 4f
    ) {
        val refractHeightPx = config.refractionHeightDp * densityScale
        val refractAmountPx = config.refractionAmountDp * densityScale
        if (refractHeightPx > 0.5f && refractAmountPx > 0.25f) {
            val shader = RuntimeShader(LENS_REFRACTION_AGSL).apply {
                setFloatUniform("size", widthPx, heightPx)
                setFloatUniform("cornerRadii", rTL, rTR, rBR, rBL)
                setFloatUniform("refractionHeight", refractHeightPx)
                setFloatUniform("refractionAmount", refractAmountPx)
                setFloatUniform("chromaticAberration", if (config.chromaticAberration) 1f else 0f)
            }
            val lensEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
            effect = if (effect != null) {
                AndroidRenderEffect.createChainEffect(lensEffect, effect)
            } else {
                lensEffect
            }
        }
    }

    return effect?.asComposeRenderEffect()
}

private fun extractCornerRadiiPx(
    shape: Shape,
    size: Size,
    density: androidx.compose.ui.unit.Density,
): FloatArray {
    if (shape is CornerBasedShape) {
        return floatArrayOf(
            shape.topStart.toPx(size, density),
            shape.topEnd.toPx(size, density),
            shape.bottomEnd.toPx(size, density),
            shape.bottomStart.toPx(size, density),
        )
    }
    return floatArrayOf(0f, 0f, 0f, 0f)
}

/**
 * Applies GPU Liquid Glass rendering when enabled:
 * - Samples the captured backdrop layer (aurora or aurora + scrolling pager content) directly behind this node
 * - Applies Vibrancy (saturation), Blur Radius (API 31+), AGSL Lens Refraction + Chromatic Aberration (API 33+)
 * - Composites frosted tint + optional Depth Effect specular rim highlight & elevation shadow
 * - Draws foreground content untouched & razor-sharp on top
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.dp,
    blurRadius: Dp? = null,
    enabled: Boolean = LocalLiquidGlassEnabled.current,
    sampleOverlayContent: Boolean = false,
    tintOverride: Color? = null,
    includeDepthShadow: Boolean = true,
    fadeBottomBorder: Boolean = false,
): Modifier {
    if (!enabled) return this
    val baseConfig = LocalLiquidGlassConfig.current
    val config = if (blurRadius != null && baseConfig == LiquidGlassConfig(enabled = true)) {
        baseConfig.copy(blurRadiusDp = blurRadius.value)
    } else {
        baseConfig
    }.clamped()

    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val density = LocalDensity.current

    val auroraBackdrop = LocalAuroraBackdropState.current
    val overlayBackdrop = if (sampleOverlayContent) LocalOverlayBackdropState.current else null
    val effectLayer = rememberGraphicsLayer()

    var myCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var cardSize by remember { mutableStateOf(Size.Zero) }

    val cornerRadii = remember(shape, cardSize, density.density) {
        if (cardSize.width > 0f && cardSize.height > 0f) {
            extractCornerRadiiPx(shape, cardSize, density)
        } else {
            floatArrayOf(24f * density.density, 24f * density.density, 24f * density.density, 24f * density.density)
        }
    }

    val cachedRenderEffect = remember(
        config,
        cardSize.width.roundToInt(),
        cardSize.height.roundToInt(),
        cornerRadii[0].roundToInt(),
        cornerRadii[1].roundToInt(),
        cornerRadii[2].roundToInt(),
        cornerRadii[3].roundToInt(),
        density.density,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            cardSize.width >= 4f &&
            cardSize.height >= 4f
        ) {
            buildApi31GlassRenderEffect(
                config = config,
                widthPx = cardSize.width,
                heightPx = cardSize.height,
                rTL = cornerRadii[0],
                rTR = cornerRadii[1],
                rBR = cornerRadii[2],
                rBL = cornerRadii[3],
                densityScale = density.density,
            )
        } else {
            null
        }
    }

    val baseTintColor = tintOverride ?: if (isDark) Color(0xFF141822) else Color(0xFFFFFFFF)
    val lightBoost = if (!isDark && sampleOverlayContent) 0.14f else 0f
    val tintTopAlpha = (config.tintOpacity + (if (isDark) 0.14f else 0.38f + lightBoost)).coerceIn(0.08f, 0.90f)
    val tintBottomAlpha = (config.tintOpacity + (if (isDark) 0.04f else 0.22f + lightBoost)).coerceIn(0.05f, 0.82f)
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            baseTintColor.copy(alpha = tintTopAlpha),
            baseTintColor.copy(alpha = tintBottomAlpha),
        ),
    )

    val spec = if (config.depthEffect) config.specularIntensity else config.specularIntensity * 0.35f
    val borderBrush = if (fadeBottomBorder) {
        Brush.verticalGradient(
            0.0f to if (isDark) {
                Color.White.copy(alpha = (0.42f * spec).coerceIn(0.08f, 0.58f))
            } else {
                Color.White.copy(alpha = (0.95f * spec).coerceIn(0.35f, 0.98f))
            },
            0.30f to if (isDark) {
                Color.White.copy(alpha = (0.14f * spec).coerceIn(0.03f, 0.22f))
            } else {
                Color(0xFF94A3B8).copy(alpha = (0.28f * spec).coerceIn(0.10f, 0.36f))
            },
            0.78f to Color.Transparent,
            1.0f to Color.Transparent,
        )
    } else {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = (0.38f * spec).coerceIn(0.04f, 0.55f)),
                    Color.White.copy(alpha = (0.06f * spec).coerceIn(0.02f, 0.16f)),
                    Color.White.copy(alpha = (0.16f * spec).coerceIn(0.02f, 0.28f)),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = (0.95f * spec).coerceIn(0.25f, 0.98f)),
                    Color(0xFF94A3B8).copy(alpha = (0.28f * spec).coerceIn(0.10f, 0.34f)),
                    Color.White.copy(alpha = (0.70f * spec).coerceIn(0.16f, 0.80f)),
                )
            },
        )
    }

    val depthShadowModifier = if (includeDepthShadow && config.depthEffect) {
        Modifier.shadow(
            elevation = if (isDark) {
                if (sampleOverlayContent) 16.dp else 8.dp
            } else {
                if (sampleOverlayContent) 10.dp else 4.dp
            },
            shape = shape,
            ambientColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.07f),
            spotColor = if (isDark) Color.Black.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.10f),
        )
    } else {
        Modifier
    }

    return this
        .then(depthShadowModifier)
        .clip(shape)
        .onGloballyPositioned { coords ->
            myCoordinates = coords
            if (coords.isAttached) {
                cardSize = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
        }
        .drawWithContent {
            val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            val selfCoords = myCoordinates

            if (dstSize.width > 0 &&
                dstSize.height > 0 &&
                selfCoords != null &&
                selfCoords.isAttached &&
                cachedRenderEffect != null
            ) {
                val auroraCoords = auroraBackdrop?.coordinates
                val overlayCoords = overlayBackdrop?.coordinates
                val hasAurora = auroraBackdrop != null && auroraBackdrop.hasRecordedFrame &&
                    auroraCoords != null && auroraCoords.isAttached
                val hasOverlay = overlayBackdrop != null && overlayBackdrop.hasRecordedFrame &&
                    overlayCoords != null && overlayCoords.isAttached

                if (hasAurora || hasOverlay) {
                    val selfPos = selfCoords.positionInRoot()
                    effectLayer.renderEffect = cachedRenderEffect
                    effectLayer.record(size = dstSize) {
                        if (hasAurora) {
                            val aPos = auroraCoords!!.positionInRoot()
                            val dx = selfPos.x - aPos.x
                            val dy = selfPos.y - aPos.y
                            translate(-dx, -dy) {
                                drawLayer(auroraBackdrop!!.layer)
                            }
                        }
                        if (hasOverlay) {
                            val oPos = overlayCoords!!.positionInRoot()
                            val dx = selfPos.x - oPos.x
                            val dy = selfPos.y - oPos.y
                            translate(-dx, -dy) {
                                drawLayer(overlayBackdrop!!.layer)
                            }
                        }
                    }

                    val outline = shape.createOutline(size, layoutDirection, this)
                    val clip = Path().apply {
                        when (outline) {
                            is Outline.Rectangle -> addRect(outline.rect)
                            is Outline.Rounded -> addRoundRect(outline.roundRect)
                            is Outline.Generic -> addPath(outline.path)
                        }
                    }
                    clipPath(clip) {
                        drawLayer(effectLayer)
                    }
                }
            }

            // Frosted tint surface fill (maintains crisp legibility in Light & Dark themes)
            drawRect(brush = fillBrush)

            // Directional smoked-glass catchlight & inner depth shadow (kept subtle even on Pure canvas)
            if (config.depthEffect && config.specularIntensity > 0.05f) {
                val topSheenAlpha = if (isDark) 0.09f * config.specularIntensity else 0.28f * config.specularIntensity
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = topSheenAlpha),
                        0.30f to Color.Transparent,
                        1.0f to if (isDark) Color.Black.copy(alpha = 0.12f) else Color.Transparent,
                    ),
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (isDark) 0.055f else 0.16f) * config.specularIntensity),
                            Color.Transparent,
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.65f, size.height * 0.55f),
                    ),
                )
            }

            // Razor-sharp foreground children
            drawContent()
        }
        .border(
            BorderStroke(borderWidth, borderBrush),
            shape = shape,
        )
}

/**
 * Consumes any leftover pointer events in [PointerEventPass.Main] after descendants run,
 * preventing taps or drags on overlay dead-space / floating dock gaps from falling through
 * to screens or cards underneath.
 */
fun Modifier.consumePointerPasses(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            event.changes.forEach { change ->
                if (!change.isConsumed) change.consume()
            }
        }
    }
}

/**
 * Opaque smoked/frosted fallback container colors for ModalBottomSheets (which live in
 * separate native Android windows) so unblurred screen text never bleeds raw behind sheets.
 * Sheets needing full refraction + aurora backdrop wrap their content in [LiquidGlassSheetSurface].
 */
@Composable
fun liquidGlassSheetContainerColor(fallback: Color): Color {
    if (!LocalLiquidGlassEnabled.current) return fallback
    val isDark = MoneyishTheme.colors.background.luminance() < 0.5f
    return if (isDark) Color(0xFF141722) else Color(0xFFF6F7FB)
}

private fun findDialogWindow(view: View): Window? {
    var parent = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = parent.parent
    }
    return null
}

/**
 * Full Dark / Light / Liquid Glass container for ModalBottomSheets.
 * - Solid Dark & Light: crisp elevated card fill, subtle fading top rim & optional accent glow.
 * - Liquid Glass: enables cross-window blur-behind on supported devices, renders an opaque-backed
 *   sheet-scoped aurora + accent bloom backdrop captured for [Modifier.liquidGlass] AGSL edge
 *   refraction and frosted top sheen, and provides [LocalAuroraBackdropState] to inner glass cards.
 */
@Composable
fun LiquidGlassSheetSurface(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    solidBackground: Color? = null,
    solidBorderColor: Color? = null,
    topCornerRadius: Dp = 28.dp,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val sheetShape = remember(topCornerRadius) {
        RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius)
    }

    val view = LocalView.current
    if (isGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(view) {
            val dialogWindow = findDialogWindow(view)
            val wm = dialogWindow?.context?.getSystemService(WindowManager::class.java)
            val supportsBlur = wm?.isCrossWindowBlurEnabled == true
            if (dialogWindow != null && supportsBlur) {
                runCatching {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 24
                    }
                }
            }
            onDispose {
                if (dialogWindow != null && supportsBlur) {
                    runCatching {
                        dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    }
                }
            }
        }
    }

    val defaultSolidBg = solidBackground ?: if (isDark) Color(0xFF141418) else Color(0xFFFFFFFF)
    val defaultSolidBorder = solidBorderColor ?: if (isDark) Color(0xFF26262C) else Color(0xFFE2E2EA)

    if (!isGlass) {
        val rimBrush = Brush.verticalGradient(
            0.0f to defaultSolidBorder,
            0.42f to defaultSolidBorder.copy(alpha = 0.35f),
            0.85f to Color.Transparent,
            1.0f to Color.Transparent,
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(defaultSolidBg)
                .then(
                    if (accentColor != null) {
                        Modifier.background(
                            Brush.verticalGradient(
                                0.0f to accentColor.copy(alpha = if (isDark) 0.16f else 0.09f),
                                0.38f to accentColor.copy(alpha = if (isDark) 0.04f else 0.02f),
                                0.65f to Color.Transparent,
                            ),
                        )
                    } else {
                        Modifier
                    },
                )
                .border(width = 0.75.dp, brush = rimBrush, shape = sheetShape),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showDragHandle) {
                    SheetTopDragHandle(isDark = isDark, isGlass = false)
                }
                content()
            }
        }
        return
    }

    val sheetBackdropState = rememberLiquidBackdropSourceState()
    ProvideAuroraBackdrop(sheetBackdropState) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(sheetShape),
        ) {
            // Sheet-scoped opaque-backed atmospheric & accent backdrop so text stays crisp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidBackdropSource(sheetBackdropState),
            ) {
                LiquidAuroraBackdrop(modifier = Modifier.fillMaxSize())
                if (accentColor != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to accentColor.copy(alpha = if (isDark) 0.28f else 0.15f),
                                    0.32f to accentColor.copy(alpha = if (isDark) 0.09f else 0.05f),
                                    0.68f to Color.Transparent,
                                ),
                            ),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to if (isDark) {
                                        Color(0xFF2B324B).copy(alpha = 0.24f)
                                    } else {
                                        Color(0xFFDCE7F7).copy(alpha = 0.36f)
                                    },
                                    0.45f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }

            // Frosted Liquid Glass shell refracting & blurring the sheet backdrop
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = sheetShape,
                        borderWidth = 1.dp,
                        enabled = true,
                        includeDepthShadow = false,
                        fadeBottomBorder = true,
                    ),
            ) {
                if (showDragHandle) {
                    SheetTopDragHandle(isDark = isDark, isGlass = true)
                }
                content()
            }
        }
    }
}

@Composable
private fun SheetTopDragHandle(
    isDark: Boolean,
    isGlass: Boolean,
) {
    val handleColor = when {
        isGlass && isDark -> Color.White.copy(alpha = 0.26f)
        isGlass && !isDark -> Color(0xFF1C1C1E).copy(alpha = 0.18f)
        isDark -> Color(0xFF3E3E48)
        else -> Color(0xFFC8C8D2)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(handleColor),
        )
    }
}

/**
 * Ambient atmospheric lighting placed behind screens for Liquid Glass refraction.
 * - PURE: Zero ambient color blobs (pure clean charcoal/alabaster canvas)
 * - SILK_GLOW: Feathered full-bleed emerald + cool sapphire mist with zero hard edges
 * - AURORA: Richer feathered multi-hue clouds fading smoothly to transparent
 * Supports Minimal Battery (static) and Live Flow (gentle drift respecting Reduce Animations).
 */
@Composable
fun LiquidAuroraBackdrop(
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalLiquidGlassEnabled.current,
    config: LiquidGlassConfig = LocalLiquidGlassConfig.current,
) {
    if (!enabled) return
    val colors = MoneyishTheme.colors
    if (config.backdropStyle == GlassBackdropStyle.PURE) {
        // Opaque theme canvas prevents transparent #00000000 bleed into GPU blur filters on Light surfaces
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }
    val isDark = colors.background.luminance() < 0.5f
    val context = LocalContext.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val liveFlow = config.ambientMode == GlassAmbientMode.LIVE_FLOW && !reduceMotion

    val driftAngle = if (liveFlow) {
        val transition = rememberInfiniteTransition(label = "glassAuroraDrift")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "auroraPhase",
        )
        phase
    } else {
        0f
    }

    val vibrancyScale = (0.75f + (config.vibrancy - 1f) * 0.45f).coerceIn(0.55f, 1.35f)
    val sinPhase = sin(driftAngle.toDouble()).toFloat()
    val cosPhase = cos(driftAngle.toDouble()).toFloat()
    val sinSlow = sin((driftAngle * 0.8f).toDouble()).toFloat()
    val cosSlow = cos((driftAngle * 0.8f).toDouble()).toFloat()

    Canvas(modifier = modifier.fillMaxSize()) {
        // Base theme canvas prevents transparent #00000000 bleed into GPU blur filters on Light surfaces
        drawRect(color = colors.background)
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h).coerceAtLeast(1f)
        val driftPx = 28.dp.toPx()

        val dx1 = if (liveFlow) cosPhase * driftPx else 0f
        val dy1 = if (liveFlow) sinPhase * (driftPx * 0.75f) else 0f
        val dx2 = if (liveFlow) sinSlow * -(driftPx * 0.9f) else 0f
        val dy2 = if (liveFlow) cosSlow * (driftPx * 0.9f) else 0f
        val dx3 = if (liveFlow) cosPhase * (driftPx * 0.8f) else 0f
        val dy3 = if (liveFlow) sinPhase * -(driftPx * 0.7f) else 0f

        when (config.backdropStyle) {
            GlassBackdropStyle.PURE -> Unit
            GlassBackdropStyle.SILK_GLOW -> {
                // Restrained emerald + cool sapphire/teal wash tuned for dark/light finance UI
                drawSoftRadialGlow(
                    center = Offset(w * 0.90f + dx1, h * 0.10f + dy1),
                    radius = maxDim * 0.68f,
                    color = colors.income,
                    peakAlpha = (if (isDark) 0.13f else 0.15f) * vibrancyScale,
                )
                drawSoftRadialGlow(
                    center = Offset(w * -0.06f + dx2, h * 0.44f + dy2),
                    radius = maxDim * 0.66f,
                    color = if (isDark) Color(0xFF4F6DF5) else colors.gaugeRimSky,
                    peakAlpha = (if (isDark) 0.11f else 0.14f) * vibrancyScale,
                )
                drawSoftRadialGlow(
                    center = Offset(w * 0.94f + dx3, h * 0.88f + dy3),
                    radius = maxDim * 0.64f,
                    color = if (isDark) Color(0xFF2DD4BF) else colors.income,
                    peakAlpha = (if (isDark) 0.09f else 0.11f) * vibrancyScale,
                )
            }
            GlassBackdropStyle.AURORA -> {
                // Feathered multi-hue mesh with smooth falloff (zero hard circle edges)
                val baseAlpha = if (isDark) 0.19f else 0.22f
                drawSoftRadialGlow(
                    center = Offset(w * 0.88f + dx1, h * 0.12f + dy1),
                    radius = maxDim * 0.62f,
                    color = colors.income,
                    peakAlpha = baseAlpha * vibrancyScale,
                )
                drawSoftRadialGlow(
                    center = Offset(w * 0.06f + dx2, h * 0.46f + dy2),
                    radius = maxDim * 0.64f,
                    color = colors.accent,
                    peakAlpha = (baseAlpha - 0.02f) * vibrancyScale,
                )
                drawSoftRadialGlow(
                    center = Offset(w * 0.92f + dx3, h * 0.86f + dy3),
                    radius = maxDim * 0.56f,
                    color = colors.travel,
                    peakAlpha = (baseAlpha - 0.05f) * vibrancyScale,
                )
                drawSoftRadialGlow(
                    center = Offset(w * 0.14f + dx2 * 0.6f, h * 0.18f + dy3 * 0.6f),
                    radius = maxDim * 0.52f,
                    color = colors.gaugeRimSky,
                    peakAlpha = (baseAlpha - 0.05f) * vibrancyScale,
                )
            }
        }
    }
}

private fun DrawScope.drawSoftRadialGlow(
    center: Offset,
    radius: Float,
    color: Color,
    peakAlpha: Float,
) {
    val clamped = peakAlpha.coerceIn(0.02f, 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to color.copy(alpha = clamped),
            0.42f to color.copy(alpha = clamped * 0.42f),
            0.78f to color.copy(alpha = clamped * 0.10f),
            1.0f to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
