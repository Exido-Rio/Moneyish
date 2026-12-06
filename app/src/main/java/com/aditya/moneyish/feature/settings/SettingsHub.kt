package com.aditya.moneyish.feature.settings

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import com.aditya.moneyish.core.export.AutoBackupSnapshot
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.navigation.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
    val isDark = colors.background.luminance() < 0.5f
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
    var snapshotToRestore by remember { mutableStateOf<AutoBackupSnapshot?>(null) }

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
            .background(glassScreenBackground(colors.background)),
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
            // 1. "Security / Vault Status" Bento Card (Matching screenshot)
            val encryptionActive = true
            val appLockActive = state.appLockEnabled
            val backupActive = state.lastBackupTimestamp != null
            val attentionCount = (if (!appLockActive) 1 else 0) + (if (!backupActive) 1 else 0)

            val statusTitle = when (attentionCount) {
                0 -> "Vault secure"
                1 -> "1 thing needs attention"
                else -> "$attentionCount things need attention"
            }
            val statusColor = if (attentionCount == 0) Color(0xFF10B981) else Color(0xFFF59E0B)
            val isGlass = LocalLiquidGlassEnabled.current

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glassSurfaceColor(colors.surface),
                border = if (isGlass) null else BorderStroke(1.dp, colors.surfaceHigh),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(24.dp))
                    .semantics {
                        contentDescription = "Vault status: $statusTitle. Encrypted on this phone, no trackers, no internet."
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    // Header: Title & Subtitle
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Encrypted on this phone · No trackers · No internet",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                    )

                    Spacer(Modifier.height(18.dp))

                    // Content: Left segmented donut ring + Right 3 status bullet rows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left Donut Ring (72dp) with lock icon
                        Box(
                            modifier = Modifier.size(72.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val mintColor = Color(0xFF10B981)
                            val amberColor = Color(0xFFF59E0B)

                            val seg1Color = mintColor // Encryption always active
                            val seg2Color = if (appLockActive) mintColor else amberColor
                            val seg3Color = if (backupActive) mintColor else amberColor

                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                val strokeWidth = 6.5.dp.toPx()
                                val arcLength = 100f

                                // Segment 1: Encryption (top-right arc, around -30°)
                                drawArc(
                                    color = seg1Color,
                                    startAngle = -30f,
                                    sweepAngle = arcLength,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                                // Segment 2: App lock (bottom-right/bottom arc, around 90°)
                                drawArc(
                                    color = seg2Color,
                                    startAngle = 90f,
                                    sweepAngle = arcLength,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                                // Segment 3: Backup (bottom-left/top-left arc, around 210°)
                                drawArc(
                                    color = seg3Color,
                                    startAngle = 210f,
                                    sweepAngle = arcLength,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Spacer(Modifier.width(20.dp))

                        // Right 3 bullet rows
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Row 1: Encryption
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981)),
                                    )
                                    Text(
                                        text = "Encryption",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                    )
                                }
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF10B981),
                                    fontSize = 13.5.sp,
                                )
                            }

                            // Row 2: App lock
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        coroutineScope.launch {
                                            highlightAppLock = true
                                            appLockRequester.bringIntoView()
                                            delay(2000)
                                            highlightAppLock = false
                                        }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (appLockActive) Color(0xFF10B981) else Color(0xFFF59E0B)),
                                    )
                                    Text(
                                        text = "App lock",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (appLockActive) "Protected" else "Needs setup",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (appLockActive) Color(0xFF10B981) else Color(0xFFF59E0B),
                                        fontSize = 13.5.sp,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = if (appLockActive) Color(0xFF10B981) else Color(0xFFF59E0B),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            // Row 3: Backup
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showBackupSheet = true },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (backupActive) Color(0xFF10B981) else Color(0xFFF59E0B)),
                                    )
                                    Text(
                                        text = "Backup",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (backupActive) backupDateStr ?: "Active" else "Never backed up",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (backupActive) colors.textPrimary else Color(0xFFF59E0B),
                                        fontSize = 13.5.sp,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = if (backupActive) colors.textTertiary else Color(0xFFF59E0B),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Group: PREFERENCES (Matching screenshot)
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
                        iconBgColor = if (isDark) Color(0xFF132E27) else Color(0xFF10B981).copy(alpha = 0.12f),
                        iconTint = Color(0xFF10B981),
                        trailingText = budgetText,
                        trailingTextColor = colors.textPrimary,
                        onClick = { onNavigate(Routes.SETTINGS_YOUR_MONEY) },
                    )
                    SettingDivider()

                    // Item 2: Auto-capture payments
                    SettingRow(
                        title = "Auto-capture payments",
                        subtitle = "Auto-detect payment notifications",
                        icon = Icons.Rounded.Contactless,
                        iconBgColor = if (isDark) Color(0xFF2E2214) else Color(0xFFF59E0B).copy(alpha = 0.12f),
                        iconTint = Color(0xFFF59E0B),
                        trailingText = if (state.autoCaptureEnabled) "Active" else "Off",
                        trailingTextColor = if (state.autoCaptureEnabled) Color(0xFF10B981) else colors.textSecondary,
                        onClick = { onNavigate(Routes.SETTINGS_LOGGING) },
                    )
                    SettingDivider()

                    // Item 3: Reminders & widgets
                    val billCount = state.recurringBills.size
                    val remindersSubtitle = "${pluralize(state.billReminderDaysAhead, "day", "days")} ahead • ${pluralize(billCount, "bill", "bills")} tracked"
                    SettingRow(
                        title = "Reminders & widgets",
                        subtitle = remindersSubtitle,
                        icon = Icons.Rounded.Notifications,
                        iconBgColor = if (isDark) Color(0xFF2E1818) else Color(0xFFF87171).copy(alpha = 0.12f),
                        iconTint = Color(0xFFF87171),
                        trailingText = if (state.remindersEnabled) "On" else "Off",
                        trailingTextColor = if (state.remindersEnabled) Color(0xFF10B981) else colors.textSecondary,
                        onClick = { onNavigate(Routes.SETTINGS_REMINDERS) },
                    )
                    SettingDivider()

                    // Item 4: How it looks
                    SettingRow(
                        title = "How it looks",
                        subtitle = "Theme, currency & Liquid Glass",
                        icon = Icons.Rounded.Palette,
                        iconBgColor = if (isDark) Color(0xFF10282C) else Color(0xFF2DD4BF).copy(alpha = 0.14f),
                        iconTint = Color(0xFF2DD4BF),
                        trailingText = state.homeCurrency,
                        trailingTextColor = colors.textPrimary,
                        onClick = { onNavigate(Routes.SETTINGS_APPEARANCE) },
                    )
                }
            }

            // 3. Group: SYSTEM & DATA SAFETY (Matching screenshot)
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
                                subtitle = "Biometric & device PIN encryption",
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
                                iconBgColor = if (isDark) Color(0xFF221B32) else Color(0xFFA78BFA).copy(alpha = 0.14f),
                                iconTint = Color(0xFFA78BFA),
                            )

                            if (state.appLockEnabled) {
                                SettingDivider()
                                SettingRow(
                                    title = "Require lock",
                                    subtitle = "When to ask for authentication",
                                    icon = Icons.Rounded.AccessTime,
                                    iconBgColor = if (isDark) Color(0xFF6366F1).copy(alpha = 0.20f) else Color(0xFF6366F1).copy(alpha = 0.12f),
                                    iconTint = Color(0xFFA5B4FC),
                                    trailingText = timeoutLabel,
                                    onClick = { showTimeoutSheet = true },
                                )
                            }
                        }
                    }
                    SettingDivider()

                    // Item 6: Data backup
                    SettingRow(
                        title = "Data backup",
                        subtitle = null,
                        icon = Icons.Rounded.Upload,
                        iconBgColor = if (isDark) Color(0xFF122432) else Color(0xFF38BDF8).copy(alpha = 0.14f),
                        iconTint = Color(0xFF38BDF8),
                        trailingText = null,
                        onClick = { showBackupSheet = true },
                    )
                    SettingDivider()

                    // Item 7: Data privacy & storage
                    SettingRow(
                        title = "Data privacy & storage",
                        subtitle = null,
                        icon = Icons.Rounded.Shield,
                        iconBgColor = if (isDark) Color(0xFF132B25) else Color(0xFF14B8A6).copy(alpha = 0.14f),
                        iconTint = Color(0xFF14B8A6),
                        trailingText = null,
                        onClick = { onNavigate(Routes.SETTINGS_PRIVACY) },
                    )
                    SettingDivider()

                    // Item 8: Delete all data button
                    SettingRow(
                        title = "Delete all data",
                        subtitle = "Permanently wipe everything from this phone",
                        icon = Icons.Rounded.DeleteForever,
                        iconBgColor = if (isDark) Color(0xFF2D161A) else Color(0xFFEF4444).copy(alpha = 0.12f),
                        iconTint = Color(0xFFEF4444),
                        isDestructive = true,
                        onClick = { showDeleteActionSheet = true },
                    )
                }
            }

            // 4. Group: ABOUT
            Column {
                SettingSectionHeader("About")
                SettingSectionCard {
                    SettingRow(
                        title = "Help & about",
                        subtitle = "How Moneyish works, gestures, vault & license",
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        iconBgColor = if (isDark) Color(0xFF191F36) else Color(0xFF6366F1).copy(alpha = 0.12f),
                        iconTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                        trailingText = "v${BuildConfig.VERSION_NAME}",
                        trailingTextColor = colors.textSecondary,
                        onClick = { onNavigate(Routes.SETTINGS_HELP) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Minimal Footer
            Text(
                text = "Moneyish v${BuildConfig.VERSION_NAME} • 100% Local & Offline",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // Safe bottom padding for floating dock
            Spacer(Modifier.height(100.dp))
        }
    }

    // Modal Bottom Sheet: Data Backup & Restore Action Sheet
    if (showBackupSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBackupSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                    "Last backup: $backupDateStr · Encrypted & secure"
                } else {
                    "No backup created yet. Automatic backups protect against phone loss."
                }
                Text(
                    text = backupHeaderSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.lastBackupTimestamp == null) Color(0xFFF59E0B) else colors.textTertiary,
                )

                Spacer(Modifier.height(20.dp))

                // 1. Automatic Backup Section
                SettingSectionCard {
                    SettingSwitchRow(
                        title = "Automatic daily backup",
                        subtitle = "Hardware-encrypted (AES-256 GCM) on device",
                        icon = Icons.Rounded.Shield,
                        iconBgColor = Color(0xFF10B981).copy(alpha = 0.20f),
                        iconTint = Color(0xFF6EE7B7),
                        checked = state.autoBackupEnabled,
                        onCheckedChange = { viewModel.setAutoBackupEnabled(it) },
                    )
                    SettingDivider(startIndent = 66.dp)
                    SettingRow(
                        title = "Back up now",
                        subtitle = "Save an encrypted snapshot immediately",
                        icon = Icons.Rounded.Upload,
                        iconBgColor = Color(0xFF0EA5E9).copy(alpha = 0.20f),
                        iconTint = Color(0xFF38BDF8),
                        onClick = {
                            viewModel.createAutoBackupNow(
                                onSuccess = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() },
                            )
                        },
                    )
                }

                // 2. Saved Snapshots Section
                if (state.autoBackupSnapshots.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "SAVED ENCRYPTED SNAPSHOTS (${state.autoBackupSnapshots.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                    SettingSectionCard {
                        state.autoBackupSnapshots.take(3).forEachIndexed { idx, snapshot ->
                            if (idx > 0) SettingDivider(startIndent = 66.dp)
                            val dateStr = remember(snapshot.timestamp) {
                                val dt = Instant.ofEpochMilli(snapshot.timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
                                dt.format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
                            }
                            SettingRow(
                                title = dateStr,
                                subtitle = "${snapshot.transactionCount} entries · AES-256 encrypted",
                                icon = Icons.Rounded.Download,
                                iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.20f),
                                iconTint = Color(0xFFA78BFA),
                                trailingText = "Restore",
                                trailingTextColor = Color(0xFFA78BFA),
                                onClick = {
                                    snapshotToRestore = snapshot
                                },
                            )
                        }
                    }
                }

                // 3. Manual Export / Import Section
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "MANUAL FILE EXPORT & IMPORT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
                SettingSectionCard {
                    SettingRow(
                        title = "Export JSON file",
                        subtitle = "Save all ${pluralize(state.totalTransactions, "transaction", "transactions")}, bills & goals to a file",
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
                        title = "Restore from JSON file",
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

    // Confirmation Dialog for Auto-Backup Restoration
    if (snapshotToRestore != null) {
        val targetSnapshot = snapshotToRestore!!
        val dateStr = remember(targetSnapshot.timestamp) {
            val dt = Instant.ofEpochMilli(targetSnapshot.timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
            dt.format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
        }
        AlertDialog(
            onDismissRequest = { snapshotToRestore = null },
            title = { Text("Restore Auto-Backup?", color = colors.textPrimary) },
            text = {
                Text(
                    "This will restore your transactions, bills, goals, habits, and settings from the backup saved on $dateStr (${targetSnapshot.transactionCount} entries). Current records will be replaced.",
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreAutoBackup(
                            file = targetSnapshot.file,
                            onSuccess = {
                                Toast.makeText(context, "Data restored from auto-backup", Toast.LENGTH_SHORT).show()
                                showBackupSheet = false
                                snapshotToRestore = null
                            },
                            onError = { err ->
                                Toast.makeText(context, "Restore failed: $err", Toast.LENGTH_LONG).show()
                                snapshotToRestore = null
                            },
                        )
                    },
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { snapshotToRestore = null }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
        )
    }

    // Modal Bottom Sheet: Delete All Data Action Sheet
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

    // Informative Dialog for Bank Statement CSV Import (Upcoming feature)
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

    // Modal Bottom Sheet: Require Lock Timeout (Apple-style)
    if (showTimeoutSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimeoutSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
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
