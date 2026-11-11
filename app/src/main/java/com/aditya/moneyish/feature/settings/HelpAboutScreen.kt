package com.aditya.moneyish.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme

@Composable
fun HelpAboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors

    var activeDialogTitle by remember { mutableStateOf<String?>(null) }
    var activeDialogContent by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        SettingTopBar(title = "Help & about", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "START HERE",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 8.dp),
            )

            SettingSectionCard {
                SettingRow(
                    title = "Getting started",
                    subtitle = "Quick guide to tracking with Moneyish",
                    onClick = {
                        activeDialogTitle = "Getting Started"
                        activeDialogContent =
                            "Moneyish is designed to be lowkey and effortless. Tap the center button on Home to open the keypad. Enter the amount, pick or type a message, choose a category, and flick the card up or down to save instantly!"
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Add an expense or income",
                    subtitle = "Flick up to save income, flick down to save expense",
                    onClick = {
                        activeDialogTitle = "Adding Transactions"
                        activeDialogContent =
                            "• Flick DOWN on the card: Saves as Expense.\n• Flick UP on the card: Saves as Income.\n• Tap quick message chips like Wifi, Coffee, or create your own custom note.\n• Pick any category with customized colors and icons."
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Budget & pace",
                    subtitle = "Track monthly budget and daily pace allowance",
                    onClick = {
                        activeDialogTitle = "Budget & Pace"
                        activeDialogContent =
                            "Set your monthly target under 'Your money'. The Home gauge ring animates to show exactly how much you have left to spend or your daily paced spending limit."
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Export, import & backup",
                    subtitle = "Moving your data safely between devices",
                    onClick = {
                        activeDialogTitle = "Backups"
                        activeDialogContent =
                            "Because Moneyish has zero internet permission, your backups belong to you. Go to 'Privacy & your data' to export a standard JSON backup file or restore one anytime."
                    },
                )
            }

            Text(
                text = "ABOUT",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 8.dp),
            )

            SettingSectionCard {
                SettingRow(
                    title = "App version",
                    subtitle = "0.1.0 (build 1)",
                    icon = Icons.Rounded.Info,
                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.2f),
                    iconTint = Color(0xFFA5B4FC),
                    showChevron = false,
                    onClick = null,
                )
                SettingDivider()
                SettingRow(
                    title = "License",
                    subtitle = "GNU General Public License v3.0 (GPL-3.0)",
                    icon = Icons.Rounded.Gavel,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    onClick = {
                        activeDialogTitle = "GNU General Public License v3.0"
                        activeDialogContent =
                            "Moneyish is Free and Open Source Software licensed under GPL-3.0. You are free to inspect, modify, and redistribute the code under the terms of the GNU GPL v3.0."
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Privacy policy",
                    subtitle = "100% offline — zero tracking, zero telemetry",
                    icon = Icons.Rounded.Lock,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.2f),
                    iconTint = Color(0xFF67E8F9),
                    onClick = {
                        activeDialogTitle = "Privacy Policy"
                        activeDialogContent =
                            "Moneyish will never collect, track, or transmit your financial information. No internet permission is requested in AndroidManifest. All data is kept securely on your device."
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Free & Open Source",
                    subtitle = "Built with Jetpack Compose & Kotlin",
                    icon = Icons.Rounded.Code,
                    iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFCD34D),
                    showChevron = false,
                    onClick = null,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (activeDialogTitle != null && activeDialogContent != null) {
        AlertDialog(
            onDismissRequest = {
                activeDialogTitle = null
                activeDialogContent = null
            },
            title = { Text(activeDialogTitle ?: "", color = colors.textPrimary) },
            text = { Text(activeDialogContent ?: "", color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeDialogTitle = null
                        activeDialogContent = null
                    },
                ) { Text("OK", color = colors.accent) }
            },
            containerColor = colors.surface,
        )
    }
}

