package com.aditya.moneyish.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.R

/**
 * Inter is bundled locally (OFL; see docs/licenses/Inter-OFL.txt) because the
 * app is offline — no downloadable-fonts provider. Four static weights only,
 * to keep the APK small.
 */
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** Tabular figures so money values never shift width while animating. */
const val FEATURE_TABULAR_FIGURES = "tnum"

private val BaseType = TextStyle(fontFamily = InterFontFamily)

/**
 * Curated type scale (Apple-minimal: few sizes, clear hierarchy).
 * All money-bearing styles use tabular figures.
 */
val MoneyishTypography = Typography(
    // Hero money ("₹5,000")
    displayLarge = BaseType.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    ),
    // Screen titles ("Insights")
    headlineMedium = BaseType.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    // Card headlines
    titleMedium = BaseType.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    ),
    // Body
    bodyMedium = BaseType.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = BaseType.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    // Buttons
    labelLarge = BaseType.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    // Captions
    labelMedium = BaseType.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
    ),
    // Micro section labels ("LEFT TO SPEND") — pair with letterSpacing 0.6.sp
    labelSmall = BaseType.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
    ),
)

/** Money display styles; always tabular figures. */
object MoneyType {
    val display: TextStyle = MoneyishTypography.displayLarge
    val inline: TextStyle = MoneyishTypography.titleMedium
}
