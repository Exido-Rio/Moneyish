package com.aditya.moneyish.feature.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.notifications.CaptureStatus
import com.aditya.moneyish.core.notifications.NotificationCaptureLogger
import com.aditya.moneyish.core.notifications.PaymentNotificationParser
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun isNotificationAccessGranted(context: Context): Boolean {
    return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoggingFasterScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigateToBankApps: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val capturedLogs by NotificationCaptureLogger.logs.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(isNotificationAccessGranted(context)) }
    var showTestDialog by remember { mutableStateOf(false) }

    // Recheck permission when returning to screen
    LaunchedEffect(Unit) {
        hasPermission = isNotificationAccessGranted(context)
        if (hasPermission && !state.autoCaptureEnabled) {
            viewModel.setAutoCaptureEnabled(true)
        }
    }

    val isCaptureActive = hasPermission && state.autoCaptureEnabled

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "Logging faster", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Ways to get a payment into Moneyish without typing it. Google Pay, Kotak 811, and bank capture stay off until you turn them on.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // Card 1: Google Pay, Kotak 811 and bank apps
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToBankApps() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF97316).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contactless,
                                contentDescription = null,
                                tint = Color(0xFFFDBA74),
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bank & UPI apps capture",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (isCaptureActive) "On" else "Off",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCaptureActive) colors.income else colors.textTertiary,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Visual demonstration pill card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Kotak 811 / GPay • now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Paid ₹350 at Olive",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(20.dp),
                            )

                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "In Moneyish",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Olive • ₹350",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }

                    Text(
                        text = "You tap to pay or receive an SMS/UPI notice, and it automatically becomes an entry. Supports Private Space profiles on Android 15.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            }

            // Card 2: In-App Notification Capture Viewer (Diagnostics)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF23222D)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Recent notification logs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceHigh,
                                modifier = Modifier.clickable { showTestDialog = true },
                            ) {
                                Text(
                                    text = "Test",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            if (capturedLogs.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceHigh,
                                    modifier = Modifier.clickable { NotificationCaptureLogger.clear() },
                                ) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (capturedLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (!hasPermission) {
                                    "Notification access not granted. Tap above to enable."
                                } else {
                                    "Waiting for notifications...\nMake a payment or send a test notification to see logs here."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    } else {
                        val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm:ss") }
                        capturedLogs.take(15).forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    val appDisplayName = remember(log.packageName) {
                                        BankAppCatalog.getDisplayName(log.packageName, context.packageManager)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val timeStr = Instant.ofEpochMilli(log.timestamp)
                                            .atZone(ZoneId.systemDefault())
                                            .format(timeFmt)

                                        Text(
                                            text = appDisplayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            // User Profile Tag
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (log.isPrivateSpace) Color(0xFF8B5CF6).copy(alpha = 0.25f) else colors.surface,
                                            ) {
                                                Text(
                                                    text = if (log.isPrivateSpace) "Private Space" else "Personal",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    color = if (log.isPrivateSpace) Color(0xFFC4B5FD) else colors.textTertiary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }

                                            Text(
                                                text = timeStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textTertiary,
                                            )
                                        }
                                    }

                                    if (log.title.isNotBlank()) {
                                        Text(
                                            text = log.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary,
                                        )
                                    }

                                    if (log.text.isNotBlank()) {
                                        Text(
                                            text = log.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary,
                                            maxLines = 2,
                                        )
                                    }

                                    // Status Badge
                                    val (statusColor, statusIcon) = when (log.status) {
                                        CaptureStatus.CAPTURED -> colors.income to Icons.Rounded.CheckCircle
                                        CaptureStatus.POSSIBLE_DUPLICATE -> Color(0xFFFBBF24) to Icons.Rounded.Info
                                        CaptureStatus.DISABLED -> colors.travel to Icons.Rounded.Info
                                        CaptureStatus.NOT_MATCHED -> colors.textTertiary to Icons.Rounded.Info
                                        CaptureStatus.ERROR -> colors.spend to Icons.Rounded.ErrorOutline
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = statusIcon,
                                                contentDescription = null,
                                                tint = statusColor,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = log.details,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (!state.capturedPackages.contains(log.packageName)) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.income.copy(alpha = 0.15f),
                                                    modifier = Modifier.clickable {
                                                        viewModel.addCapturedPackage(log.packageName)
                                                        Toast.makeText(
                                                            context,
                                                            "$appDisplayName enabled for auto-capture",
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    },
                                                ) {
                                                    Text(
                                                        text = "+ Enable app",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.income,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }

                                            if (log.transactionId != null && !log.isDeleted) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.spend.copy(alpha = 0.15f),
                                                    modifier = Modifier.clickable {
                                                        viewModel.deleteTransaction(log.transactionId)
                                                    },
                                                ) {
                                                    Text(
                                                        text = "Delete",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.spend,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Other settings (Read text, Quick Settings tile, Lock screen)
            SettingSectionCard {
                SettingSwitchRow(
                    title = "Read text on this phone",
                    subtitle = "Finds amounts and dates in shared text. Offline on-device regex & heuristic.",
                    checked = state.readTextEnabled,
                    onCheckedChange = { viewModel.setReadTextEnabled(it) },
                    icon = Icons.Rounded.Description,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                )
                SettingDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Settings tile",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Log from the pull-down panel, anywhere",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceHigh,
                            modifier = Modifier.clickable {
                                Toast.makeText(context, "Quick Settings tile available in status pull-down", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Text(
                                text = "Add tile",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                SettingDivider()
                SettingRow(
                    title = "Lock screen",
                    subtitle = "Shows your month on your lock screen photo",
                    icon = Icons.Rounded.CropFree,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    iconTint = Color(0xFFC4B5FD),
                    onClick = {
                        Toast.makeText(context, "Lock screen widget coming soon", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }

    // Notification Parser Test Sheet (Apple-style, no popup dialog)
    if (showTestDialog) {
        var testText by remember { mutableStateOf("Paid Rs. 350 to Olive Bistro via UPI") }
        var testResult by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showTestDialog = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Test Notification Parser",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Paste a sample notification or SMS to verify amount and merchant extraction:",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = testText,
                    onValueChange = {
                        testText = it
                        testResult = null
                    },
                    label = { Text("Sample Text") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 4,
                )

                if (testResult != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (testResult?.startsWith("✓") == true) colors.income.copy(alpha = 0.15f) else colors.spend.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = testResult ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (testResult?.startsWith("✓") == true) colors.income else colors.spend,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        val parsed = PaymentNotificationParser.parse(
                            packageName = "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge",
                            title = "Kotak 811",
                            text = testText,
                        )
                        if (parsed != null) {
                            testResult = "✓ Extracted: ${parsed.type.name} of ₹${parsed.amountMinor / 100} for '${parsed.note}'"
                        } else {
                            testResult = "✗ Could not extract payment info from this text"
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Run Test",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
