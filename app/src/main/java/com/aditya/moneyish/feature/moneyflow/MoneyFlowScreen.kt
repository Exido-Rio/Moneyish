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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

// Petroleum teal palette matching reference screenshot
private val ScreenBgTop = Color(0xFF091E21)
private val ScreenBgMid = Color(0xFF051214)
private val ScreenBgBottom = Color(0xFF020708)

private val CardBgTop = Color(0xFF0F2B2E)
private val CardBgBottom = Color(0xFF08191B)
private val CardBorderColor = Color(0x332DD4BF)
private val ButtonTealBg = Color(0x221FA898)
private val ButtonTealBorder = Color(0x2B2DD4BF)
private val TextTealMuted = Color(0xFF8BA5A2)
private val TextBodyMuted = Color(0xFF8FA9A5)

/**
 * Dedicated "Money Flow" Sankey Diagram screen:
 * - Top app bar with circular Close (X) button, title + month, direct Save button, and Share menu
 * - Smooth horizontal swipe gestures to seamlessly switch between months
 * - Petroleum gradient container card (440dp) with currency / % pill toggle
 * - Explicit toggle between Live Data & Demo Flow
 * - High-resolution visual card export (save to gallery or share to apps)
 * - Custom SankeyCanvas with Cubic Bezier ribbons and jewel-tone nodes
 * - Clean, sleek small tagline
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyFlowScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoneyFlowViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Smooth horizontal swipe gesture state
    val dragOffsetX = remember { Animatable(0f) }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var showShareSheet by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 56.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ScreenBgTop, ScreenBgMid, ScreenBgBottom),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Circular Close Button (X)
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .background(ButtonTealBg, CircleShape)
                        .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Center Title & Month
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Money Flow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 17.sp,
                    )
                    Text(
                        text = state.monthTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTealMuted,
                        fontSize = 12.sp,
                    )
                }

                // Right Actions: Direct Save & Share Sheet
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Direct Save to Device
                    IconButton(
                        onClick = {
                            MoneyFlowShareHelper.saveFlowCardToDevice(context, state)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(ButtonTealBg, CircleShape)
                            .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Save to Device",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Share Menu Button
                    IconButton(
                        onClick = { showShareSheet = true },
                        modifier = Modifier
                            .size(44.dp)
                            .background(ButtonTealBg, CircleShape)
                            .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // 2. Main Chart Container Card with Horizontal Swipe to Change Month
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
                                // Swiped right -> go to previous month
                                viewModel.previousMonth()
                            } else if (accumulatedDrag < -swipeThresholdPx || velocity < -350f) {
                                // Swiped left -> go to next month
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
                    ),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, CardBorderColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                        .background(
                            Brush.verticalGradient(listOf(CardBgTop, CardBgBottom)),
                        )
                        .padding(top = 16.dp, bottom = 12.dp, start = 8.dp, end = 12.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Card Header: Live / Demo Segmented Switch & Currency / % Toggle Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Mode Segmented Switch: [ Live Data | Demo Flow ]
                            ModeSegmentedToggle(
                                isDemo = state.useSampleData,
                                onToggleLive = { if (state.useSampleData) viewModel.toggleSampleData() },
                                onToggleDemo = { if (!state.useSampleData) viewModel.toggleSampleData() },
                            )

                            // Currency Symbol vs % Toggle Pill
                            PillToggle(
                                currencySymbol = state.currencySymbol,
                                isPercentage = state.isPercentageMode,
                                onToggle = { viewModel.togglePercentageMode() },
                            )
                        }

                        // Chart Content or Clean Empty State
                        if (state.nodes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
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
                                            .background(Color(0x222DD4BF), CircleShape)
                                            .border(BorderStroke(1.dp, Color(0x332DD4BF)), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountTree,
                                            contentDescription = null,
                                            tint = Color(0xFF2DD4BF),
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Text(
                                        text = "No expenses logged in ${state.monthTitle}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Your Money Flow will automatically trace your income into category ribbons as you record transactions.",
                                        fontSize = 12.5.sp,
                                        color = TextTealMuted,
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
                            // Main Sankey Canvas
                            SankeyCanvas(
                                state = state,
                                onNodeSelected = { id -> viewModel.selectNode(id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(top = 8.dp),
                            )
                        }
                    }
                }
            }

            // 3. Sleek, Small Tagline (replacing old bulky definition)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Trace how money moves from income to expenses",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0),
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "← Swipe left or right to switch months →",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTealMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // 4. Share & Save Options Modal Bottom Sheet
        if (showShareSheet) {
            ModalBottomSheet(
                onDismissRequest = { showShareSheet = false },
                containerColor = Color(0xFF071B1D),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .background(Color(0x442DD4BF), CircleShape),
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
                    // Header
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Export Money Flow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = "${state.monthTitle} • High-resolution visual card",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTealMuted,
                            fontSize = 12.5.sp,
                        )
                    }

                    // Option 1: Save Image to Device
                    Surface(
                        onClick = {
                            showShareSheet = false
                            MoneyFlowShareHelper.saveFlowCardToDevice(context, state)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1A2DD4BF),
                        border = BorderStroke(1.dp, Color(0x332DD4BF)),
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
                                    .background(Color(0x222DD4BF), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Color(0xFF2DD4BF),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save image to device",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Saves high-res PNG to Pictures/Moneyish",
                                    color = TextTealMuted,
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
                        color = Color(0x14FFFFFF),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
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
                                    .background(Color(0x22FFFFFF), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Share to other apps",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "WhatsApp, Instagram, X, or file transfer",
                                    color = TextTealMuted,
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
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(Color(0x55051214))
            .border(BorderStroke(1.dp, Color(0x332DD4BF)), CircleShape)
            .clickable { onToggle() }
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Currency Symbol option
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (!isPercentage) Color(0x442DD4BF) else Color.Transparent)
                .padding(horizontal = 11.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = currencySymbol,
                color = if (!isPercentage) Color.White else TextTealMuted,
                fontWeight = if (!isPercentage) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
            )
        }

        // Percentage (%) option
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isPercentage) Color(0x442DD4BF) else Color.Transparent)
                .padding(horizontal = 11.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "%",
                color = if (isPercentage) Color.White else TextTealMuted,
                fontWeight = if (isPercentage) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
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
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(Color(0x55051214))
            .border(BorderStroke(1.dp, Color(0x332DD4BF)), CircleShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Live Data Option
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (!isDemo) Color(0x3334D399) else Color.Transparent)
                .clickable { onToggleLive() }
                .padding(horizontal = 9.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(if (!isDemo) Color(0xFF34D399) else Color(0x6634D399), CircleShape),
                )
                Text(
                    text = "Live",
                    color = if (!isDemo) Color(0xFF6EE7B7) else TextTealMuted,
                    fontWeight = if (!isDemo) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 11.5.sp,
                )
            }
        }

        // Demo Flow Option
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isDemo) Color(0x3338BDF8) else Color.Transparent)
                .clickable { onToggleDemo() }
                .padding(horizontal = 9.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Demo",
                    color = if (isDemo) Color(0xFF7DD3FC) else TextTealMuted,
                    fontWeight = if (isDemo) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 11.5.sp,
                )
            }
        }
    }
}

