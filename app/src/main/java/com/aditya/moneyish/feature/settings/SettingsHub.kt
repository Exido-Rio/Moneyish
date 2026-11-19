package com.aditya.moneyish.feature.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.navigation.Routes
import java.time.Instant
import java.time.ZoneId

@Composable
fun SettingsHubScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val earliestDateStr = remember(state.earliestTransactionTimestamp) {
        state.earliestTransactionTimestamp?.let {
            val dt = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            val m = dt.month.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }
            "$m ${dt.year}"
        } ?: "Nov 2026"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        SettingTopBar(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Row 1: Your money & How it looks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val moneySubtitle = if (state.budgetMinor != null) {
                    "Budget: " + Money.formatMinorCompact(state.budgetMinor!!, state.homeCurrency)
                } else {
                    "${state.homeCurrency} • Target unbudgeted"
                }

                SettingsHubCard(
                    title = "Your money",
                    subtitle = moneySubtitle,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.25f),
                    iconTint = Color(0xFFC4B5FD),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_YOUR_MONEY) },
                )
                SettingsHubCard(
                    title = "How it looks",
                    subtitle = "${state.homeCurrency} • AMOLED Dark",
                    icon = Icons.Rounded.AutoAwesome,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.25f),
                    iconTint = Color(0xFF67E8F9),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_APPEARANCE) },
                )
            }

            // Row 2: Logging faster & Reminders & widgets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val activeApps = state.capturedPackages.size
                val loggingSubtitle = if (state.autoCaptureEnabled) {
                    if (activeApps > 0) "$activeApps apps active • On" else "Auto-capture active • On"
                } else {
                    "Auto-capture • Off"
                }

                SettingsHubCard(
                    title = "Logging faster",
                    subtitle = loggingSubtitle,
                    icon = Icons.Rounded.Contactless,
                    iconBgColor = Color(0xFFF97316).copy(alpha = 0.25f),
                    iconTint = Color(0xFFFDBA74),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_LOGGING) },
                )

                val remindersSubtitle = if (state.remindersEnabled) {
                    "${state.recurringBills.size} bills • Alerts On"
                } else {
                    "Alerts & widgets • Off"
                }

                SettingsHubCard(
                    title = "Reminders & widgets",
                    subtitle = remindersSubtitle,
                    icon = Icons.Rounded.NotificationsNone,
                    iconBgColor = Color(0xFFF43F5E).copy(alpha = 0.25f),
                    iconTint = Color(0xFFFDA4AF),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_REMINDERS) },
                )
            }

            // Row 3: Privacy & your data & Help & about
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val privacySubtitle = if (state.totalTransactions > 0) {
                    "${state.totalTransactions} entries · 100% offline"
                } else {
                    "Encrypted SQLCipher · Offline"
                }

                SettingsHubCard(
                    title = "Privacy & your data",
                    subtitle = privacySubtitle,
                    icon = Icons.Rounded.Lock,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.25f),
                    iconTint = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_PRIVACY) },
                )
                SettingsHubCard(
                    title = "Help & about",
                    subtitle = "Moneyish v0.1.0",
                    icon = Icons.Rounded.HelpOutline,
                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.25f),
                    iconTint = Color(0xFFA5B4FC),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SETTINGS_HELP) },
                )
            }

            Spacer(Modifier.height(32.dp))

            Text(
                text = "Version 0.1.0 (1)",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(Modifier.height(115.dp))
        }
    }
}

@Composable
private fun SettingsHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        modifier = modifier
            .height(144.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    maxLines = 2,
                )
            }
        }
    }
}

