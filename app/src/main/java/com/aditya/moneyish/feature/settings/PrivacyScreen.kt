package com.aditya.moneyish.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import java.time.Instant
import java.time.ZoneId

@Composable
fun PrivacyScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val earliestDateStr = remember(state.earliestTransactionTimestamp) {
        state.earliestTransactionTimestamp?.let {
            val dt = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            val m = dt.month.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }
            "$m ${dt.year}"
        } ?: "Nov 2026"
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
            .background(colors.background),
    ) {
        SettingTopBar(title = "Privacy & your data", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Privacy highlights card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "100% OFFLINE & ENCRYPTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.income,
                    )
                    Text(
                        text = "Your money is your business",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Moneyish does not request internet permission and cannot send data anywhere. Everything stays on this phone inside a SQLCipher encrypted database protected by Android Keystore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.totalTransactions} entries recorded since $earliestDateStr",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary,
                    )
                }
            }

            // Backup & Data Actions Card
            SettingSectionCard {
                SettingRow(
                    title = "Export backup",
                    subtitle = "Save a JSON backup to your files",
                    icon = Icons.Rounded.Upload,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    onClick = {
                        val filename = "moneyish_backup_${System.currentTimeMillis()}.json"
                        exportLauncher.launch(filename)
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Import backup",
                    subtitle = "Restore entries from a JSON backup file",
                    icon = Icons.Rounded.Download,
                    iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.2f),
                    iconTint = Color(0xFF67E8F9),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                )
                SettingDivider()
                SettingRow(
                    title = "Delete all data",
                    subtitle = "Erase all transactions and start fresh",
                    icon = Icons.Rounded.DeleteForever,
                    iconBgColor = colors.spend.copy(alpha = 0.2f),
                    iconTint = colors.spend,
                    isDestructive = true,
                    onClick = { showDeleteConfirmDialog = true },
                )
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete all data?", color = colors.spend) },
            text = {
                Text(
                    "This will permanently delete all your transactions, custom categories, and budgets. This action cannot be undone.",
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.wipeAllData {
                            Toast.makeText(context, "All data erased", Toast.LENGTH_SHORT).show()
                            showDeleteConfirmDialog = false
                        }
                    },
                ) { Text("Delete everything", color = colors.spend) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.surface,
        )
    }
}

