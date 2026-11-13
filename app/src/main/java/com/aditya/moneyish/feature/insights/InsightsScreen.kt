package com.aditya.moneyish.feature.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.StatCard
import com.aditya.moneyish.core.money.Money
import org.koin.androidx.compose.koinViewModel

/**
 * Insights page (pager page 2): W/M/Y period toggle, spent headline,
 * income/balance cards, Money Flow hero card, and WHERE IT WENT animated category bars.
 */
@Composable
fun InsightsScreen(
    modifier: Modifier = Modifier,
    onOpenMoneyFlow: () -> Unit = {},
    viewModel: InsightsViewModel = koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Insights", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            // W / M / Y toggle
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InsightsPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = state.period == p,
                        onClick = { viewModel.selectPeriod(p) },
                        label = { Text(p.label) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surface,
                            selectedContainerColor = colors.ctaCream,
                            selectedLabelColor = colors.onCtaCream,
                            labelColor = colors.textSecondary,
                        ),
                    )
                }
            }
        }

        // Spent headline
        Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SPENT", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text(
                    text = Money.formatMinorCompact(state.spentMinor, state.currency),
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.spend,
                )
                Text(
                    text = periodCaption(state.period),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "INCOME",
                value = Money.formatMinorCompact(state.incomeMinor, state.currency),
                valueColor = colors.income,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "BALANCE",
                value = Money.formatMinorCompact(state.balanceMinor, state.currency),
                valueColor = if (state.balanceMinor < 0) colors.spend else colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }

        // Money Flow Featured Hero Card (Option A)
        MoneyFlowHeroCard(onClick = onOpenMoneyFlow)

        // Where it went
        Text("WHERE IT WENT", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Surface(shape = MaterialTheme.shapes.medium, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
            if (state.categoryTotals.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No spending in this period yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            } else {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    state.categoryTotals.take(6).forEach { category ->
                        CategoryBar(
                            name = category.categoryName,
                            amountText = Money.formatMinorCompact(category.totalMinor, state.currency),
                            fraction = if (state.maxCategoryMinor > 0) {
                                category.totalMinor.toFloat() / state.maxCategoryMinor
                            } else {
                                0f
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(84.dp))
    }
}

@Composable
private fun CategoryBar(name: String, amountText: String, fraction: Float) {
    val colors = MoneyishTheme.colors
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = MotionTokens.springStandard(),
        label = "categoryBar",
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(amountText, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(colors.surfaceHigh, CircleShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(8.dp)
                    .background(colors.accent, CircleShape),
            )
        }
    }
}

private fun periodCaption(period: InsightsPeriod): String = when (period) {
    InsightsPeriod.WEEK -> "last 7 days"
    InsightsPeriod.MONTH -> "this calendar month"
    InsightsPeriod.YEAR -> "this calendar year"
}

@Composable
fun MoneyFlowHeroCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0x332DD4BF)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0F2B2E), Color(0xFF07191B)),
                    ),
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Petroleum icon badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0x221FA898), CircleShape)
                        .border(BorderStroke(1.dp, Color(0x2B2DD4BF)), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = "Money Flow",
                        tint = Color(0xFF2DD4BF),
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Money Flow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x332DD4BF))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Sankey",
                                color = Color(0xFF2DD4BF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = "See how your money moves ›",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8FA9A5),
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF2DD4BF),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
