package com.aditya.moneyish.feature.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme

data class KnownBankEntry(
    val packageName: String,
    val name: String,
    val subtitle: String,
    val isPrivateSpaceCandidate: Boolean = false,
)

object BankAppCatalog {
    val POPULAR_BANKS = listOf(
        KnownBankEntry(
            packageName = "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge",
            name = "Kotak 811",
            subtitle = "Zero balance savings & UPI (Supports Private Space)",
            isPrivateSpaceCandidate = true,
        ),
        KnownBankEntry(
            packageName = "com.msf.kbank.mobile",
            name = "Kotak Mobile Banking",
            subtitle = "Kotak Mahindra Bank app",
            isPrivateSpaceCandidate = true,
        ),
        KnownBankEntry(
            packageName = "com.google.android.apps.nbu.paisa.user",
            name = "Google Pay",
            subtitle = "UPI & contactless payments",
        ),
        KnownBankEntry(
            packageName = "com.phonepe.app",
            name = "PhonePe",
            subtitle = "UPI, recharges & payments",
        ),
        KnownBankEntry(
            packageName = "net.one97.paytm",
            name = "Paytm",
            subtitle = "Wallet, UPI & soundbox alerts",
        ),
        KnownBankEntry(
            packageName = "com.dreamplug.androidapp",
            name = "CRED",
            subtitle = "Credit cards & UPI payments",
        ),
        KnownBankEntry(
            packageName = "in.org.npci.upiapp",
            name = "BHIM UPI",
            subtitle = "NPCI official UPI app",
        ),
        KnownBankEntry(
            packageName = "com.csam.icici.bank.imobile",
            name = "iMobile Pay (ICICI)",
            subtitle = "ICICI Bank mobile banking",
        ),
        KnownBankEntry(
            packageName = "com.snapwork.hdfc",
            name = "HDFC Bank MobileBanking",
            subtitle = "HDFC Bank official app",
        ),
        KnownBankEntry(
            packageName = "com.sbi.lotusintouch",
            name = "YONO SBI",
            subtitle = "State Bank of India banking",
        ),
        KnownBankEntry(
            packageName = "com.axis.mobile",
            name = "Axis Mobile",
            subtitle = "Axis Bank mobile banking",
        ),
        KnownBankEntry(
            packageName = "in.amazon.mShop.android.shopping",
            name = "Amazon Pay",
            subtitle = "Amazon UPI & scan payments",
        ),
    )

