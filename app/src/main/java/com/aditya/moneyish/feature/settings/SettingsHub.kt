package com.aditya.moneyish.feature.settings

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.navigation.Routes

@Composable
fun SettingsHubScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Apple-style Privacy & Security Status Banner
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
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.income.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% Local & Private",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "SQLCipher encrypted • Zero network permission",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.income.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = "OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.income,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Group 1: Financial Profile
            Column {
                SettingSectionHeader("Financial Targets")
                SettingSectionCard {
                    val budgetSubtitle = if (state.budgetMinor != null) {
                        "Target: ${Money.formatMinorCompact(state.budgetMinor!!, state.homeCurrency)} / month"
                    } else {
                        "Set monthly spending target"
                    }
                    val trailingMoney = if (state.budgetMinor != null) {
                        Money.formatMinorCompact(state.budgetMinor!!, state.homeCurrency)
                    } else {
                        state.homeCurrency
                    }

                    SettingRow(
                        title = "Your money",
                        subtitle = budgetSubtitle,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.22f),
                        iconTint = Color(0xFFC4B5FD),
                        trailingText = trailingMoney,
                        onClick = { onNavigate(Routes.SETTINGS_YOUR_MONEY) },
                    )
                }
            }

            // Group 2: Preferences & Automation (max 3 items)
            Column {
                SettingSectionHeader("Preferences & Automation")
                SettingSectionCard {
                    SettingRow(
                        title = "How it looks",
                        subtitle = "Theme & Home ring display",
                        icon = Icons.Rounded.AutoAwesome,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.22f),
                        iconTint = Color(0xFF67E8F9),
                        trailingText = "Pure Dark",
                        onClick = { onNavigate(Routes.SETTINGS_APPEARANCE) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    val activeApps = state.capturedPackages.size
                    val loggingSubtitle = if (state.autoCaptureEnabled) {
                        when (activeApps) {
                            0 -> "Auto-capture active"
                            1 -> "1 app active"
                            else -> "$activeApps apps active"
                        }
                    } else {
                        "Auto-capture off"
                    }
                    SettingRow(
                        title = "Logging faster",
                        subtitle = loggingSubtitle,
                        icon = Icons.Rounded.Contactless,
                        iconBgColor = Color(0xFFF97316).copy(alpha = 0.22f),
                        iconTint = Color(0xFFFDBA74),
                        trailingText = if (state.autoCaptureEnabled) "On" else "Off",
                        onClick = { onNavigate(Routes.SETTINGS_LOGGING) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    val remindersSubtitle = if (state.recurringBills.isNotEmpty()) {
                        "${state.recurringBills.size} recurring dues"
                    } else {
                        "No recurring dues"
                    }
                    SettingRow(
                        title = "Reminders & widgets",
                        subtitle = remindersSubtitle,
                        icon = Icons.Rounded.NotificationsNone,
                        iconBgColor = Color(0xFFF43F5E).copy(alpha = 0.22f),
                        iconTint = Color(0xFFFDA4AF),
                        trailingText = if (state.remindersEnabled) "Active" else "Off",
                        onClick = { onNavigate(Routes.SETTINGS_REMINDERS) },
                    )
                }
            }

            // Group 3: Data & Support (max 3 items)
            Column {
                SettingSectionHeader("Data & Support")
                SettingSectionCard {
                    val privacySubtitle = if (state.totalTransactions > 0) {
                        "${state.totalTransactions} transactions recorded locally"
                    } else {
                        "No entries recorded yet"
                    }

                    SettingRow(
                        title = "Privacy & your data",
                        subtitle = privacySubtitle,
                        icon = Icons.Rounded.Lock,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.22f),
                        iconTint = Color(0xFF6EE7B7),
                        trailingText = "Offline",
                        onClick = { onNavigate(Routes.SETTINGS_PRIVACY) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Help & about",
                        subtitle = "Guides, FAQs & open-source license",
                        icon = Icons.Rounded.HelpOutline,
                        iconBgColor = Color(0xFF6366F1).copy(alpha = 0.22f),
                        iconTint = Color(0xFFA5B4FC),
                        trailingText = "v0.1.0",
                        onClick = { onNavigate(Routes.SETTINGS_HELP) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Moneyish v0.1.0 (build 1) • Free & Open Source",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // Safe bottom margin for floating nav dock
            Spacer(Modifier.height(115.dp))
        }
    }
}
