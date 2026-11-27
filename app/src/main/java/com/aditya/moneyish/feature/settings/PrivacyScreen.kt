package com.aditya.moneyish.feature.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularConnectedNoInternet0Bar
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showDeleteActionSheet by remember { mutableStateOf(false) }
    var showCsvUpcomingDialog by remember { mutableStateOf(false) }

    val earliestDateStr = remember(state.earliestTransactionTimestamp) {
        state.earliestTransactionTimestamp?.let {
            val dt = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            val m = dt.month.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }
            "$m ${dt.year}"
        } ?: "No transactions yet"
    }

    // Export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(
                context = context,
                uri = uri,
                onSuccess = { Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show() },
                onError = { err -> Toast.makeText(context, "Export failed: $err", Toast.LENGTH_LONG).show() },
            )
        }
    }

    // Import launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(
                context = context,
                uri = uri,
                onSuccess = { Toast.makeText(context, "Backup restored successfully", Toast.LENGTH_SHORT).show() },
                onError = { err -> Toast.makeText(context, "Import failed: $err", Toast.LENGTH_LONG).show() },
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "Privacy & your data", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ON THIS PHONE Hero Card (Matches Image 4)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = glassSurfaceColor(colors.surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.income.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = "ON THIS PHONE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.income,
                        )
                    }

                    Text(
                        text = if (state.totalTransactions > 0) {
                            "${state.totalTransactions} entries since $earliestDateStr"
                        } else {
                            "No transactions recorded yet • Ready to start"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )

                    // 4 Stat Pill Badges Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatPill(text = "1 account", modifier = Modifier.weight(1f))
                        StatPill(text = "${state.recurringBills.size} recurring", modifier = Modifier.weight(1f))
                        StatPill(text = "${state.goalsCount} goals", modifier = Modifier.weight(1f))
                        StatPill(text = "${state.capsCount} caps", modifier = Modifier.weight(1f))
                    }

                    Text(
                        text = "Moneyish does not request internet permission and cannot send data anywhere. Everything stays on this phone inside a SQLCipher encrypted database protected by Android Keystore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp,
                    )
                }
            }

            // 1. Security Architecture Card
            SettingSectionHeader("Security & Encryption Architecture")
            SettingSectionCard {
                SettingRow(
                    title = "Database encryption",
                    subtitle = "SQLCipher 256-bit AES encrypted storage",
                    icon = Icons.Rounded.Shield,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = "Active",
                )
                SettingDivider(startIndent = 66.dp)

                SettingRow(
                    title = "Hardware key storage",
                    subtitle = "Android Keystore hardware-backed master key",
                    icon = Icons.Rounded.Key,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    iconTint = Color(0xFFC4B5FD),
                    trailingText = "Enforced",
                )
                SettingDivider(startIndent = 66.dp)

                SettingRow(
                    title = "Network access",
                    subtitle = "Zero INTERNET permission · Zero telemetry",
                    icon = Icons.Rounded.SignalCellularConnectedNoInternet0Bar,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.2f),
                    iconTint = Color(0xFF67E8F9),
                    trailingText = "Offline",
                )
                SettingDivider(startIndent = 66.dp)

                SettingRow(
                    title = "On-device intelligence",
                    subtitle = "Google ML Kit runs entirely on this phone",
                    icon = Icons.Rounded.Psychology,
                    iconBgColor = Color(0xFFF97316).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFDBA74),
                    trailingText = "Private",
                )
            }

            // 2. Data Portability & Safety Card
            SettingSectionHeader("Data Portability & Safety")
            SettingSectionCard {
                // Export a copy
                SettingRow(
                    title = "Export a copy",
                    subtitle = "All ${state.totalTransactions} entries in one JSON file",
                    icon = Icons.Rounded.Upload,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    onClick = {
                        val filename = "moneyish_backup_${System.currentTimeMillis()}.json"
                        exportLauncher.launch(filename)
                    },
                )
                SettingDivider(startIndent = 66.dp)

                // Import a copy
                SettingRow(
                    title = "Import a copy",
                    subtitle = "Replaces everything here with a JSON file",
                    icon = Icons.Rounded.Download,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.2f),
                    iconTint = Color(0xFF67E8F9),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                )
                SettingDivider(startIndent = 66.dp)

                // Import from your bank (Upcoming feature)
                SettingRow(
                    title = "Import from your bank",
                    subtitle = "Adds payments from a CSV export",
                    icon = Icons.Rounded.AccountBalance,
                    iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFCD34D),
                    trailingText = "Upcoming",
                    onClick = { showCsvUpcomingDialog = true },
                )
                SettingDivider(startIndent = 66.dp)

                // Delete all data
                SettingRow(
                    title = "Delete all data",
                    subtitle = "Erase all transactions, budgets and start fresh",
                    icon = Icons.Rounded.DeleteForever,
                    iconBgColor = colors.spend.copy(alpha = 0.2f),
                    iconTint = colors.spend,
                    isDestructive = true,
                    onClick = { showDeleteActionSheet = true },
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Bank Statement CSV Upcoming Dialog
    if (showCsvUpcomingDialog) {
        AlertDialog(
            onDismissRequest = { showCsvUpcomingDialog = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
            title = {
                Text(
                    text = "Bank CSV Import",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(
                    text = "Direct bank statement import (HDFC, SBI, ICICI, Axis, Kotak, etc.) is planned for the upcoming release.\n\nIn the meantime, you can use JSON Backup Export/Import to safeguard your records or transfer them between phones.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showCsvUpcomingDialog = false }) {
                    Text("Got it", color = colors.income, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    // Apple-style Action Sheet for Erase All Data
    if (showDeleteActionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDeleteActionSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.spend.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = colors.spend,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Erase All Data?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "This will permanently delete all your transactions, custom categories, and budgets from this phone. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = {
                        viewModel.wipeAllData {
                            Toast.makeText(context, "All data erased", Toast.LENGTH_SHORT).show()
                            showDeleteActionSheet = false
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.spend,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Delete Everything",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDeleteActionSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary,
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun StatPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceHigh,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            maxLines = 1,
        )
    }
}
