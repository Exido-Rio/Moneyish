package com.aditya.moneyish.feature.settings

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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
            .background(colors.background),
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
            // Privacy highlights card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            text = "100% OFFLINE & ENCRYPTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.income,
                        )
                    }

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
                        text = if (state.totalTransactions > 0) {
                            "${state.totalTransactions} entries recorded since $earliestDateStr"
                        } else {
                            "No transactions recorded yet • 100% offline"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                        ),
                        color = colors.textTertiary,
                    )
                }
            }

            // Backup & Data Actions Card (max 3 elements)
            Column {
                SettingSectionHeader("Backup & Restore")
                SettingSectionCard {
                    SettingRow(
                        title = "Export backup",
                        subtitle = "Save a JSON backup to your files",
                        icon = Icons.Rounded.Upload,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.22f),
                        iconTint = Color(0xFF6EE7B7),
                        onClick = {
                            val filename = "moneyish_backup_${System.currentTimeMillis()}.json"
                            exportLauncher.launch(filename)
                        },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Import backup",
                        subtitle = "Restore entries from a JSON backup file",
                        icon = Icons.Rounded.Download,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.22f),
                        iconTint = Color(0xFF67E8F9),
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                    )
                }
            }

            // Danger Zone Card (1 item)
            Column {
                SettingSectionHeader("Reset")
                SettingSectionCard {
                    SettingRow(
                        title = "Delete all data",
                        subtitle = "Erase all transactions, budgets and start fresh",
                        icon = Icons.Rounded.DeleteForever,
                        iconBgColor = colors.spend.copy(alpha = 0.22f),
                        iconTint = colors.spend,
                        isDestructive = true,
                        onClick = { showDeleteActionSheet = true },
                    )
                }
            }

            Spacer(Modifier.height(115.dp))
        }
    }

    // Apple-style Action Sheet for Erase All Data (No popup dialog)
    if (showDeleteActionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDeleteActionSheet = false },
            containerColor = colors.surface,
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

                // Destructive Button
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

                // Cancel Button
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