    fun getDisplayName(packageName: String, pm: PackageManager): String {
        POPULAR_BANKS.firstOrNull { it.packageName == packageName }?.let { return it.name }
        if (packageName == "com.google.android.apps.messaging") return "Google Messages (SMS)"
        if (packageName == "com.samsung.android.messaging") return "Samsung Messages (SMS)"

        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            val label = info.loadLabel(pm).toString()
            if (label.isNotBlank()) label else packageName.substringAfterLast(".").replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            packageName.substringAfterLast(".").replaceFirstChar { it.uppercase() }
        }
    }
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isKnownBank: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAppsCaptureScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var hasPermission by remember {
        mutableStateOf(
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName),
        )
    }

    // Automatically check if notification permission was granted on return
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showAddAppSheet by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = glassScreenBackground(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.space16, vertical = Dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                    )
                }
                Text(
                    text = "Bank & UPI apps capture",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
            }

            // Timeline Stepper Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.space20, vertical = Dimens.space16),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Step 1: Notification Permission
                TimelineStepRow(
                    stepNumber = "1",
                    isComplete = hasPermission,
                    isLast = false,
                ) {
                    StepCard(
                        title = "Allow notification access",
                        badgeText = if (hasPermission) "Done" else "Next",
                        badgeColor = if (hasPermission) colors.income else colors.textPrimary,
                        badgeBg = if (hasPermission) colors.income.copy(alpha = 0.15f) else colors.surfaceHigh,
                    ) {
                        Text(
                            text = "Tap to open system settings and turn on Moneyish under Notification access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            lineHeight = 18.sp,
                        )

                        if (!hasPermission) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "ON THE NEXT SCREENS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textTertiary,
                            )
                            Spacer(Modifier.height(6.dp))
                            InstructionRow(number = "1", text = "Tap Continue on the note that explains what Moneyish reads.")
                            InstructionRow(number = "2", text = "In Android's list, tap \"Moneyish\".")
                            InstructionRow(number = "3", text = "Turn on \"Allow notification access\", then tap Allow.")
                            InstructionRow(number = "4", text = "Go back to Moneyish. This step ticks itself.")
                            Spacer(Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    context.startActivity(intent)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Text(
                                    text = "Open notification access",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }

                // Step 2: Turn on capture & select apps
                TimelineStepRow(
                    stepNumber = "2",
                    isComplete = state.autoCaptureEnabled && hasPermission,
                    isLast = false,
                ) {
                    StepCard(
                        title = "Turn on capture",
                        badgeText = if (state.autoCaptureEnabled) "Active" else "Waiting",
                        badgeColor = if (state.autoCaptureEnabled) colors.income else colors.textTertiary,
                        badgeBg = if (state.autoCaptureEnabled) colors.income.copy(alpha = 0.15f) else colors.surfaceHigh,
                    ) {
                        Text(
                            text = "Flip the switch — incoming payments from selected apps start filing themselves.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            lineHeight = 18.sp,
                        )

                        Spacer(Modifier.height(8.dp))

                        // Toggle switch row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceHigh)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Capture payments",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Switch(
                                checked = state.autoCaptureEnabled,
                                onCheckedChange = { viewModel.setAutoCaptureEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.background,
                                    checkedTrackColor = colors.income,
                                ),
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "READ PAYMENTS FROM",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textTertiary,
                            )
                            if (state.capturedPackages.isNotEmpty()) {
                                Text(
                                    text = "${state.capturedPackages.size} active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Active captured apps list
                        if (state.capturedPackages.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceHigh.copy(alpha = 0.4f),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "No apps selected yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Tap '+ Add an app' below to pick which banking or UPI apps to listen to.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            val pm = context.packageManager
                            state.capturedPackages.forEach { pkg ->
                                val displayName = BankAppCatalog.getDisplayName(pkg, pm)
                                val appInfo = remember(pkg) {
                                    try {
                                        pm.getApplicationInfo(pkg, 0)
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                                val icon = remember(pkg) { appInfo?.loadIcon(pm) }
                                val isPrivateSpace = pkg.contains("kotak811", ignoreCase = true)

                                AppRowItem(
                                    label = displayName,
                                    subtitle = if (isPrivateSpace) "Private Space • Active listener" else "Active listener",
                                    icon = icon,
                                    onRemove = { viewModel.removeCapturedPackage(pkg) },
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        if (state.capturedPackages.size >= 2) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.30f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp),
                                    )
                                    Text(
                                        text = "Multiple listeners active: if both your UPI app and bank app alert for the same payment, duplicates can occur. Moneyish flags matching amounts within 3 min on Home for 1-tap review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        lineHeight = 16.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        // Add an app button
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAddAppSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceHigh.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color(0xFF282732)),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add an app",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Pick your bank, Kotak 811 (Private Space), or UPI app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // "Payments go to" Account Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceHigh)
                                .clickable { showAccountDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Payments go to",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${state.defaultCaptureAccount} · ${state.homeCurrency}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Step 3: Categorise once, save forever
                TimelineStepRow(
                    stepNumber = "3",
                    isComplete = state.autoCaptureEnabled,
                    isLast = true,
                ) {
                    StepCard(
                        title = "Categorise once, save forever",
                        badgeText = if (state.autoCaptureEnabled) "Active" else "Waiting",
                        badgeColor = if (state.autoCaptureEnabled) colors.income else colors.textTertiary,
                        badgeBg = if (state.autoCaptureEnabled) colors.income.copy(alpha = 0.15f) else colors.surfaceHigh,
                    ) {
                        Text(
                            text = "When a payment lands, Moneyish checks if you've ever filed this merchant or sender before. If yes, it tags the same category automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            lineHeight = 18.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "For new payments, it automatically infers categories (Food, Transport, Bills, Shopping, Health) or tags Miscellaneous. Cross-app duplicates and self-transfers within 3 minutes are flagged on Home for 1-tap review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }
    }

    // Add App Bottom Sheet
    if (showAddAppSheet) {
        AddAppBottomSheet(
            alreadySelectedPackages = state.capturedPackages,
            onAddPackage = { pkg ->
                viewModel.addCapturedPackage(pkg)
                showAddAppSheet = false
            },
            onDismiss = { showAddAppSheet = false },
        )
    }

    // Account Selection Sheet (Apple-style, no popup dialog)
    if (showAccountDialog) {
        val accounts = listOf("Bank", "Cash", "Credit Card", "Savings")
        ModalBottomSheet(
            onDismissRequest = { showAccountDialog = false },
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
                    text = "Payments Go To",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { acc ->
                        val isSelected = acc == state.defaultCaptureAccount
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.surfaceHigh else Color.Transparent)
                                .clickable {
                                    viewModel.setDefaultCaptureAccount(acc)
                                    showAccountDialog = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = acc,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.income,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TimelineStepRow(
    stepNumber: String,
    isComplete: Boolean,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Step indicator circle + connecting line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isComplete) colors.income else colors.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (isComplete) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.background,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                    )
                }
            }

            if (!isLast) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(Color(0xFF282732)),
                )
            }
        }

        // Main content card for this step
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
private fun StepCard(
    title: String,
    badgeText: String,
    badgeColor: Color,
    badgeBg: Color,
    content: @Composable () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, Color(0xFF23222D)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            content()
        }
    }
}

@Composable
private fun InstructionRow(number: String, text: String) {
    val colors = MoneyishTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = number,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textTertiary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun AppRowItem(
    label: String,
    subtitle: String,
    icon: Drawable?,
    onRemove: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                val bitmap = remember(icon) { icon.toBitmap(80, 80).asImageBitmap() }
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.income.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = colors.income,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }

            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAppBottomSheet(
    alreadySelectedPackages: Set<String>,
    onAddPackage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val context = LocalContext.current
    val pm = context.packageManager
    var searchQuery by remember { mutableStateOf("") }

    val allInstalledApps = remember {
        val launchIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(launchIntent, 0)
        resolveInfos.mapNotNull { ri ->
            val ai = ri.activityInfo?.applicationInfo ?: return@mapNotNull null
            val pkg = ai.packageName
            val label = ai.loadLabel(pm).toString()
            val lower = "$pkg $label".lowercase()
            val isBank = lower.contains("bank") || lower.contains("pay") ||
                lower.contains("upi") || lower.contains("kotak") ||
                lower.contains("sbi") || lower.contains("hdfc") ||
                lower.contains("icici") || lower.contains("axis") ||
                lower.contains("paisa") || lower.contains("cred") ||
                lower.contains("bhim") || lower.contains("wallet")
            InstalledAppItem(
                packageName = pkg,
                label = label,
                icon = ai.loadIcon(pm),
                isKnownBank = isBank,
            )
        }.distinctBy { it.packageName }
    }

    val popularBanks = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            BankAppCatalog.POPULAR_BANKS
        } else {
            BankAppCatalog.POPULAR_BANKS.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val filteredInstalledApps = remember(allInstalledApps, searchQuery) {
        if (searchQuery.isBlank()) {
            allInstalledApps.sortedBy { it.label.lowercase() }
        } else {
            allInstalledApps.filter {
                it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }.sortedBy { it.label.lowercase() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = liquidGlassSheetContainerColor(colors.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = "Add app to listen to",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pick which app's notifications Moneyish should capture. Private Space apps supported.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Spacer(Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Kotak, GPay, HDFC, etc...", color = colors.textTertiary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textTertiary,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.income,
                    unfocusedBorderColor = Color(0xFF282732),
                    focusedContainerColor = colors.surfaceHigh,
                    unfocusedContainerColor = colors.surfaceHigh,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                ),
                singleLine = true,
            )

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Section 1: Popular Banks & Private Space Candidates
                if (popularBanks.isNotEmpty()) {
                    item {
                        Text(
                            text = "POPULAR BANK & UPI APPS (SUPPORTS PRIVATE SPACE)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.income,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    items(popularBanks, key = { "bank_${it.packageName}" }) { bank ->
                        val isSelected = alreadySelectedPackages.contains(bank.packageName)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSelected) { onAddPackage(bank.packageName) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.surfaceHigh.copy(alpha = 0.4f) else colors.surfaceHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.income.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = colors.income,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = bank.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) colors.textTertiary else colors.textPrimary,
                                        )
                                        if (bank.isPrivateSpaceCandidate) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFF8B5CF6).copy(alpha = 0.2f),
                                            ) {
                                                Text(
                                                    text = "Private Space",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFFC4B5FD),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = bank.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                        maxLines = 1,
                                    )
                                }

                                if (isSelected) {
                                    Text(
                                        text = "Added",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.income,
                                        modifier = Modifier.padding(end = 4.dp),
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.income.copy(alpha = 0.15f),
                                    ) {
                                        Text(
                                            text = "+ Add",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.income,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Other Installed Apps
                item {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "ALL OTHER INSTALLED APPS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }

                items(filteredInstalledApps, key = { it.packageName }) { app ->
                    val isSelected = alreadySelectedPackages.contains(app.packageName)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSelected) { onAddPackage(app.packageName) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) colors.surfaceHigh.copy(alpha = 0.4f) else colors.surfaceHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (app.icon != null) {
                                val bitmap = remember(app.icon) { app.icon.toBitmap(72, 72).asImageBitmap() }
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF282732)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) colors.textTertiary else colors.textPrimary,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            }

                            if (isSelected) {
                                Text(
                                    text = "Added",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.income.copy(alpha = 0.15f),
                                ) {
                                    Text(
                                        text = "+ Add",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.income,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 3: SMS Apps (with clear duplicate warning)
                item {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceHigh.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, Color(0xFF382E20)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "SMS / Messages (Optional)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFBBF24),
                                )
                            }
                            Text(
                                text = "Reading SMS is off by default. Leaving it off is strongly recommended to prevent duplicate transactions already alerted by your banking apps. Only add if you need NEFT/RTGS alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
