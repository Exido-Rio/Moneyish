package com.aditya.moneyish.feature.home

import com.aditya.moneyish.core.widget.WidgetUpdater

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

private val SheetBackground: Color
    @Composable get() = MoneyishTheme.colors.surface
private val CardBg: Color
    @Composable get() = MoneyishTheme.colors.surfaceHigh
private val CardBorder: Color
    @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TextMuted: Color
    @Composable get() = MoneyishTheme.colors.textSecondary
private val TextTertiary: Color
    @Composable get() = MoneyishTheme.colors.textTertiary
private val MintCta: Color
    @Composable get() = MoneyishTheme.colors.ctaCream
private val CoralExpense: Color
    @Composable get() = MoneyishTheme.colors.spend
private val GreenIncome: Color
    @Composable get() = MoneyishTheme.colors.income

/**
 * Premium Apple-style Add / Edit Transaction Sheet.
 * Features:
 * - When updating an existing log, defaults to updating current date and time.
 * - Clear option to keep original date & time or pick custom date & time for old records.
 * - High-contrast hero amount display with quick nudge pills (+₹100, +₹500, +₹1,000).
 * - Multi-colored category chips with jewel color indicators.
 * - Quick merchant/note suggestion chips.
 * - Sleek dark aesthetics matching the rest of Moneyish.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditSheet(
    editId: Long?,
    onDismiss: () -> Unit,
    viewModel: AddEditViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    LaunchedEffect(editId) {
        if (editId == null) {
            viewModel.startNew(TransactionType.EXPENSE)
        } else {
            viewModel.startEdit(editId)
        }
    }

    val categories by remember(state.type) {
        viewModel.categoriesFor(state.type)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val recentMessages by remember(state.type) {
        viewModel.messagesFor(state.type)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val fullDateTimeFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }

    val formattedNow = remember {
        LocalDateTime.now().format(fullDateTimeFormatter)
    }

    val formattedOriginal = remember(state.originalTimestamp) {
        state.originalTimestamp?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone).format(fullDateTimeFormatter)
        }
    }
    val formattedOriginalTime = remember(state.originalTimestamp) {
        state.originalTimestamp?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone).format(timeFormatter)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(colors.surfaceHigh, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Apple-style Navigation Bar (Cancel, Title, Done)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 15.5.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Text(
                    text = if (state.editingId == null) "New Payment" else "Edit Payment",
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )

                TextButton(
                    onClick = {
                        viewModel.save {
                            WidgetUpdater.updateAll(context)
                            onDismiss()
                        }
                    },
                    enabled = state.isValid,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Done",
                        fontSize = 15.5.sp,
                        color = if (state.isValid) MintCta else MintCta.copy(alpha = 0.35f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // 2. Type Selector Pill Switch (Expense vs Income)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceHigh)
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Expense tab
                val isExpense = state.type == TransactionType.EXPENSE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isExpense) (if (isDark) Color(0xFF33151A) else CoralExpense.copy(alpha = 0.15f)) else Color.Transparent)
                        .border(
                            width = if (isExpense) 1.2.dp else 0.dp,
                            color = if (isExpense) CoralExpense.copy(alpha = 0.60f) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { viewModel.onTypeChange(TransactionType.EXPENSE) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (isExpense) CoralExpense else colors.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Expense",
                            fontSize = 14.5.sp,
                            fontWeight = if (isExpense) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isExpense) (if (isDark) Color.White else CoralExpense) else colors.textSecondary,
                        )
                    }
                }

                // Income tab
                val isIncome = state.type == TransactionType.INCOME
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isIncome) (if (isDark) Color(0xFF123022) else GreenIncome.copy(alpha = 0.15f)) else Color.Transparent)
                        .border(
                            width = if (isIncome) 1.2.dp else 0.dp,
                            color = if (isIncome) GreenIncome.copy(alpha = 0.60f) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { viewModel.onTypeChange(TransactionType.INCOME) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = if (isIncome) GreenIncome else colors.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Income",
                            fontSize = 14.5.sp,
                            fontWeight = if (isIncome) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isIncome) (if (isDark) Color.White else GreenIncome) else colors.textSecondary,
                        )
                    }
                }
            }

            // 3. Hero Amount Card with Nudge Pills
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardBg,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "AMOUNT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            letterSpacing = 0.5.sp,
                        )

                        if (state.amountText.isNotBlank()) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { viewModel.onAmountChange("") }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Main currency symbol & amount input
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = currencySymbol(state.homeCurrency),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.type == TransactionType.EXPENSE) CoralExpense else GreenIncome,
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.amountText.isEmpty()) {
                                Text(
                                    text = "0.00",
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = state.amountText,
                                onValueChange = viewModel::onAmountChange,
                                textStyle = TextStyle(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                cursorBrush = SolidColor(MintCta),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Quick amount nudges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(100L, 500L, 1000L, 2000L).forEach { nudge ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.surfaceHigh),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.addNudgeAmount(nudge) },
                            ) {
                                Text(
                                    text = "+₹$nudge",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4. Category Selector (Jewel Colored Chips)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { category ->
                        val isSelected = state.categoryId == category.id
                        val jewelColor = CategoryColors.tileColor(category.id, category.icon, category.name)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) jewelColor.copy(alpha = 0.22f) else colors.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) jewelColor else colors.surfaceHigh,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.onCategoryChange(category.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                CategoryIcon(
                                    categoryId = category.id,
                                    iconKey = category.icon,
                                    tint = if (isSelected) jewelColor else jewelColor.copy(alpha = 0.70f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = category.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) (if (isDark) Color.White else jewelColor) else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // 5. Note / Merchant Input with Smart Suggestion Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NOTE / MERCHANT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardBg,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.note.isEmpty()) {
                                Text(
                                    text = "e.g. Uber, Wifi, Coffee, Groceries...",
                                    fontSize = 14.sp,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = state.note,
                                onValueChange = viewModel::onNoteChange,
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium,
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(MintCta),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Quick suggestion chips
                if (recentMessages.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recentMessages.take(6).forEach { item ->
                            val isChosen = state.note == item.message
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isChosen) colors.accent.copy(alpha = 0.20f) else colors.surface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isChosen) colors.accent else colors.surfaceHigh,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.selectMessage(item) },
                            ) {
                                Text(
                                    text = item.message,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChosen) (if (isDark) Color.White else colors.accent) else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // One-off Expense Switch (Only for Expense)
            if (state.type == TransactionType.EXPENSE) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBg,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.setOneOff(!state.isOneOff) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "One-off expense",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Excluded from everyday budget gauge & pace",
                                fontSize = 11.5.sp,
                                color = TextMuted,
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = state.isOneOff,
                            onCheckedChange = { viewModel.setOneOff(it) },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MintCta,
                                uncheckedThumbColor = colors.textTertiary,
                                uncheckedTrackColor = colors.surfaceHigh,
                            ),
                        )
                    }
                }
            }

            // 6. RECORD DATE & TIME (Apple Inset Grouped Card)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RECORD DATE & TIME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp,
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBg,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        // Quick Action Presets (When editing an existing record)
                        if (state.editingId != null) {
                            val isOriginalActive = !state.useCurrentDateTime &&
                                state.originalTimestamp == state.selectedDateTime.atZone(zone).toInstant().toEpochMilli()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Preset 1: ⚡ Now
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (state.useCurrentDateTime) MintCta.copy(alpha = 0.16f) else colors.surface,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (state.useCurrentDateTime) MintCta.copy(alpha = 0.70f) else colors.surfaceHigh,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setUseCurrentDateTime(true) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FlashOn,
                                            contentDescription = null,
                                            tint = if (state.useCurrentDateTime) MintCta else TextMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Set to Now",
                                            fontSize = 12.5.sp,
                                            fontWeight = if (state.useCurrentDateTime) FontWeight.Bold else FontWeight.Medium,
                                            color = if (state.useCurrentDateTime) MintCta else colors.textSecondary,
                                        )
                                    }
                                }

                                // Preset 2: 🕒 Original Time
                                if (formattedOriginalTime != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isOriginalActive) colors.accent.copy(alpha = 0.16f) else colors.surface,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isOriginalActive) colors.accent.copy(alpha = 0.70f) else colors.surfaceHigh,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { viewModel.setUseCurrentDateTime(false) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = if (isOriginalActive) colors.accent else TextMuted,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Original ($formattedOriginalTime)",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isOriginalActive) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isOriginalActive) colors.accent else colors.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.5.dp, color = CardBorder)
                        }

                        // Row 1: Date
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val current = state.selectedDateTime
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            viewModel.onDateChange(LocalDate.of(year, month + 1, dayOfMonth))
                                        },
                                        current.year,
                                        current.monthValue - 1,
                                        current.dayOfMonth,
                                    ).show()
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "Date",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.surfaceHigh),
                            ) {
                                Text(
                                    text = state.selectedDateTime.format(dateFormatter),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = CardBorder)

                        // Row 2: Time
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val current = state.selectedDateTime
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            viewModel.onTimeChange(hourOfDay, minute)
                                        },
                                        current.hour,
                                        current.minute,
                                        false,
                                    ).show()
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "Time",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.surfaceHigh),
                            ) {
                                Text(
                                    text = state.selectedDateTime.format(timeFormatter),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // 7. Primary Action Button ("Update Payment" / "Save Payment")
            Button(
                onClick = {
                    viewModel.save {
                        WidgetUpdater.updateAll(context)
                        onDismiss()
                    }
                },
                enabled = state.isValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintCta,
                    contentColor = Color(0xFF06180E),
                    disabledContainerColor = colors.surfaceHigh,
                    disabledContentColor = colors.textTertiary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (state.editingId == null) "Save Payment" else "Update Payment",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // 8. Destructive Delete Action (if editing existing record)
            if (state.editingId != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF221316) else CoralExpense.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF3F1F24) else CoralExpense.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDeleteConfirmDialog = true },
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = CoralExpense,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Delete Payment",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralExpense,
                        )
                    }
                }
            }
        }
    }

    // Confirmation dialog before deleting a record
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Delete record?",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this payment record? This action cannot be undone.",
                    color = TextMuted,
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.delete(onDeleted = {
                            WidgetUpdater.updateAll(context)
                            onDismiss()
                        })
                    },
                ) {
                    Text("Delete", color = CoralExpense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
        )
    }
}

private fun currencySymbol(currencyCode: String): String =
    runCatching { Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE) }
        .getOrDefault(currencyCode)
