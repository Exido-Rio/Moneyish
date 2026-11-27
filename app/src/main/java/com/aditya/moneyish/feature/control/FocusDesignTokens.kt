package com.aditya.moneyish.feature.control

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.R
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.liquidGlass

/**
 * Shared design tokens and reusable chrome for all Focus screens & sheets,
 * adapting seamlessly between Dark and Light themes.
 */
@Immutable
data class FocusPalette(
    val bg: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val hairline: Color,
    val track: Color,
    val text: Color,
    val muted: Color,
    val tertiary: Color,
    val violet: Color,
    val amber: Color,
    val mint: Color,
    val destructive: Color,
    val habitGold: Color,
    val onAccent: Color,
)

val DarkFocusPalette = FocusPalette(
    bg = Color(0xFF0B0B0D),
    card = Color(0xFF141418),
    cardElevated = Color(0xFF1B1B21),
    border = Color(0xFF26262C),
    hairline = Color(0xFF23232A),
    track = Color(0xFF2A2A31),
    text = Color(0xFFF2F2F4),
    muted = Color(0xFF8A8A93),
    tertiary = Color(0xFF6B6B74),
    violet = Color(0xFFB79CFF),
    amber = Color(0xFFF5A524),
    mint = Color(0xFF2ED8A3),
    destructive = Color(0xFFE5484D),
    habitGold = Color(0xFFD4B982),
    onAccent = Color(0xFF0B0B0D),
)

val LightFocusPalette = FocusPalette(
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF7F7FA),
    border = Color(0xFFE2E2EA),
    hairline = Color(0xFFE8E8EF),
    track = Color(0xFFE4E4EC),
    text = Color(0xFF1C1C1E),
    muted = Color(0xFF636366),
    tertiary = Color(0xFF8E8E93),
    violet = Color(0xFF7C3AED),
    amber = Color(0xFFD97706),
    mint = Color(0xFF059669),
    destructive = Color(0xFFDC2626),
    habitGold = Color(0xFFB45309),
    onAccent = Color(0xFFFFFFFF),
)

fun currentFocusPalette(isDark: Boolean): FocusPalette =
    if (isDark) DarkFocusPalette else LightFocusPalette

object FocusColors {
    @Composable
    fun palette(): FocusPalette =
        currentFocusPalette(MoneyishTheme.colors.background.luminance() < 0.5f)

    val IsDark: Boolean @Composable get() = MoneyishTheme.colors.background.luminance() < 0.5f
    val Bg: Color @Composable get() = palette().bg
    val Card: Color @Composable get() = palette().card
    val CardElevated: Color @Composable get() = palette().cardElevated
    val Border: Color @Composable get() = palette().border
    val Hairline: Color @Composable get() = palette().hairline
    val Track: Color @Composable get() = palette().track
    val Text: Color @Composable get() = palette().text
    val Muted: Color @Composable get() = palette().muted
    val Tertiary: Color @Composable get() = palette().tertiary
    val Violet: Color @Composable get() = palette().violet
    val Amber: Color @Composable get() = palette().amber
    val Mint: Color @Composable get() = palette().mint
    val Destructive: Color @Composable get() = palette().destructive
    val HabitGold: Color @Composable get() = palette().habitGold
    val OnAccent: Color @Composable get() = palette().onAccent
}

fun focusTypeAccent(type: String, isDark: Boolean): Color {
    val palette = currentFocusPalette(isDark)
    return when (type) {
        "GOAL", "GOALS" -> palette.violet
        "CAP", "CAPS" -> palette.amber
        "QUIT" -> palette.mint
        else -> palette.habitGold
    }
}

@Composable
fun focusTypeAccent(type: String): Color =
    focusTypeAccent(type, FocusColors.IsDark)

fun focusTypeLabel(type: String): String = when (type) {
    "GOAL", "GOALS" -> "Goal"
    "CAP", "CAPS" -> "Cap"
    "QUIT" -> "Streak"
    "HABIT" -> "Habit"
    else -> type
}

@Composable
fun focusCardGradient(accent: Color): Brush {
    val isDark = FocusColors.IsDark
    return Brush.horizontalGradient(
        colors = listOf(
            accent.copy(alpha = if (isDark) 0.16f else 0.08f),
            accent.copy(alpha = if (isDark) 0.02f else 0.01f),
        ),
    )
}

fun focusTabularStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontSize = fontSizeSp.sp,
    fontWeight = fontWeight,
    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Shared 40dp rounded icon tile for Goals, Caps, and Quit Streaks.
 */
@Composable
fun FocusTypeIconTile(
    type: String,
    modifier: Modifier = Modifier,
    tileSize: Int = 40,
) {
    val accent = focusTypeAccent(type)
    Box(
        modifier = modifier
            .size(tileSize.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        when (type) {
            "GOAL", "GOALS" -> Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_focus_target),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            "CAP", "CAPS" -> Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_widget_shield),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            else -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Shared top bar used by both the populated Focus screen and the Empty State.
 */
@Composable
fun FocusBoardHeader(
    pinnedCount: Int,
    showEditButton: Boolean,
    onEditClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 44dp round glass target button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .then(
                        if (isGlass) {
                            Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(FocusColors.Card.copy(alpha = 0.78f))
                                .border(0.75.dp, FocusColors.Border, CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_focus_target),
                    contentDescription = "Focus",
                    tint = FocusColors.Violet,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Focus",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = FocusColors.Text,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = "$pinnedCount / 3 on board",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = FocusColors.Muted,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in 0 until 3) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (i < pinnedCount) {
                                            Modifier.background(FocusColors.Mint)
                                        } else {
                                            Modifier.border(1.dp, FocusColors.Muted, CircleShape)
                                        },
                                    ),
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showEditButton) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isGlass) Color.Transparent else FocusColors.Card.copy(alpha = 0.85f),
                        border = if (isGlass) null else BorderStroke(0.75.dp, FocusColors.Border),
                        modifier = Modifier
                            .height(32.dp)
                            .liquidGlass(CircleShape, borderWidth = 0.75.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Edit",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = FocusColors.Text,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .then(
                        if (isGlass) {
                            Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(FocusColors.Card.copy(alpha = 0.78f))
                                .border(0.75.dp, FocusColors.Border, CircleShape)
                        },
                    )
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add new Focus item",
                    tint = FocusColors.Text,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Shared sub-screen header with a 40dp round glass back button and optional right action.
 */
@Composable
fun FocusSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleTrailing: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .then(
                        if (isGlass) {
                            Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(FocusColors.Card.copy(alpha = 0.85f))
                                .border(0.75.dp, FocusColors.Border, CircleShape)
                        },
                    )
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = FocusColors.Text,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = FocusColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null || subtitleTrailing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = FocusColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        subtitleTrailing?.invoke()
                    }
                }
            }
        }

        if (trailingAction != null) {
            Spacer(Modifier.defaultMinSize(minWidth = 0.dp))
            trailingAction()
        }
    }
}

