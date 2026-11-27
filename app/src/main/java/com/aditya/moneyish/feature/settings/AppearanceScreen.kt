package com.aditya.moneyish.feature.settings

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.GlassAmbientMode
import com.aditya.moneyish.core.design.GlassBackdropStyle
import com.aditya.moneyish.core.design.GlassPreset
import com.aditya.moneyish.core.design.LiquidGlassConfig
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import kotlin.math.roundToInt

private val POPULAR_CURRENCIES = listOf(
    "INR" to "Indian Rupee (₹)",
    "USD" to "US Dollar ($)",
    "EUR" to "Euro (€)",
    "GBP" to "British Pound (£)",
    "JPY" to "Japanese Yen (¥)",
    "CAD" to "Canadian Dollar ($)",
    "AUD" to "Australian Dollar ($)",
    "SGD" to "Singapore Dollar ($)",
    "AED" to "UAE Dirham (د.إ)",
    "CHF" to "Swiss Franc (Fr.)",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showCurrencySheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var expandGlassCustomizer by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "How it looks", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Group 1: Preferences (Currency & Language)
            SettingSectionCard {
                SettingRow(
                    title = "Currency",
                    subtitle = if (state.homeCurrency == "INR") "Indian Rupee · INR" else state.homeCurrency,
                    icon = Icons.Rounded.CurrencyRupee,
                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.2f),
                    iconTint = Color(0xFFA5B4FC),
                    trailingText = if (state.homeCurrency == "INR") "₹" else state.homeCurrency,
                    onClick = { showCurrencySheet = true },
                )
                SettingDivider(startIndent = 66.dp)

                SettingRow(
                    title = "Language",
                    subtitle = "Same as phone",
                    icon = Icons.Rounded.Language,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = "English",
                    onClick = { showLanguageSheet = true },
                )
            }

            // Group 2: THEME (3 Selectable Cards: Match system, Light, Dark)
            Column {
                Text(
                    text = "THEME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeOptionCard(
                        title = "Match system",
                        subtitle = "Auto",
                        icon = Icons.Rounded.BrightnessAuto,
                        isSelected = state.themeMode == "SYSTEM",
                        onClick = { viewModel.setThemeMode("SYSTEM") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeOptionCard(
                        title = "Light",
                        subtitle = "Day",
                        icon = Icons.Rounded.LightMode,
                        isSelected = state.themeMode == "LIGHT",
                        onClick = { viewModel.setThemeMode("LIGHT") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeOptionCard(
                        title = "Dark",
                        subtitle = "Night",
                        icon = Icons.Rounded.DarkMode,
                        isSelected = state.themeMode == "DARK",
                        onClick = { viewModel.setThemeMode("DARK") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Group 2.5: CUSTOM STYLING (Liquid Glass UI)
            Column {
                Text(
                    text = "CUSTOM STYLING",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )

                SettingSectionCard {
                    SettingSwitchRow(
                        title = "Liquid Glass UI",
                        subtitle = "GPU blur, backdrop vibrancy & optical lens refraction",
                        icon = Icons.Rounded.AutoAwesome,
                        iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                        iconTint = Color(0xFFA78BFA),
                        checked = state.liquidGlassEnabled,
                        onCheckedChange = { viewModel.setLiquidGlassEnabled(it) },
                    )

                    AnimatedVisibility(visible = state.liquidGlassEnabled) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingDivider(startIndent = 66.dp)
                            SettingExpandableRow(
                                title = "Customize glass",
                                subtitle = "Backdrop style, vibrancy, blur, refraction & battery",
                                icon = Icons.Rounded.Tune,
                                iconBgColor = colors.accent.copy(alpha = 0.18f),
                                iconTint = colors.accent,
                                expanded = expandGlassCustomizer,
                                onToggle = { expandGlassCustomizer = !expandGlassCustomizer },
                            ) {
                                LiquidGlassCustomizerPanel(
                                    config = state.liquidGlassConfig,
                                    onUpdate = viewModel::updateLiquidGlassConfig,
                                    onApplyPreset = viewModel::applyLiquidGlassPreset,
                                    onReset = viewModel::resetLiquidGlassDefaults,
                                )
                            }
                        }
                    }
                }
            }

            // Group 3: WHAT THE HOME RING SHOWS (2x2 Grid)
            Column {
                Text(
                    text = "WHAT THE HOME RING SHOWS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RingModeCard(
                            title = "LEFT TO SPEND",
                            desc = "Amount left against this month's budget",
                            isSelected = state.homeRingMode == "LEFT_TO_SPEND",
                            onClick = { viewModel.setHomeRingMode("LEFT_TO_SPEND") },
                            modifier = Modifier.weight(1f),
                        )
                        RingModeCard(
                            title = "SAFE TO SPEND",
                            desc = "Paced daily safe spending allowance",
                            isSelected = state.homeRingMode == "SAFE_TO_SPEND",
                            onClick = { viewModel.setHomeRingMode("SAFE_TO_SPEND") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RingModeCard(
                            title = "LEFT PER DAY",
                            desc = "Daily allowance for rest of the month",
                            isSelected = state.homeRingMode == "LEFT_PER_DAY",
                            onClick = { viewModel.setHomeRingMode("LEFT_PER_DAY") },
                            modifier = Modifier.weight(1f),
                        )
                        RingModeCard(
                            title = "PROFIT",
                            desc = "Income minus spending this month",
                            isSelected = state.homeRingMode == "PROFIT" || state.homeRingMode == "INCOME",
                            onClick = { viewModel.setHomeRingMode("PROFIT") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Group 4: STICKY NOTES RAIL (Left | Right Toggle)
            Column {
                Text(
                    text = "STICKY NOTES RAIL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )

                val isGlass = LocalLiquidGlassEnabled.current
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = glassSurfaceColor(colors.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(20.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sticky notes rail",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "The rail on Insights for goals, caps and quit habits",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }

                        // Segmented control [Left | Right]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceHigh,
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                val isLeft = state.stickyNotesRail == "LEFT"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isLeft) colors.income else Color.Transparent)
                                        .clickable { viewModel.setStickyNotesRail("LEFT") }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Left",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isLeft) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isLeft) Color(0xFF0F172A) else colors.textSecondary,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (!isLeft) colors.income else Color.Transparent)
                                        .clickable { viewModel.setStickyNotesRail("RIGHT") }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Right",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (!isLeft) FontWeight.Bold else FontWeight.Medium,
                                        color = if (!isLeft) Color(0xFF0F172A) else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Modal Bottom Sheet: Currency Selector
    if (showCurrencySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCurrencySheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Select Home Currency",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(POPULAR_CURRENCIES) { (code, name) ->
                        val selected = state.homeCurrency.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.surfaceHigh else Color.Transparent)
                                .clickable {
                                    viewModel.setHomeCurrency(code)
                                    showCurrencySheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.income,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Language Selector
    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                val languages = listOf("English (Default)", "Hindi (हिंदी)", "Spanish (Español)", "German (Deutsch)")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { lang ->
                        val isSelected = lang.startsWith("English")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.surfaceHigh else Color.Transparent)
                                .clickable {
                                    Toast.makeText(context, "Language set to $lang", Toast.LENGTH_SHORT).show()
                                    showLanguageSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.income,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = glassSurfaceColor(if (isSelected) colors.surfaceHigh else colors.surface),
        border = if (isSelected) BorderStroke(1.5.dp, colors.income) else null,
        modifier = modifier
            .liquidGlass(shape)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) colors.income else colors.textSecondary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun RingModeCard(
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = glassSurfaceColor(if (isSelected) colors.surfaceHigh else colors.surface),
        border = if (isSelected) BorderStroke(1.5.dp, colors.income) else null,
        modifier = modifier
            .liquidGlass(shape)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .height(95.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) colors.income else colors.textSecondary,
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.income),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }

            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = colors.textTertiary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquidGlassCustomizerPanel(
    config: LiquidGlassConfig,
    onUpdate: ((LiquidGlassConfig) -> LiquidGlassConfig) -> Unit,
    onApplyPreset: (GlassPreset) -> Unit,
    onReset: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Presets + Reset Row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassPreset.entries.forEach { preset ->
                val sample = LiquidGlassConfig.forPreset(
                    preset = preset,
                    enabled = config.enabled,
                    ambientMode = config.ambientMode,
                    backdropStyle = config.backdropStyle,
                )
                val isMatch = kotlin.math.abs(config.blurRadiusDp - sample.blurRadiusDp) < 1f &&
                    kotlin.math.abs(config.refractionAmountDp - sample.refractionAmountDp) < 1f &&
                    kotlin.math.abs(config.vibrancy - sample.vibrancy) < 0.05f &&
                    config.chromaticAberration == sample.chromaticAberration

                Surface(
                    shape = CircleShape,
                    color = if (isMatch) colors.accent.copy(alpha = 0.20f) else colors.surfaceHigh,
                    border = BorderStroke(1.dp, if (isMatch) colors.accent else Color.Transparent),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onApplyPreset(preset) },
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                        color = if (isMatch) colors.accent else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = colors.surfaceHigh,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onReset),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset defaults",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        // 2. Backdrop Style (Pure / Silk Glow / Aurora)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Backdrop Style",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
            Text(
                text = "Pure keeps a clean solid canvas; Silk Glow adds soft brand-matched mist",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = colors.textTertiary,
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GlassBackdropStyle.entries.forEach { style ->
                        val active = config.backdropStyle == style
                        Surface(
                            shape = CircleShape,
                            color = if (active) colors.accent else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { onUpdate { it.copy(backdropStyle = style) } },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.onCtaCream else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Ambient Backdrop Motion (Minimal Battery vs Live Flow)
        AnimatedVisibility(visible = config.backdropStyle != GlassBackdropStyle.PURE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Backdrop Motion",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Minimal battery holds light still; Live flow drifts slowly behind glass",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = colors.textTertiary,
                )
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            GlassAmbientMode.MINIMAL_BATTERY to "Minimal battery",
                            GlassAmbientMode.LIVE_FLOW to "Live flow",
                        ).forEach { (mode, label) ->
                            val active = config.ambientMode == mode
                            Surface(
                                shape = CircleShape,
                                color = if (active) colors.income else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { onUpdate { it.copy(ambientMode = mode) } },
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) colors.onCtaCream else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.surfaceHigh.copy(alpha = 0.65f))

        // 3. Optical Sliders
        GlassSliderControl(
            title = "Vibrancy",
            subtitle = "Increase saturation of the glass backdrop",
            valueLabel = "${((config.vibrancy * 100).roundToInt())}%",
            value = config.vibrancy,
            range = 0.5f..1.8f,
            onValueChange = { v -> onUpdate { it.copy(vibrancy = v) } },
        )
        GlassSliderControl(
            title = "Blur Radius",
            subtitle = "Amount of blur on the glass surface",
            valueLabel = "${config.blurRadiusDp.roundToInt()} dp",
            value = config.blurRadiusDp,
            range = 0f..36f,
            onValueChange = { v -> onUpdate { it.copy(blurRadiusDp = v) } },
        )
        GlassSliderControl(
            title = "Lens Refraction Height",
            subtitle = "Edge bezel width of rounded glass lens",
            valueLabel = "${config.refractionHeightDp.roundToInt()} dp",
            value = config.refractionHeightDp,
            range = 0f..28f,
            onValueChange = { v -> onUpdate { it.copy(refractionHeightDp = v) } },
        )
        GlassSliderControl(
            title = "Lens Refraction Amount",
            subtitle = "Optical bending strength along glass rims",
            valueLabel = "${config.refractionAmountDp.roundToInt()} dp",
            value = config.refractionAmountDp,
            range = 0f..50f,
            onValueChange = { v -> onUpdate { it.copy(refractionAmountDp = v) } },
        )
        GlassSliderControl(
            title = "Tint Opacity",
            subtitle = "Frosted surface fill for text contrast",
            valueLabel = "${(config.tintOpacity * 100).roundToInt()}%",
            value = config.tintOpacity,
            range = 0.05f..0.65f,
            onValueChange = { v -> onUpdate { it.copy(tintOpacity = v) } },
        )
        GlassSliderControl(
            title = "Specular Highlight",
            subtitle = "Brightness of reflective glass rims",
            valueLabel = "${(config.specularIntensity * 100).roundToInt()}%",
            value = config.specularIntensity,
            range = 0f..1.0f,
            onValueChange = { v -> onUpdate { it.copy(specularIntensity = v) } },
        )

        HorizontalDivider(color = colors.surfaceHigh.copy(alpha = 0.65f))

        // 4. Toggle Effects
        GlassToggleControl(
            title = "Chromatic Aberration",
            subtitle = "RGB dispersion along curved edges (API 33+)",
            checked = config.chromaticAberration,
            isDark = isDark,
            onCheckedChange = { v -> onUpdate { it.copy(chromaticAberration = v) } },
        )
        GlassToggleControl(
            title = "Depth Effect",
            subtitle = "Directional inner light bounce & elevation shadow",
            checked = config.depthEffect,
            isDark = isDark,
            onCheckedChange = { v -> onUpdate { it.copy(depthEffect = v) } },
        )
    }
}

@Composable
private fun GlassSliderControl(
    title: String,
    subtitle: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = MoneyishTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = colors.textTertiary,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceHigh,
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceHigh,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GlassToggleControl(
    title: String,
    subtitle: String,
    checked: Boolean,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MoneyishTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = colors.textTertiary,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) Color(0xFF0B0B0D) else Color.White,
                checkedTrackColor = colors.income,
                uncheckedThumbColor = colors.textPrimary,
                uncheckedTrackColor = colors.surfaceHigh,
            ),
        )
    }
}
