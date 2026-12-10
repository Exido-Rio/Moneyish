package com.aditya.moneyish.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.notifications.MoneyishNotifier
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    var showMonthlySummarySheet by remember { mutableStateOf(false) }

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

            // Card 1: Bill reminders entry row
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
                        val today = remember { LocalDate.now() }
                        val currentMonthKey = remember { Periods.currentMonthKey() }
                        state.recurringBills.forEach { bill ->
                            val (statusLabel, statusColor) = when {
                                bill.lastPaidMonthKey == currentMonthKey && bill.lastPaidTimestamp != null ->
                                    "Paid this month" to colors.income
                                bill.lastPaidMonthKey == currentMonthKey ->
                                    "Starts next month" to colors.textSecondary
                                bill.dueDayOfMonth < today.dayOfMonth ->
                                    "Overdue" to colors.spend
                                bill.dueDayOfMonth == today.dayOfMonth ->
                                    "Due today" to colors.income
                                else ->
                                    bill.accountName to colors.textTertiary
                            }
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
                                        text = "Every ${formatDayOrdinal(bill.dueDayOfMonth)} • $statusLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor,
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

            // Card 3: Monthly summary (Upcoming)
            SettingSectionCard {
                SettingRow(
                    title = "Monthly summary",
                    subtitle = "End-of-month spending & pace recap",
                    icon = Icons.Rounded.Description,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.2f),
                    iconTint = Color(0xFF6EE7B7),
                    trailingBadge = "Upcoming",
                    showChevron = false,
                    onClick = { showMonthlySummarySheet = true },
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
                                val leftPreview = Money.formatMinorCompact(
                                    state.budgetMinor ?: 0L,
                                    state.homeCurrency,
                                )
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
                                    text = if (state.hideAmountsWidgets) {
                                        "••••"
                                    } else {
                                        Money.formatMinorCompact(state.todaySpendMinor, state.homeCurrency)
                                    },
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

    // Modal Bottom Sheet: Bill Reminders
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
                                MoneyishNotifier.sendTestReminder(
                                    context = context,
                                    currencyCode = state.homeCurrency,
                                    bill = state.upcomingBill,
                                )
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

                // Simulated push notification card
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
                                text = "Moneyish",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.income,
                                fontWeight = FontWeight.Bold,
                            )
                            val billTitle = upcoming?.title ?: "Sample bill"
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
                            val billAmount = Money.formatMinorWhole(
                                upcoming?.amountMinor ?: 500_00L,
                                state.homeCurrency,
                            )
                            val previewDate = remember(upcoming?.id, state.upcomingBillDaysLeft, state.billReminderDaysAhead) {
                                val daysOffset = if (upcoming != null) {
                                    state.upcomingBillDaysLeft.toLong()
                                } else {
                                    state.billReminderDaysAhead.toLong()
                                }
                                LocalDate.now()
                                    .plusDays(daysOffset)
                                    .format(DateTimeFormatter.ofPattern("EEE d MMM", Money.DISPLAY_LOCALE))
                            }
                            Text(
                                text = "$billAmount · $previewDate",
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

                // Done Button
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
        AddRecurringBillSheet(
            currencyCode = state.homeCurrency,
            onDismiss = { showAddBillDialog = false },
            onSave = { title, amountMinor, dueDay, countForCurrentMonth ->
                viewModel.addRecurringBill(
                    title = title,
                    amountMinor = amountMinor,
                    dueDay = dueDay,
                    countForCurrentMonth = countForCurrentMonth,
                )
                showAddBillDialog = false
            },
        )
    }

    if (showMonthlySummarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showMonthlySummarySheet = false },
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceHigh,
                ) {
                    Text(
                        text = "UPCOMING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Monthly summary",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "An end-of-month recap notification comparing total spend, top categories, and savings pace is planned for an upcoming release.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { showMonthlySummarySheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = "Got it",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringBillSheet(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (title: String, amountMinor: Long, dueDay: Int, countForCurrentMonth: Boolean) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val today = remember { LocalDate.now() }
    val defaultDay = remember(today) { today.dayOfMonth.toString() }

    var billTitle by remember { mutableStateOf("") }
    var billAmount by remember { mutableStateOf("") }
    var billDay by remember { mutableStateOf(defaultDay) }
    var countForCurrentMonth by remember { mutableStateOf(false) }

    var titleFocused by remember { mutableStateOf(false) }
    var amountFocused by remember { mutableStateOf(false) }
    var dayFocused by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }
    val dayFocusRequester = remember { FocusRequester() }

    val currSym = remember(currencyCode) { Money.currencySymbol(currencyCode) }
    val maxDecimals = remember(currencyCode) { Money.defaultFractionDigits(currencyCode) }
    val parsedMinor = remember(billAmount, currencyCode) { Money.parseToMinor(billAmount, currencyCode) ?: 0L }
    val parsedDay = billDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
    val isEarlierThanToday = billDay.toIntOrNull()?.let { it in 1 until today.dayOfMonth } == true
    val canSave = billTitle.trim().isNotEmpty() && parsedMinor > 0L

    val fieldBg = if (isDark) colors.surfaceHigh else colors.surfaceHigh.copy(alpha = 0.45f)
    val idleBorder = colors.textTertiary.copy(alpha = if (isDark) 0.34f else 0.28f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .background(colors.textTertiary.copy(alpha = 0.35f), CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Header with icon badge & close circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.income.copy(alpha = if (isDark) 0.18f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Add Recurring Bill",
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Monthly dues, rent & subscriptions",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = colors.textSecondary,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(fieldBg)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // 2. Hero Amount Card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "AMOUNT",
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.textSecondary,
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = fieldBg,
                    border = BorderStroke(
                        width = if (amountFocused || parsedMinor > 0L) 1.5.dp else 1.dp,
                        color = if (amountFocused || parsedMinor > 0L) colors.income else idleBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = currSym,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            ),
                            color = if (parsedMinor > 0L) colors.income else colors.textSecondary,
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (billAmount.isEmpty()) {
                                Text(
                                    text = "0",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    ),
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = billAmount,
                                onValueChange = { raw ->
                                    Money.sanitizeAmountInput(raw, currencyCode)?.let { billAmount = it }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(colors.income),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (maxDecimals > 0) KeyboardType.Decimal else KeyboardType.Number,
                                    imeAction = ImeAction.Next,
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { dayFocusRequester.requestFocus() },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(amountFocusRequester)
                                    .onFocusChanged { amountFocused = it.isFocused },
                            )
                        }

                        if (billAmount.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.textTertiary.copy(alpha = 0.22f))
                                    .clickable { billAmount = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear amount",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bill Name + Preset Pills
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "BILL NAME",
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.textSecondary,
                )

                val suggestions = listOf("Rent", "WiFi", "Electricity", "Mobile", "OTT", "Gym")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggestions.forEach { suggestion ->
                        val isSelected = billTitle.equals(suggestion, ignoreCase = true)
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.income.copy(alpha = if (isDark) 0.18f else 0.14f) else fieldBg,
                            border = BorderStroke(
                                width = 0.9.dp,
                                color = if (isSelected) colors.income else idleBorder,
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    billTitle = suggestion
                                    if (billAmount.isEmpty()) {
                                        amountFocusRequester.requestFocus()
                                    }
                                },
                        ) {
                            Text(
                                text = suggestion,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) colors.income else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = fieldBg,
                    border = BorderStroke(
                        width = if (titleFocused) 1.5.dp else 1.dp,
                        color = if (titleFocused) colors.income else idleBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (billTitle.isEmpty()) {
                                Text(
                                    text = "e.g. WiFi, Recharge, Rent",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = billTitle,
                                onValueChange = { billTitle = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(colors.income),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { amountFocusRequester.requestFocus() },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { titleFocused = it.isFocused },
                            )
                        }

                        if (billTitle.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(colors.textTertiary.copy(alpha = 0.22f))
                                    .clickable { billTitle = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear bill title",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4. Due Day Picker (Quick Chips + Custom Day Input)
            val currentMonthShort = remember(today) {
                today.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
            }
            val nextMonthShort = remember(today) {
                today.plusMonths(1).month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "DUE DAY",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = if (isEarlierThanToday && !countForCurrentMonth) {
                            "Starts $nextMonthShort ${formatDayOrdinal(parsedDay)}"
                        } else {
                            "Every ${formatDayOrdinal(parsedDay)} of month"
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.income,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(1, 5, 10, 15).forEach { dayOption ->
                        val isSelected = billDay.toIntOrNull() == dayOption
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.income.copy(alpha = if (isDark) 0.18f else 0.14f) else fieldBg,
                            border = BorderStroke(
                                width = 0.9.dp,
                                color = if (isSelected) colors.income else idleBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .clickable { billDay = dayOption.toString() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = formatDayOrdinal(dayOption),
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    ),
                                    color = if (isSelected) colors.income else colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    // Custom day (1 - 31) compact box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = fieldBg,
                        border = BorderStroke(
                            width = if (dayFocused) 1.5.dp else 1.dp,
                            color = if (dayFocused) colors.income else idleBorder,
                        ),
                        modifier = Modifier
                            .width(68.dp)
                            .height(42.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            if (billDay.isEmpty()) {
                                Text(
                                    text = "1-31",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = billDay,
                                onValueChange = { raw ->
                                    sanitizeDueDayInput(raw)?.let { billDay = it }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    textAlign = TextAlign.Center,
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(colors.income),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (canSave) {
                                            onSave(
                                                billTitle.trim(),
                                                parsedMinor,
                                                parsedDay,
                                                countForCurrentMonth && isEarlierThanToday,
                                            )
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(dayFocusRequester)
                                    .onFocusChanged { dayFocused = it.isFocused },
                            )
                        }
                    }
                }

                // Only shown when the chosen due day is already earlier than today in this month
                AnimatedVisibility(visible = isEarlierThanToday) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = fieldBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (countForCurrentMonth) colors.spend.copy(alpha = 0.65f) else idleBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { countForCurrentMonth = !countForCurrentMonth },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Count for this month",
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = if (countForCurrentMonth) {
                                        "Due $currentMonthShort ${formatDayOrdinal(parsedDay)} · counts as overdue"
                                    } else {
                                        "Starts next month ($nextMonthShort ${formatDayOrdinal(parsedDay)}) · not overdue"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = if (countForCurrentMonth) colors.spend else colors.textSecondary,
                                )
                            }
                            Switch(
                                checked = countForCurrentMonth,
                                onCheckedChange = { countForCurrentMonth = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.spend,
                                    checkedTrackColor = colors.spend.copy(alpha = 0.35f),
                                ),
                            )
                        }
                    }
                }
            }

            // 5. Primary CTA Pill
            Button(
                onClick = {
                    if (canSave) {
                        onSave(
                            billTitle.trim(),
                            parsedMinor,
                            parsedDay,
                            countForCurrentMonth && isEarlierThanToday,
                        )
                    }
                },
                enabled = canSave,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                    disabledContainerColor = fieldBg,
                    disabledContentColor = colors.textTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (canSave) {
                        "Save ${Money.formatMinorCompact(parsedMinor, currencyCode)} Bill"
                    } else {
                        "Save Bill"
                    },
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

internal fun sanitizeDueDayInput(raw: String): String? {
    val digits = raw.filter { it.isDigit() }.take(2)
    if (digits.isEmpty()) return ""
    val num = digits.toIntOrNull() ?: return null
    return if (num in 1..31) digits else null
}

internal fun formatDayOrdinal(day: Int): String {
    val clamped = day.coerceIn(1, 31)
    val mod100 = clamped % 100
    val suffix = if (mod100 in 11..13) {
        "th"
    } else {
        when (clamped % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
    return "$clamped$suffix"
}
