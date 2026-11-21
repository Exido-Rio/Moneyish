package com.aditya.moneyish.feature.settings

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.navigation.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Shared pluralization helper for grammatically accurate labels */
private fun pluralize(count: Int, singular: String, plural: String): String =
    "$count ${if (count == 1) singular else plural}"

private data class AutoLockOption(
    val seconds: Int,
    val title: String,
    val subtitle: String,
)

private val AUTO_LOCK_OPTIONS = listOf(
    AutoLockOption(0, "Immediately", "Locks as soon as you exit the app or screen turns off"),
    AutoLockOption(60, "After 1 minute", "Grace period for quick switching between apps"),
    AutoLockOption(120, "After 2 minutes", "Locks if inactive or backgrounded for 2 minutes"),
    AutoLockOption(300, "After 5 minutes", "Locks if inactive or backgrounded for 5 minutes"),
)

/**
 * Visual & UX Refined Settings Screen:
 * - Dynamic "Vault status" hero card with granular check rows
 * - Strictly consistent check colors: Green for secure, Amber for needs-attention (no blue checks)
 * - App lock row in the card jumps smoothly to the toggle below on the same screen (no duplicate menus)
 * - Data backup row shows "Never backed up" or the actual formatted last backup date
 * - Subtitle: "Encrypted on this phone · No trackers · No internet"
 * - Inset grouped "Preferences" (Your money, Auto-capture, Reminders, How it looks)
 * - Inset grouped "System & data safety" (App lock, Data backup, Privacy & storage, Delete all data)
 * - Safe bottom padding preventing any row from sitting behind the navigation dock
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsHubScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val appLockRequester = remember { BringIntoViewRequester() }

    val keyguardManager = remember {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }

    var showBackupSheet by remember { mutableStateOf(false) }
    var showCsvUpcomingDialog by remember { mutableStateOf(false) }
    var showDeleteActionSheet by remember { mutableStateOf(false) }
    var showTimeoutSheet by remember { mutableStateOf(false) }
    var highlightAppLock by remember { mutableStateOf(false) }

    val timeoutLabel = remember(state.appLockTimeoutSeconds) {
        when (state.appLockTimeoutSeconds) {
            0 -> "Immediately"
            60 -> "After 1 minute"
            120 -> "After 2 minutes"
            300 -> "After 5 minutes"
            else -> "Immediately"
        }
    }

    val timeoutShortLabel = remember(state.appLockTimeoutSeconds) {
        when (state.appLockTimeoutSeconds) {
            0 -> "Immediately"
            60 -> "1 min"
            120 -> "2 min"
            300 -> "5 min"
            else -> "Immediately"
        }
    }

    // Export launcher for 1-tap backup export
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

    // Import launcher for JSON backup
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

    // Format last backup date
    val backupDateStr = remember(state.lastBackupTimestamp) {
        state.lastBackupTimestamp?.let { millis ->
            val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
            val today = LocalDate.now()
            when {
                dt == today -> "Today"
                dt == today.minusDays(1) -> "Yesterday"
                dt.year == today.year -> {
                    val m = dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                    "${dt.dayOfMonth} $m"
                }
                else -> {
                    val m = dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                    "${dt.dayOfMonth} $m ${dt.year}"
                }
            }
        }
    }

    // Calculate items needing attention (App lock disabled = 1; Never backed up = 1)
    val needsAttentionCount = (if (!state.appLockEnabled) 1 else 0) + (if (state.lastBackupTimestamp == null) 1 else 0)
    val vaultStatusTitle = when (needsAttentionCount) {
        0 -> "Vault secure"
        1 -> "1 thing needs attention"
        else -> "$needsAttentionCount things need attention"
    }
    val vaultStatusColor = if (needsAttentionCount == 0) colors.income else Color(0xFFF59E0B)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        SettingTopBar(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. "Vault status" Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Vault status: $vaultStatusTitle. Encrypted on this phone, no trackers, no internet."
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header Row: Shield + Title + Subtitle (no separate OFFLINE pill)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(vaultStatusColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = vaultStatusColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vaultStatusTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Encrypted on this phone · No trackers · No internet",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                    }

                    SettingDivider()

                    // Check Rows inside the status card (Strictly Green for Good, Amber for Needs Attention)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // a) Encryption: always active & secure (Green check)
                        VaultCheckRow(
                            title = "Database encryption",
                            statusText = "Active",
                            isWarning = false,
                            icon = Icons.Rounded.CheckCircle,
                            iconTint = colors.income,
                            onClick = null,
                            accessibilityLabel = "Database encryption active. Encrypted with SQLCipher.",
                        )

                        // b) App lock: done if enabled (Green check), otherwise warning (Amber) that jumps directly to toggle below
                        val appLockStatus = if (state.appLockEnabled) "Protected · $timeoutShortLabel" else "Needs setup"
                        VaultCheckRow(
                            title = "App lock",
                            statusText = appLockStatus,
                            isWarning = !state.appLockEnabled,
                            icon = if (state.appLockEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            iconTint = if (state.appLockEnabled) colors.income else Color(0xFFF59E0B),
                            onClick = {
                                coroutineScope.launch {
                                    highlightAppLock = true
                                    appLockRequester.bringIntoView()
                                    delay(2000)
                                    highlightAppLock = false
                                }
                            },
                            accessibilityLabel = if (state.appLockEnabled) {
                                "App lock protected, auto-lock timeout $timeoutLabel. Tap to view toggle below."
                            } else {
                                "App lock needs setup. Tap to jump to App lock toggle below."
                            },
                        )

                        // c) Backup: done if backed up (Green check), otherwise warning (Amber) showing "Never backed up"
                        val hasBackup = state.lastBackupTimestamp != null
                        VaultCheckRow(
                            title = "Data backup",
                            statusText = if (hasBackup) "Last backup: $backupDateStr" else "Never backed up",
                            isWarning = !hasBackup,
                            icon = if (hasBackup) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            iconTint = if (hasBackup) colors.income else Color(0xFFF59E0B),
                            onClick = { showBackupSheet = true },
                            accessibilityLabel = if (hasBackup) {
                                "Data backup: Last backup $backupDateStr. Tap to export or restore backup."
                            } else {
                                "Data backup: Never backed up. Tap to export backup."
                            },
                        )
                    }
                }
            }

            // 2. Group: PREFERENCES (Top group, includes "How it looks")
            Column {
                SettingSectionHeader("Preferences")
                SettingSectionCard {
                    // Item 1: Your money
                    val budgetText = state.budgetMinor?.let {
                        Money.formatMinorCompact(it, state.homeCurrency) + " / mo"
                    } ?: state.homeCurrency
                    SettingRow(
                        title = "Your money",
                        subtitle = "Budget, accounts, categories & net worth",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.20f),
                        iconTint = Color(0xFF6EE7B7),
                        trailingText = budgetText,
                        onClick = { onNavigate(Routes.SETTINGS_YOUR_MONEY) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    // Item 2: Auto-capture payments
                    val autoCaptureCount = state.capturedPackages.size
                    val autoCaptureSubtitle = if (state.autoCaptureEnabled) {
                        if (autoCaptureCount > 0) {
                            "Listening to ${pluralize(autoCaptureCount, "bank app", "bank apps")}"
                        } else {
                            "Listening to payment notifications"
                        }
                    } else {
                        "Auto-detect payment notifications"
                    }
                    SettingRow(
                        title = "Auto-capture payments",
                        subtitle = autoCaptureSubtitle,
                        icon = Icons.Rounded.Contactless,
                        iconBgColor = Color(0xFFF97316).copy(alpha = 0.20f),
                        iconTint = Color(0xFFFDBA74),
                        trailingText = if (state.autoCaptureEnabled) "Active" else "Off",
                        onClick = { onNavigate(Routes.SETTINGS_LOGGING) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    // Item 3: Reminders & widgets (Plural helper applied)
                    val billCount = state.recurringBills.size
                    val remindersSubtitle = "${pluralize(state.billReminderDaysAhead, "day", "days")} ahead • ${pluralize(billCount, "bill", "bills")} tracked"
                    SettingRow(
                        title = "Reminders & widgets",
                        subtitle = remindersSubtitle,
                        icon = Icons.Rounded.Notifications,
                        iconBgColor = Color(0xFFF43F5E).copy(alpha = 0.20f),
                        iconTint = Color(0xFFFDA4AF),
                        trailingText = if (state.remindersEnabled) "On" else "Off",
                        onClick = { onNavigate(Routes.SETTINGS_REMINDERS) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    // Item 4: How it looks (Reordered into Preferences group)
                    SettingRow(
                        title = "How it looks",
                        subtitle = "Pure dark theme, currency & ring display",
                        icon = Icons.Rounded.Palette,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.20f),
                        iconTint = Color(0xFF67E8F9),
                        trailingText = state.homeCurrency,
                        onClick = { onNavigate(Routes.SETTINGS_APPEARANCE) },
                    )
                }
            }

            // 3. Group: SYSTEM & DATA SAFETY
            Column {
                SettingSectionHeader("System & Data Safety")
                SettingSectionCard {
                    // Item 5: App lock (Direct inline switch with jump-to highlight)
                    val appLockBorderColor by animateColorAsState(
                        targetValue = if (highlightAppLock) colors.income else Color.Transparent,
                        animationSpec = tween(400),
                        label = "appLockHighlight",
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (highlightAppLock) colors.income.copy(alpha = 0.12f) else Color.Transparent,
                        border = if (highlightAppLock) BorderStroke(1.5.dp, appLockBorderColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(appLockRequester),
                    ) {
                        Column {
                            SettingSwitchRow(
                                title = "App lock",
                                subtitle = if (state.appLockEnabled) "Protected by biometric & device PIN" else "Biometric & device PIN encryption",
                                checked = state.appLockEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        if (keyguardManager?.isDeviceSecure == true) {
                                            viewModel.setAppLockEnabled(true)
                                            Toast.makeText(context, "App lock enabled", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Please configure a screen lock (PIN, pattern or biometric) in your phone settings first.",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    } else {
                                        viewModel.setAppLockEnabled(false)
                                        Toast.makeText(context, "App lock disabled", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                icon = Icons.Rounded.Lock,
                                iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.20f),
                                iconTint = Color(0xFFC4B5FD),
                            )

                            if (state.appLockEnabled) {
                                SettingDivider(startIndent = 66.dp)
                                SettingRow(
                                    title = "Require lock",
                                    subtitle = "When to ask for authentication",
                                    icon = Icons.Rounded.AccessTime,
                                    iconBgColor = Color(0xFF6366F1).copy(alpha = 0.20f),
                                    iconTint = Color(0xFFA5B4FC),
                                    trailingText = timeoutLabel,
                                    onClick = { showTimeoutSheet = true },
                                )
                            }
                        }
                    }
                    SettingDivider(startIndent = 66.dp)

                    // Item 6: Data backup (Shows actual backup date or null if not yet backed up)
                    val txCount = state.totalTransactions
                    val backupSubtitle = "${pluralize(txCount, "transaction", "transactions")} saved on this phone"
                    val backupTrailing = if (state.lastBackupTimestamp != null) backupDateStr else null
                    SettingRow(
                        title = "Data backup",
                        subtitle = backupSubtitle,
                        icon = Icons.Rounded.Upload,
                        iconBgColor = Color(0xFF38BDF8).copy(alpha = 0.20f),
                        iconTint = Color(0xFF7DD3FC),
                        trailingText = backupTrailing,
                        onClick = { showBackupSheet = true },
                    )
                    SettingDivider(startIndent = 66.dp)

                    // Item 7: Privacy & storage (Opens Privacy architecture & stats details)
                    SettingRow(
                        title = "Privacy & storage",
                        subtitle = "Local-only database encryption & Keystore",
                        icon = Icons.Rounded.Shield,
                        iconBgColor = Color(0xFF14B8A6).copy(alpha = 0.20f),
                        iconTint = Color(0xFF5EEAD4),
                        trailingText = "Details",
                        onClick = { onNavigate(Routes.SETTINGS_PRIVACY) },
                    )
                    SettingDivider(startIndent = 66.dp)

                    // Item 8: Delete all data button
                    SettingRow(
                        title = "Delete all data",
                        subtitle = "Permanently wipe everything from this phone",
                        icon = Icons.Rounded.DeleteForever,
                        iconBgColor = colors.spend.copy(alpha = 0.20f),
                        iconTint = colors.spend,
                        isDestructive = true,
                        onClick = { showDeleteActionSheet = true },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Minimal Footer
            Text(
                text = "Moneyish v1.0 • 100% Local & Offline",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // Layout padding: nav bar height (72dp) + 16dp = 88dp + navigation bar insets
            Spacer(Modifier.height(88.dp))
        }
    }

    // Modal Bottom Sheet: Data Backup & Restore Action Sheet
    if (showBackupSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBackupSheet = false },
            containerColor = colors.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Data Backup & Restore",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                val backupHeaderSubtitle = if (state.lastBackupTimestamp != null) {
                    "Last backup created: $backupDateStr"
                } else {
                    "No backup created yet. Save your records to protect against phone loss."
                }
                Text(
                    text = backupHeaderSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.lastBackupTimestamp == null) Color(0xFFF59E0B) else colors.textTertiary,
                )

                Spacer(Modifier.height(20.dp))

                SettingSectionCard {
                    SettingRow(
                        title = "Export JSON backup",
                        subtitle = "Save all ${pluralize(state.totalTransactions, "transaction", "transactions")} to a file",
                        icon = Icons.Rounded.Upload,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.20f),
                        iconTint = Color(0xFF6EE7B7),
                        onClick = {
                            val filename = "moneyish_backup_${System.currentTimeMillis()}.json"
                            exportLauncher.launch(filename)
                            showBackupSheet = false
                        },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Restore from JSON",
                        subtitle = "Restore entries from an existing backup file",
                        icon = Icons.Rounded.Download,
                        iconBgColor = Color(0xFF06B6D4).copy(alpha = 0.20f),
                        iconTint = Color(0xFF67E8F9),
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                            showBackupSheet = false
                        },
                    )
                    SettingDivider(startIndent = 66.dp)

                    SettingRow(
                        title = "Import from bank statement",
                        subtitle = "Direct bank CSV import (HDFC, SBI, ICICI, etc.)",
                        icon = Icons.Rounded.AccountBalance,
                        iconBgColor = Color(0xFFF59E0B).copy(alpha = 0.20f),
                        iconTint = Color(0xFFFCD34D),
                        trailingText = "Upcoming",
                        onClick = {
                            showBackupSheet = false
                            showCsvUpcomingDialog = true
                        },
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Modal Bottom Sheet: Delete All Data Action Sheet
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

    // Informative Dialog for Bank Statement CSV Import (Upcoming feature)
    if (showCsvUpcomingDialog) {
        AlertDialog(
            onDismissRequest = { showCsvUpcomingDialog = false },
            containerColor = colors.surface,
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

    // Modal Bottom Sheet: Require Lock Timeout (Apple-style)
    if (showTimeoutSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimeoutSheet = false },
            containerColor = colors.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Require Lock",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Choose when Moneyish requires biometric or device PIN authentication.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AUTO_LOCK_OPTIONS.forEach { option ->
                        val isSelected = state.appLockTimeoutSeconds == option.seconds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) colors.surfaceHigh else colors.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) colors.income else colors.surfaceHigh.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    viewModel.setAppLockTimeoutSeconds(option.seconds)
                                    showTimeoutSheet = false
                                    Toast.makeText(context, "Require lock: ${option.title}", Toast.LENGTH_SHORT).show()
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                        lineHeight = 16.sp,
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(colors.income),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = colors.onCtaCream,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Vault status check row with explicit icon, title, and status text.
 * Strictly pairs green for good and amber for needs-attention. Never relies on color alone.
 * Touch target at least 44x44.
 */
@Composable
private fun VaultCheckRow(
    title: String,
    statusText: String,
    isWarning: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: (() -> Unit)?,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(clickableModifier)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .semantics { contentDescription = accessibilityLabel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isWarning) Color(0xFFF59E0B) else colors.textTertiary,
            )
            if (onClick != null) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (isWarning) Color(0xFFF59E0B) else colors.textTertiary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
