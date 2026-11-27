package com.aditya.moneyish.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.notifications.MoneyishNotifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            viewModel.setRemindersEnabled(true)
            Toast.makeText(context, "Notification permission granted", Toast.LENGTH_SHORT).show()
        }
    }

    var showBillRemindersSheet by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var newBillTitle by remember { mutableStateOf("") }
    var newBillAmount by remember { mutableStateOf("") }
    var newBillDay by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glassScreenBackground(colors.background)),
    ) {
        SettingTopBar(title = "Reminders & widgets", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Android 13+ Notification Permission Banner
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.15f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Allow notifications",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Required to alert you before bills are due and confirm logged payments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }

                        TextButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        ) {
                            Text("Allow", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Card 1: Bill reminders entry row (Matches Image 9)
            SettingSectionCard {
                val subtitleText = "${state.billReminderDaysAhead} ${if (state.billReminderDaysAhead == 1) "day" else "days"} ahead${if (state.billReminderLateAlert) " · and when late" else ""}"
                SettingRow(
                    title = "Bill reminders",
                    subtitle = subtitleText,
                    icon = Icons.Rounded.Notifications,
                    iconBgColor = Color(0xFFF43F5E).copy(alpha = 0.2f),
                    iconTint = Color(0xFFFDA4AF),
                    trailingText = if (state.remindersEnabled) "On" else "Off",
                    onClick = { showBillRemindersSheet = true },
                )
            }

            // Card 2: Recurring Bills List
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = "Recurring bills (${state.recurringBills.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }

                        TextButton(onClick = { showAddBillDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = colors.income)
                        }
                    }

                    if (state.recurringBills.isEmpty()) {
                        Text(
                            text = "No recurring bills set up yet. Tap Add to add Recharge, Rent, Subscriptions, or Utilities.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        state.recurringBills.forEach { bill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceHigh)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bill.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Due day ${bill.dueDayOfMonth} of every month • ${bill.accountName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                    )
                                }

                                Text(
                                    text = Money.formatDecimal(bill.amountMinor, state.homeCurrency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.income,
                                    fontWeight = FontWeight.Bold,
                                )

                                IconButton(
                                    onClick = { viewModel.deleteRecurringBill(bill.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Monthly summary
            SettingSectionCard {
                SettingRow(
                    title = "Monthly summary",
                    subtitle = "Comes with bill reminders",
                    icon = Icons.Rounded.Description,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingText = if (state.remindersEnabled) "On" else "Off",
                    onClick = { viewModel.setRemindersEnabled(!state.remindersEnabled) },
                )
            }

            // Card 4: Widgets preview & toggles
            SettingSectionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF6366F1).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = Color(0xFFA5B4FC),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Widgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                    }

                    // Preview widget
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceHigh,
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    text = "LEFT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.spend,
                                )
                                Spacer(Modifier.height(4.dp))
                                val leftPreview = state.budgetMinor?.let {
                                    Money.formatMinorCompact(it, state.homeCurrency)
                                } ?: "₹0"
                                Text(
                                    text = if (state.hideAmountsWidgets) "••••" else leftPreview,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceHigh,
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (state.hideAmountsWidgets) "••••" else "₹0",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                SettingDivider()

                SettingSwitchRow(
                    title = "Hide amounts on widgets",
                    subtitle = "The ring still shows how the month is going",
                    checked = state.hideAmountsWidgets,
                    onCheckedChange = { viewModel.setHideAmountsWidgets(it) },
                    icon = Icons.Rounded.CalendarViewMonth,
                    iconBgColor = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                    iconTint = Color(0xFFC4B5FD),
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Modal Bottom Sheet: Bill Reminders (Matches Image 9 exactly)
    if (showBillRemindersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBillRemindersSheet = false },
            containerColor = liquidGlassSheetContainerColor(colors.surface),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "BILL REMINDERS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                // Enable reminders row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceHigh)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Enable reminders",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (state.remindersEnabled) "On" else "Off",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }

                    Switch(
                        checked = state.remindersEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.setRemindersEnabled(enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.income,
                            checkedTrackColor = colors.income.copy(alpha = 0.35f),
                        ),
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Dynamic Remind me text
                val daysText = when (state.billReminderDaysAhead) {
                    0 -> "Remind me on the day a bill is due."
                    1 -> "Remind me 1 day before a bill is due."
                    else -> "Remind me ${state.billReminderDaysAhead} days before a bill is due."
                }
                Text(
                    text = daysText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(14.dp))

                // Number picker row: 0 1 2 3 4 5 6 7
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (0..7).forEach { day ->
                        val isSelected = state.billReminderDaysAhead == day
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.income else colors.surfaceHigh)
                                .clickable { viewModel.setBillReminderDaysAhead(day) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF0F172A) else colors.textPrimary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "0 means on the day itself.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(22.dp))

                // IT WILL LOOK LIKE THIS header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "IT WILL LOOK LIKE THIS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textTertiary,
                    )

                    // Test notification sender
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceHigh,
                        modifier = Modifier.clickable {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                MoneyishNotifier.sendTestReminder(context)
                                Toast.makeText(context, "Test reminder sent to status bar!", Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Test",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.income,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Simulated push notification card (Exact match to Image 9)
                val upcoming = state.upcomingBill
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.income.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spend Map",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.income,
                                fontWeight = FontWeight.Bold,
                            )
                            val billTitle = upcoming?.title ?: "Recharge"
                            val dueNotice = when (state.billReminderDaysAhead) {
                                0 -> "is due today"
                                1 -> "is due in 1 day"
                                else -> "is due in ${state.billReminderDaysAhead} days"
                            }
                            Text(
                                text = "$billTitle $dueNotice",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            val billAmount = upcoming?.let { Money.formatMinorWhole(it.amountMinor, state.homeCurrency) } ?: "₹349"
                            Text(
                                text = "$billAmount · Sun 22 Nov",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Also when a bill is late row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceHigh)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Also when a bill is late",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Up to 3 days after its date",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }

                    Switch(
                        checked = state.billReminderLateAlert,
                        onCheckedChange = { viewModel.setBillReminderLateAlert(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.income,
                            checkedTrackColor = colors.income.copy(alpha = 0.35f),
                        ),
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Done Button (Cream/White button like Image 9)
                Button(
                    onClick = { showBillRemindersSheet = false },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showAddBillDialog) {
        ModalBottomSheet(
            onDismissRequest = { showAddBillDialog = false },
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
                Text(
                    text = "Add Recurring Bill",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Track regular dues like rent, electricity, and subscriptions",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(20.dp))

                val suggestions = listOf("Rent", "WiFi", "Electricity", "Mobile", "OTT")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggestions.forEach { suggestion ->
                        val isSelected = newBillTitle == suggestion
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) colors.income.copy(alpha = 0.2f) else colors.surfaceHigh,
                            modifier = Modifier.clickable { newBillTitle = suggestion },
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) colors.income else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = newBillTitle,
                    onValueChange = { newBillTitle = it },
                    label = { Text("Bill title (e.g. WiFi, Recharge, Rent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = newBillAmount,
                    onValueChange = { newBillAmount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (${state.homeCurrency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = newBillDay,
                    onValueChange = { newBillDay = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Due day of month (1 - 31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = {
                        val title = newBillTitle.trim()
                        val minor = Money.parseToMinor(newBillAmount, state.homeCurrency) ?: 0L
                        val day = newBillDay.toIntOrNull() ?: 1
                        if (title.isNotEmpty() && minor > 0) {
                            viewModel.addRecurringBill(
                                title = title,
                                amountMinor = minor,
                                dueDay = day,
                            )
                            newBillTitle = ""
                            newBillAmount = ""
                            newBillDay = ""
                            showAddBillDialog = false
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
                        text = "Save Bill",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
