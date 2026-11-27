package com.aditya.moneyish.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground

@Composable
fun HelpAboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    var expandedKey by remember { mutableStateOf<String?>(null) }

    fun toggle(key: String) {
        expandedKey = if (expandedKey == key) null else key
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "Help & about", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Section 1: User Guides (Expandable Accordion)
            Column {
                SettingSectionHeader("Start Here")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "Getting started",
                        subtitle = "Quick guide to effortless tracking",
                        icon = Icons.Rounded.TouchApp,
                        iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.22f),
                        iconTint = Color(0xFFC4B5FD),
                        expanded = expandedKey == "getting_started",
                        onToggle = { toggle("getting_started") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Tap the center '+' button on Home to reveal the quick keypad.",
                                "Enter the amount, pick or type a note, and select a category.",
                                "Flick DOWN on the card to log an Expense, or flick UP to log Income.",
                                "The drain gauge and safe-to-spend limit update instantly in real time.",
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Add an expense or income",
                        subtitle = "Flick gestures & fast capture",
                        icon = Icons.Rounded.CheckCircle,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.22f),
                        iconTint = Color(0xFF6EE7B7),
                        expanded = expandedKey == "adding",
                        onToggle = { toggle("adding") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Flick DOWN to log an Expense: amount is deducted from safe-to-spend.",
                                "Flick UP to log Income: amount contributes to opening balance & net worth.",
                                "Tap quick note chips (e.g. WiFi, Coffee, Grocery) for one-tap entry.",
                                "Long-press the '+' button on the nav dock to quickly pick from your 3 most recent entries.",
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Budget & safe-to-spend",
                        subtitle = "Paced daily spending allowance",
                        icon = Icons.Rounded.QuestionMark,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.22f),
                        iconTint = Color(0xFF67E8F9),
                        expanded = expandedKey == "budget_pace",
                        onToggle = { toggle("budget_pace") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Set your monthly budget under 'Your money' (e.g. ₹3,00,000).",
                                "Daily allowance = (Remaining + Today's Spend) ÷ Days Left.",
                                "Safe Today = max(0, Allowance − Spent Today).",
                                "Neutral glass with emerald accent indicates you are comfortably on pace.",
                                "If over today's allowance, it calmly shows ₹0 today and calculates a recovered rate for tomorrow.",
                            ),
                        )
                    }
                }
            }

            // Section 2: Backup & Privacy
            Column {
                SettingSectionHeader("Data Ownership")
                SettingSectionCard {
                    SettingExpandableRow(
                        title = "Export, import & backup",
                        subtitle = "Moving data safely between devices",
                        icon = Icons.Rounded.Lock,
                        iconBgColor = Color(0xFFF97316).copy(alpha = 0.22f),
                        iconTint = Color(0xFFFDBA74),
                        expanded = expandedKey == "backups",
                        onToggle = { toggle("backups") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Zero internet permission ensures your data never leaves your phone.",
                                "Export a standard encrypted JSON backup anytime from 'Privacy & your data'.",
                                "Restore on a new phone with zero account creation or cloud lock-in.",
                            ),
                        )
                    }
                }
            }

            // Section 3: About & License
            Column {
                SettingSectionHeader("About Moneyish")
                SettingSectionCard {
                    SettingRow(
                        title = "App version",
                        subtitle = "0.1.0 (build 1) • Pure offline release",
                        icon = Icons.Rounded.Info,
                        iconBgColor = Color(0xFF6366F1).copy(alpha = 0.22f),
                        iconTint = Color(0xFFA5B4FC),
                        showChevron = false,
                        onClick = null,
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "License",
                        subtitle = "GNU General Public License v3.0",
                        icon = Icons.Rounded.Gavel,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.22f),
                        iconTint = Color(0xFF6EE7B7),
                        expanded = expandedKey == "license",
                        onToggle = { toggle("license") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Moneyish is Free and Open Source Software licensed under GPL-3.0.",
                                "You are free to inspect, audit, modify, and redistribute the code.",
                                "No closed-source tracking, no hidden monetization, no ads.",
                            ),
                        )
                    }
                    SettingDivider(startIndent = 66.dp)

                    SettingExpandableRow(
                        title = "Privacy policy",
                        subtitle = "100% offline — zero tracking, zero telemetry",
                        icon = Icons.Rounded.Lock,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.22f),
                        iconTint = Color(0xFF67E8F9),
                        expanded = expandedKey == "privacy",
                        onToggle = { toggle("privacy") },
                    ) {
                        HelpContentCard(
                            points = listOf(
                                "Moneyish never collects, stores, or transmits personal or financial data.",
                                "Zero INTERNET permission is declared in AndroidManifest.",
                                "All transactions and budgets remain encrypted with SQLCipher exclusively on your device.",
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(115.dp))
        }
    }
}

@Composable
private fun HelpContentCard(
    points: List<String>,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceHigh.copy(alpha = 0.5f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            points.forEach { point ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.accent,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
