package com.aditya.moneyish.feature.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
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
                        subtitle = "Frosted specular blur, translucent acrylic & fluid ambient lighting",
                        icon = Icons.Rounded.AutoAwesome,
                        iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                        iconTint = Color(0xFFA78BFA),
                        checked = state.liquidGlassEnabled,
                        onCheckedChange = { viewModel.setLiquidGlassEnabled(it) },
                    )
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

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth(),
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
            containerColor = colors.surface,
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
            containerColor = colors.surface,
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) colors.surfaceHigh else colors.surface,
        border = if (isSelected) BorderStroke(1.5.dp, colors.income) else null,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) colors.surfaceHigh else colors.surface,
        border = if (isSelected) BorderStroke(1.5.dp, colors.income) else null,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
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
