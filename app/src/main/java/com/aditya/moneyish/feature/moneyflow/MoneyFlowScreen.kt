package com.aditya.moneyish.feature.moneyflow

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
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
 * Dedicated "Money Flow" Sankey Diagram screen matching reference specification:
 * - Top app bar with circular Close (X) button, title + month, and circular Share button
 * - Petroleum gradient container card (440dp) with currency / % pill toggle
 * - Custom SankeyCanvas with Cubic Bezier ribbons and jewel-tone nodes
 * - "What is Money Flow?" educational explanation card
 * - Bottom carousel navigation (< • • • >)
 */
@Composable
fun MoneyFlowScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoneyFlowViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val onShare = {
        val shareText = buildString {
            append("Money Flow — ${state.monthTitle}\n")
            append("Total Tracked: ${state.currencySymbol}${String.format(Locale.US, "%.0f", state.totalExpense)}\n\n")
            val catNodes = state.nodes.filter { it.column == 1 }
            catNodes.forEach { cat ->
                append("• ${cat.label}: ${state.currencySymbol}${String.format(Locale.US, "%.0f", cat.amount)}\n")
            }
            append("\nVisualized offline with Moneyish.")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Money Flow - ${state.monthTitle}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Money Flow"))
    }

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

                // Circular Share Button
                IconButton(
                    onClick = onShare,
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

            // 2. Main Chart Container Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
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
                        // Card Header: Sample/Live indicator & Currency / % Toggle Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Demo / Live data badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (state.useSampleData) Color(0x3338BDF8) else Color(0x2234D399),
                                    )
                                    .clickable { viewModel.toggleSampleData() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (state.useSampleData) "Demo Flow ⚡" else "Live Data 🟢",
                                    color = if (state.useSampleData) Color(0xFF7DD3FC) else Color(0xFF6EE7B7),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            // Currency Symbol vs % Toggle Pill
                            PillToggle(
                                currencySymbol = state.currencySymbol,
                                isPercentage = state.isPercentageMode,
                                onToggle = { viewModel.togglePercentageMode() },
                            )
                        }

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

            // 3. Educational Explanation Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "What is Money Flow?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    fontSize = 17.sp,
                )
                Text(
                    text = "This chart traces how your money moves from income sources through category groups to the individual places you spend it. The thicker a band, the more money flowed along that path.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextBodyMuted,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                )
            }

            Spacer(Modifier.height(8.dp))

            // 4. Bottom Carousel Navigation Controls (< • • • >)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Arrow Button (<)
                IconButton(
                    onClick = { viewModel.previousMonth() },
                    modifier = Modifier
                        .size(46.dp)
                        .background(ButtonTealBg, CircleShape)
                        .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous Month",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                // Frosted Pill Carousel Indicator (• • •)
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .background(ButtonTealBg, CircleShape)
                        .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0x55FFFFFF), CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color.White, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0x55FFFFFF), CircleShape),
                        )
                    }
                }

                // Right Arrow Button (>)
                IconButton(
                    onClick = { viewModel.nextMonth() },
                    modifier = Modifier
                        .size(46.dp)
                        .background(ButtonTealBg, CircleShape)
                        .border(BorderStroke(1.dp, ButtonTealBorder), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next Month",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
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

