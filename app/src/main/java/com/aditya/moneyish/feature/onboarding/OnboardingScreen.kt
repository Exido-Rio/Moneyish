package com.aditya.moneyish.feature.onboarding

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.R
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.BrandMark
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.Money
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.util.Currency

private const val PAGE_COUNT = 3

private data class OnboardingCurrencyOption(
    val code: String,
    val symbol: String,
)

private val ONBOARDING_CURRENCIES = listOf(
    OnboardingCurrencyOption("INR", "₹"),
    OnboardingCurrencyOption("USD", "$"),
    OnboardingCurrencyOption("EUR", "€"),
    OnboardingCurrencyOption("GBP", "£"),
    OnboardingCurrencyOption("JPY", "¥"),
    OnboardingCurrencyOption("AED", "د.إ"),
    OnboardingCurrencyOption("SGD", "S$"),
    OnboardingCurrencyOption("CAD", "C$"),
    OnboardingCurrencyOption("AUD", "A$"),
)

private fun budgetPresetsForCurrency(code: String): List<Pair<String, String>> = when (code) {
    "INR" -> listOf(
        "₹15k" to "15000",
        "₹30k" to "30000",
        "₹50k" to "50000",
        "₹1L" to "100000",
    )
    "JPY" -> listOf(
        "¥100k" to "100000",
        "¥200k" to "200000",
        "¥350k" to "350000",
        "¥500k" to "500000",
    )
    else -> {
        val sym = runCatching { Currency.getInstance(code).getSymbol(Money.DISPLAY_LOCALE) }.getOrDefault("$")
        listOf(
            "${sym}1k" to "1000",
            "${sym}2.5k" to "2500",
            "${sym}5k" to "5000",
            "${sym}10k" to "10000",
        )
    }
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    isReplay: Boolean = false,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var budgetInput by rememberSaveable { mutableStateOf("") }
    var openingInput by rememberSaveable { mutableStateOf("") }
    var initializedExisting by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.currentBudgetMinor, state.openingBalanceMinor, state.homeCurrency, isReplay) {
        if (isReplay && !initializedExisting && state.resolved) {
            state.currentBudgetMinor?.takeIf { it > 0L }?.let {
                budgetInput = Money.formatDecimal(it, state.homeCurrency)
            }
            if (state.openingBalanceMinor != 0L) {
                openingInput = Money.formatDecimal(state.openingBalanceMinor, state.homeCurrency)
            }
            initializedExisting = true
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(
                context = context,
                uri = uri,
                onSuccess = {
                    Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
                    onFinished()
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    OnboardingContent(
        currencyCode = state.homeCurrency,
        themeMode = state.themeMode,
        liquidGlassEnabled = state.liquidGlassEnabled,
        budgetInput = budgetInput,
        openingInput = openingInput,
        isReplay = isReplay,
        isRestoring = state.isRestoring,
        onCurrencyChange = viewModel::setHomeCurrency,
        onThemeModeChange = viewModel::setThemeMode,
        onLiquidGlassToggle = viewModel::setLiquidGlassEnabled,
        onBudgetInputChange = { budgetInput = it },
        onOpeningInputChange = { openingInput = it },
        onRestoreBackup = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
        onSkip = { viewModel.skipOnboarding(isReplay = isReplay, onDone = onFinished) },
        onFinish = {
            val parsedBudget = Money.parseToMinor(budgetInput, state.homeCurrency)
            val parsedOpening = if (openingInput.isBlank()) null else Money.parseToMinor(openingInput, state.homeCurrency)
            viewModel.completeOnboarding(
                currencyCode = state.homeCurrency,
                budgetMinor = parsedBudget,
                openingBalanceMinor = parsedOpening,
                isReplay = isReplay,
                onDone = onFinished,
            )
        },
        modifier = modifier,
    )
}

@Composable
fun OnboardingContent(
    currencyCode: String,
    themeMode: String,
    liquidGlassEnabled: Boolean,
    budgetInput: String,
    openingInput: String,
    isReplay: Boolean,
    isRestoring: Boolean,
    onCurrencyChange: (String) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onLiquidGlassToggle: (Boolean) -> Unit,
    onBudgetInputChange: (String) -> Unit,
    onOpeningInputChange: (String) -> Unit,
    onRestoreBackup: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(initialPage = initialPage) { PAGE_COUNT }

    BackHandler(enabled = pagerState.currentPage > 0 || isReplay) {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (isReplay) {
            onSkip()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // 1. Minimal Top Bar: Back / Close | 3-step indicator | Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val showLeftAction = pagerState.currentPage > 0 || isReplay
            Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.CenterStart) {
                if (showLeftAction) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .then(
                                if (isGlass) {
                                    Modifier.liquidGlass(CircleShape, borderWidth = 1.dp)
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                        .border(1.dp, colors.surfaceHigh, CircleShape)
                                },
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                } else {
                                    onSkip()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (pagerState.currentPage > 0) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = if (pagerState.currentPage > 0) "Back" else "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Progress Dots / Active Pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(PAGE_COUNT) { index ->
                    val isSelected = index == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 7.dp,
                        animationSpec = MotionTokens.base(),
                        label = "stepDotWidth",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> colors.income
                            index < pagerState.currentPage -> colors.income.copy(alpha = 0.45f)
                            else -> colors.surfaceHigh
                        },
                        animationSpec = MotionTokens.base(),
                        label = "stepDotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }

            Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.CenterEnd) {
                if (pagerState.currentPage < PAGE_COUNT - 1) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkip()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 2. Swipeable Steps Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> WelcomeStep(
                    isDark = isDark,
                    isGlass = isGlass,
                    isReplay = isReplay,
                    isRestoring = isRestoring,
                    onRestoreBackup = onRestoreBackup,
                )
                1 -> BaselineStep(
                    currencyCode = currencyCode,
                    themeMode = themeMode,
                    liquidGlassEnabled = liquidGlassEnabled,
                    budgetInput = budgetInput,
                    openingInput = openingInput,
                    isDark = isDark,
                    isGlass = isGlass,
                    onCurrencyChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCurrencyChange(it)
                    },
                    onThemeModeChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onThemeModeChange(it)
                    },
                    onLiquidGlassToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLiquidGlassToggle(it)
                    },
                    onBudgetInputChange = onBudgetInputChange,
                    onOpeningInputChange = onOpeningInputChange,
                )
                else -> GesturesStep(
                    isDark = isDark,
                    isGlass = isGlass,
                )
            }
        }

        // 3. Bottom Primary CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val isLastPage = pagerState.currentPage == PAGE_COUNT - 1
            val ctaLabel = when {
                isLastPage && isReplay -> "Done"
                isLastPage -> "Start using Moneyish"
                pagerState.currentPage == 0 -> "Get started"
                else -> "Continue"
            }

            Button(
                onClick = {
                    if (isLastPage) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onFinish()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                AnimatedContent(
                    targetState = ctaLabel,
                    transitionSpec = { fadeIn(MotionTokens.short()) togetherWith fadeOut(MotionTokens.short()) },
                    label = "ctaLabel",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    isDark: Boolean,
    isGlass: Boolean,
    isReplay: Boolean,
    isRestoring: Boolean,
    onRestoreBackup: () -> Unit,
) {
    val colors = MoneyishTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(10.dp))

        // Brand Mark inside soft radial glow
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.income.copy(alpha = if (isDark) 0.24f else 0.16f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
            BrandMark(size = 78.dp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Moneyish",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = "Your money, lowkey.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.income,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Know what's safe to spend today — completely offline, without bank logins or cloud noise.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        // 3 Privacy & Design Promise Rows
        val cardShape = RoundedCornerShape(24.dp)
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                PromiseRow(
                    icon = Icons.Rounded.CloudOff,
                    iconBg = colors.income.copy(alpha = if (isDark) 0.18f else 0.12f),
                    iconTint = colors.income,
                    title = "100% Offline",
                    subtitle = "Zero internet permission, zero trackers, no account needed.",
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                    thickness = 0.75.dp,
                    color = colors.surfaceHigh,
                )
                PromiseRow(
                    icon = Icons.Rounded.Lock,
                    iconBg = colors.accent.copy(alpha = if (isDark) 0.18f else 0.12f),
                    iconTint = colors.accent,
                    title = "Hardware-Encrypted Vault",
                    subtitle = "Protected inside SQLCipher with an Android Keystore key.",
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                    thickness = 0.75.dp,
                    color = colors.surfaceHigh,
                )
                PromiseRow(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconBg = colors.travel.copy(alpha = if (isDark) 0.18f else 0.12f),
                    iconTint = colors.travel,
                    title = "Calm Daily Pace",
                    subtitle = "Unpaid bills are reserved first so today's limit stays honest.",
                )
            }
        }

        if (!isReplay) {
            Surface(
                onClick = { if (!isRestoring) onRestoreBackup() },
                shape = RoundedCornerShape(14.dp),
                color = glassSurfaceColor(colors.surface),
                border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
                modifier = Modifier.liquidGlass(RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isRestoring) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.income,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = if (isRestoring) "Restoring backup…" else "Already have a backup? Restore JSON",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PromiseRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
) {
    val colors = MoneyishTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                fontSize = 15.sp,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun BaselineStep(
    currencyCode: String,
    themeMode: String,
    liquidGlassEnabled: Boolean,
    budgetInput: String,
    openingInput: String,
    isDark: Boolean,
    isGlass: Boolean,
    onCurrencyChange: (String) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onLiquidGlassToggle: (Boolean) -> Unit,
    onBudgetInputChange: (String) -> Unit,
    onOpeningInputChange: (String) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val currencySymbol = remember(currencyCode) {
        Money.currencySymbol(currencyCode)
    }
    val presets = remember(currencyCode) { budgetPresetsForCurrency(currencyCode) }
    val today = remember { LocalDate.now() }
    val daysLeftInMonth = remember(today) { (today.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1) }
    val parsedBudgetMinor = remember(budgetInput, currencyCode) { Money.parseToMinor(budgetInput, currencyCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Set your baseline",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = "Pick your currency, look, and an optional monthly limit.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        // Card 1: Currency & Appearance
        val cardShape = RoundedCornerShape(24.dp)
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "HOME CURRENCY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                    letterSpacing = 1.sp,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ONBOARDING_CURRENCIES.forEach { option ->
                        val selected = option.code.equals(currencyCode, ignoreCase = true)
                        Surface(
                            onClick = { onCurrencyChange(option.code) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.income.copy(alpha = if (isDark) 0.18f else 0.14f) else colors.surfaceHigh,
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 0.dp,
                                color = if (selected) colors.income else Color.Transparent,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = option.symbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.income else colors.textPrimary,
                                )
                                Text(
                                    text = option.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.surfaceHigh)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        letterSpacing = 1.sp,
                    )

                    // Quick Liquid Glass Pill — hidden while paused via LIQUID_GLASS_FEATURE_ENABLED;
                    // planned to return later scoped to floating controls.
                    if (com.aditya.moneyish.core.design.LIQUID_GLASS_FEATURE_ENABLED) {
                        Surface(
                            onClick = { onLiquidGlassToggle(!liquidGlassEnabled) },
                            shape = CircleShape,
                            color = if (liquidGlassEnabled) colors.accent.copy(alpha = if (isDark) 0.22f else 0.14f) else colors.surfaceHigh,
                            border = BorderStroke(
                                width = if (liquidGlassEnabled) 1.dp else 0.dp,
                                color = if (liquidGlassEnabled) colors.accent else Color.Transparent,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (liquidGlassEnabled) colors.accent else colors.textSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (liquidGlassEnabled) "Glass On" else "Liquid Glass",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (liquidGlassEnabled) colors.textPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeChip(
                        label = "System",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = themeMode == "SYSTEM",
                        onClick = { onThemeModeChange("SYSTEM") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeChip(
                        label = "Light",
                        icon = Icons.Rounded.LightMode,
                        selected = themeMode == "LIGHT",
                        onClick = { onThemeModeChange("LIGHT") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeChip(
                        label = "Dark",
                        icon = Icons.Rounded.DarkMode,
                        selected = themeMode == "DARK",
                        onClick = { onThemeModeChange("DARK") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Card 2: Monthly Budget & Optional Opening Balance
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "MONTHLY BUDGET",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "Optional",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                }

                // Large clean amount input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceHigh.copy(alpha = if (isGlass) 0.55f else 0.75f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = currencySymbol,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = colors.income,
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (budgetInput.isEmpty()) {
                            Text(
                                text = "0",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = colors.textTertiary.copy(alpha = 0.65f),
                            )
                        }
                        BasicTextField(
                            value = budgetInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    onBudgetInputChange(filtered)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 28.sp,
                                color = colors.textPrimary,
                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            ),
                            cursorBrush = SolidColor(colors.income),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Quick budget presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { (label, rawVal) ->
                        val isMatch = budgetInput == rawVal
                        Surface(
                            onClick = { onBudgetInputChange(rawVal) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMatch) colors.income.copy(alpha = if (isDark) 0.18f else 0.14f) else colors.surfaceHigh,
                            border = BorderStroke(
                                width = if (isMatch) 1.dp else 0.dp,
                                color = if (isMatch) colors.income else Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isMatch) colors.income else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }

                // Live Safe-to-Spend pace preview when a budget is entered
                if (parsedBudgetMinor != null && parsedBudgetMinor > 0L) {
                    val rawPerDay = parsedBudgetMinor / daysLeftInMonth
                    val wholeRupeePerDay = (rawPerDay / 100L) * 100L
                    val perDayText = Money.formatMinorWhole(wholeRupeePerDay, currencyCode)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.income.copy(alpha = if (isDark) 0.12f else 0.10f),
                        border = BorderStroke(0.75.dp, colors.income.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "About $perDayText / day across the $daysLeftInMonth remaining days this month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.surfaceHigh)

                // Optional starting balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Starting balance",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Optional · for Net Worth",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.5.sp,
                            color = colors.textTertiary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceHigh.copy(alpha = if (isGlass) 0.55f else 0.75f))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = currencySymbol,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.textSecondary,
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (openingInput.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = colors.textTertiary.copy(alpha = 0.65f),
                                )
                            }
                            BasicTextField(
                                value = openingInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1) {
                                        onOpeningInputChange(filtered)
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                ),
                                cursorBrush = SolidColor(colors.income),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ThemeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.income.copy(alpha = if (isDark) 0.18f else 0.14f) else colors.surfaceHigh,
        border = BorderStroke(
            width = if (selected) 1.25.dp else 0.dp,
            color = if (selected) colors.income else Color.Transparent,
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.income else colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
        }
    }
}

@Composable
private fun GesturesStep(
    isDark: Boolean,
    isGlass: Boolean,
) {
    val colors = MoneyishTheme.colors
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Three quiet gestures",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = "Built to log in seconds, then stay out of your way.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        // Card 1: Flick to Log
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.income.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwipeVertical,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Flick to save",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.spend.copy(alpha = if (isDark) 0.14f else 0.10f),
                        border = BorderStroke(0.75.dp, colors.spend.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = colors.spend,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Flick down · Expense",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.income.copy(alpha = if (isDark) 0.14f else 0.10f),
                        border = BorderStroke(0.75.dp, colors.income.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Flick up · Income",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }

                Text(
                    text = "Tap + on any screen to enter an amount, or long-press + to repeat one of your last 3 notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    lineHeight = 18.sp,
                )
            }
        }

        // Card 2: 4-Screen Hub & Floating Dock Preview
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Four focused screens",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )

                // Authentic miniature FloatingNavDock
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = colors.surfaceHigh.copy(alpha = if (isGlass) 0.55f else 0.9f),
                        border = BorderStroke(0.75.dp, colors.surfaceHigh),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_nav_home_apple),
                                contentDescription = "Home",
                                tint = colors.income,
                                modifier = Modifier.size(20.dp),
                            )
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_focus_target),
                                contentDescription = "Focus",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.income),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add",
                                    tint = colors.onCtaCream,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_nav_calendar_apple),
                                contentDescription = "Calendar",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_nav_insights_apple),
                                contentDescription = "Insights",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Swipe between Home, Focus, Calendar, and Insights, or tap the gear on Home anytime for Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    lineHeight = 18.sp,
                )
            }
        }

        // Card 3: One-offs & Recurring Bills
        Surface(
            shape = cardShape,
            color = glassSurfaceColor(colors.surface),
            border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cardShape),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Keep your daily pace honest",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Add monthly recurring bills so they're reserved upfront, and mark unusual purchases as One-off inside the editor so they don't skew your daily budget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    lineHeight = 18.sp,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Preview(
    name = "Onboarding Step 1 - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun OnboardingStep1DarkPreview() {
    MoneyishTheme(themeMode = "DARK") {
        OnboardingContent(
            currencyCode = "INR",
            themeMode = "DARK",
            liquidGlassEnabled = false,
            budgetInput = "",
            openingInput = "",
            isReplay = false,
            isRestoring = false,
            onCurrencyChange = {},
            onThemeModeChange = {},
            onLiquidGlassToggle = {},
            onBudgetInputChange = {},
            onOpeningInputChange = {},
            onRestoreBackup = {},
            onSkip = {},
            onFinish = {},
            initialPage = 0,
        )
    }
}

@Preview(
    name = "Onboarding Step 2 - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun OnboardingStep2LightPreview() {
    MoneyishTheme(themeMode = "LIGHT") {
        OnboardingContent(
            currencyCode = "INR",
            themeMode = "LIGHT",
            liquidGlassEnabled = false,
            budgetInput = "30000",
            openingInput = "12000",
            isReplay = false,
            isRestoring = false,
            onCurrencyChange = {},
            onThemeModeChange = {},
            onLiquidGlassToggle = {},
            onBudgetInputChange = {},
            onOpeningInputChange = {},
            onRestoreBackup = {},
            onSkip = {},
            onFinish = {},
            initialPage = 1,
        )
    }
}

@Preview(
    name = "Onboarding Step 3 - Glass",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun OnboardingStep3GlassPreview() {
    MoneyishTheme(themeMode = "DARK", isLiquidGlassEnabled = true) {
        OnboardingContent(
            currencyCode = "INR",
            themeMode = "DARK",
            liquidGlassEnabled = true,
            budgetInput = "30000",
            openingInput = "",
            isReplay = false,
            isRestoring = false,
            onCurrencyChange = {},
            onThemeModeChange = {},
            onLiquidGlassToggle = {},
            onBudgetInputChange = {},
            onOpeningInputChange = {},
            onRestoreBackup = {},
            onSkip = {},
            onFinish = {},
            initialPage = 2,
        )
    }
}
