package com.aditya.moneyish.feature.moneyflow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

private val ScreenBackground: Color @Composable get() = glassScreenBackground(MoneyishTheme.colors.background)
private val CardBackground: Color @Composable get() = glassSurfaceColor(MoneyishTheme.colors.surface)
private val CardBorderColor: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val ControlPillBg: Color @Composable get() = glassSurfaceColor(MoneyishTheme.colors.surfaceHigh)
private val ControlPillBorder: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TextMuted: Color @Composable get() = MoneyishTheme.colors.textSecondary
private val TextTertiary: Color @Composable get() = MoneyishTheme.colors.textTertiary

/**
 * Dedicated Apple-style Dark Bento "Money Flow" Sankey Diagram screen:
 * Matches media_1795335292060_43c2c80a.jpg 1:1.
 * - Circular 40dp close (X) and share buttons.
 * - Metrics header: "Total spent", large bold amount, "Across X categories".
 * - Controls row: [ • Live | Demo ] and [ ₹ | % ].
 * - 24dp bento card containing custom SankeyCanvas with smooth month-swipe gesture.
 * - 2-column bento summary cards: Top Category & Biggest Payment.
 * - "‹ Swipe to switch months ›" footer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyFlowScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoneyFlowViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MoneyishTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Smooth horizontal swipe gesture state
    val dragOffsetX = remember { Animatable(0f) }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var showShareSheet by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 56.dp.toPx() }

    val categoryNodes = state.nodes.filter { it.column == 1 }
    val topCategory = categoryNodes.maxByOrNull { it.amount }
    val biggestPayment = state.nodes.filter {
        it.column == 2 && it.id != "dest_other_spends" && it.id != "exp_other"
    }.maxByOrNull { it.amount }

    val totalSpent = state.totalExpense
    val topCatPercent = if (totalSpent > 0f && topCategory != null) {
        Math.round((topCategory.amount / totalSpent) * 100f)
    } else 0
    val biggestPaymentPercent = if (totalSpent > 0f && biggestPayment != null) {
        Math.round((biggestPayment.amount / totalSpent) * 100f)
    } else 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val isGlass = LocalLiquidGlassEnabled.current
            // 1. Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Circular 40dp Close Button (X)
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (isGlass) {
                                Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                            } else {
                                Modifier
                                    .background(CardBackground, CircleShape)
                                    .border(BorderStroke(0.75.dp, CardBorderColor), CircleShape)
                            },
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Centered Title & Month
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Money Flow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                    )
                    Text(
                        text = state.monthTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp,
                    )
                }

                // Circular 40dp Share Button (iOS-style share box arrow)
                IconButton(
                    onClick = { showShareSheet = true },
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (isGlass) {
                                Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp)
                            } else {
                                Modifier
                                    .background(CardBackground, CircleShape)
                                    .border(BorderStroke(0.75.dp, CardBorderColor), CircleShape)
                            },
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.IosShare,
                        contentDescription = "Share Money Flow",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 2. Left-aligned Metrics Header: Total spent, big amount, categories count
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Total spent",
                    fontSize = 13.sp,
                    color = TextMuted,
                )
                Text(
                    text = "${state.currencySymbol}${formatNumber(totalSpent)}",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = "Across ${categoryNodes.size} ${if (categoryNodes.size == 1) "category" else "categories"}",
                    fontSize = 13.sp,
                    color = TextMuted,
                )
            }

            // 3. Controls Row: [ • Live | Demo ] & [ ₹ | % ]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Live / Demo Switch
                ModeSegmentedToggle(
                    isDemo = state.useSampleData,
                    onToggleLive = { if (state.useSampleData) viewModel.toggleSampleData() },
                    onToggleDemo = { if (!state.useSampleData) viewModel.toggleSampleData() },
                )

                // Currency / % Toggle Pill
                PillToggle(
                    currencySymbol = state.currencySymbol,
                    isPercentage = state.isPercentageMode,
                    onToggle = { viewModel.togglePercentageMode() },
                )
            }

            // 4. Main Chart Bento Card with Month-Switch Gesture
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        translationX = dragOffsetX.value
                    }
                        .draggable(
                            state = rememberDraggableState { delta ->
                                accumulatedDrag += delta
                                coroutineScope.launch {
                                    dragOffsetX.snapTo((accumulatedDrag * 0.35f).coerceIn(-120f, 120f))
                                }
                            },
                            orientation = Orientation.Horizontal,
                            onDragStarted = {
                                accumulatedDrag = 0f
                            },
                            onDragStopped = { velocity ->
                                if (accumulatedDrag > swipeThresholdPx || velocity > 350f) {
                                    viewModel.previousMonth()
                                } else if (accumulatedDrag < -swipeThresholdPx || velocity < -350f) {
                                    viewModel.nextMonth()
                                }
                                coroutineScope.launch {
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                                accumulatedDrag = 0f
                            },
                        )
                        .liquidGlass(RoundedCornerShape(24.dp), borderWidth = 0.75.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardBackground,
                border = if (isGlass) null else BorderStroke(0.75.dp, CardBorderColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp)
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                ) {
                    if (state.nodes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(Color(0x2210B981), CircleShape)
                                        .border(BorderStroke(1.dp, Color(0x3310B981)), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountTree,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = "No expenses logged in ${state.monthTitle}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Your Money Flow will automatically trace your income into category ribbons as you record transactions.",
                                    fontSize = 12.5.sp,
                                    color = TextMuted,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0x2238BDF8),
                                    border = BorderStroke(1.dp, Color(0x5538BDF8)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.toggleSampleData() },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "🎭 Preview with Demo Flow",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF7DD3FC),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        SankeyCanvas(
                            state = state,
                            onNodeSelected = { id -> viewModel.selectNode(id) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // 5. Bottom 2-Column Bento Summary Cards (Top Category & Biggest Payment)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Card 1: Top Category
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardBackground,
                    border = if (isGlass) null else BorderStroke(1.dp, CardBorderColor),
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlass(RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(topCategory?.color ?: Color(0xFFA78BFA), CircleShape),
                            )
                            Text(
                                text = "Top category",
                                fontSize = 11.5.sp,
                                color = TextMuted,
                            )
                        }

                        Text(
                            text = topCategory?.label ?: "None",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )

                        Text(
                            text = if (topCategory != null) {
                                "${state.currencySymbol}${formatNumber(topCategory.amount)} · $topCatPercent%"
                            } else "—",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                    }
                }

                // Card 2: Biggest Payment
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardBackground,
                    border = if (isGlass) null else BorderStroke(1.dp, CardBorderColor),
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlass(RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(biggestPayment?.color ?: Color(0xFFF59E0B), CircleShape),
                            )
                            Text(
                                text = "Biggest payment",
                                fontSize = 11.5.sp,
                                color = TextMuted,
                            )
                        }

                        Text(
                            text = biggestPayment?.label ?: "None",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )

                        Text(
                            text = if (biggestPayment != null) {
                                "${state.currencySymbol}${formatNumber(biggestPayment.amount)} · $biggestPaymentPercent%"
                            } else "—",
                            fontSize = 12.5.sp,
                            color = TextMuted,
                        )
                    }
                }
            }

            // 6. Sleek Month-Switch Footer
            Text(
                text = "‹ Swipe to switch months ›",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }

        // 7. Share & Export Modal Bottom Sheet
        if (showShareSheet) {
            ModalBottomSheet(
                onDismissRequest = { showShareSheet = false },
                containerColor = liquidGlassSheetContainerColor(colors.surface),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .background(Color(0x44FFFFFF), CircleShape),
                    )
                },
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Export Money Flow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = "${state.monthTitle} • High-resolution visual card",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontSize = 12.5.sp,
                        )
                    }

                    // Option 1: Save Image
                    Surface(
                        onClick = {
                            showShareSheet = false
                            MoneyFlowShareHelper.saveFlowCardToDevice(context, state)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1A10B981),
                        border = BorderStroke(1.dp, Color(0x3310B981)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0x2210B981), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save image to device",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Saves high-res PNG to Pictures/Moneyish",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }

                    // Option 2: Share to other apps
                    Surface(
                        onClick = {
                            showShareSheet = false
                            MoneyFlowShareHelper.shareFlowCard(context, state)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceHigh,
                        border = BorderStroke(0.75.dp, CardBorderColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(colors.background.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Share to other apps",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "WhatsApp, Instagram, X, or file transfer",
                                    color = TextMuted,
                                    fontSize = 12.sp,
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
private fun PillToggle(
    currencySymbol: String,
    isPercentage: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    Row(
        modifier = modifier
            .height(34.dp)
            .then(
                if (isGlass) {
                    Modifier.liquidGlass(RoundedCornerShape(18.dp), borderWidth = 1.dp)
                } else {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(ControlPillBg)
                        .border(BorderStroke(1.dp, ControlPillBorder), RoundedCornerShape(18.dp))
                },
            )
            .clickable { onToggle() }
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Currency Symbol option
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (!isPercentage) (if (isDark) Color(0xFF2A2838) else colors.surface) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = currencySymbol,
                color = if (!isPercentage) colors.textPrimary else TextMuted,
                fontWeight = if (!isPercentage) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.5.sp,
            )
        }

        // Percentage (%) option
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (isPercentage) (if (isDark) Color(0xFF2A2838) else colors.surface) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "%",
                color = if (isPercentage) colors.textPrimary else TextMuted,
                fontWeight = if (isPercentage) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.5.sp,
            )
        }
    }
}

@Composable
private fun ModeSegmentedToggle(
    isDemo: Boolean,
    onToggleLive: () -> Unit,
    onToggleDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    Row(
        modifier = modifier
            .height(34.dp)
            .then(
                if (isGlass) {
                    Modifier.liquidGlass(RoundedCornerShape(18.dp), borderWidth = 1.dp)
                } else {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(ControlPillBg)
                        .border(BorderStroke(1.dp, ControlPillBorder), RoundedCornerShape(18.dp))
                },
            )
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Live Data Option
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (!isDemo) (if (isDark) Color(0xFF242232) else colors.surface) else Color.Transparent)
                .clickable { onToggleLive() }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!isDemo) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(Color(0xFF10B981), CircleShape),
                    )
                }
                Text(
                    text = "Live",
                    color = if (!isDemo) colors.textPrimary else TextMuted,
                    fontWeight = if (!isDemo) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp,
                )
            }
        }

        // Demo Flow Option
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDemo) (if (isDark) Color(0xFF242232) else colors.surface) else Color.Transparent)
                .clickable { onToggleDemo() }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isDemo) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(Color(0xFF38BDF8), CircleShape),
                    )
                }
                Text(
                    text = "Demo",
                    color = if (isDemo) Color(0xFF38BDF8) else TextMuted,
                    fontWeight = if (isDemo) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

private fun formatNumber(amount: Float): String {
    return if (amount >= 1000f) {
        String.format(Locale.US, "%,.0f", amount)
    } else if (amount % 1f == 0f) {
        String.format(Locale.US, "%.0f", amount)
    } else {
        String.format(Locale.US, "%.1f", amount)
    }
}
