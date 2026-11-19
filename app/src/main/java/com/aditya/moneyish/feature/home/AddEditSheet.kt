package com.aditya.moneyish.feature.home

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

private val SheetBackground = Color(0xFF0F0E13)
private val CardBg = Color(0xFF161522)
private val CardBorder = Color(0xFF262438)
private val TextMuted = Color(0xFF9E9EA8)
private val TextTertiary = Color(0xFF6B6B76)
private val MintCta = Color(0xFF38E588)
private val CoralExpense = Color(0xFFFE8B77)
private val GreenIncome = Color(0xFF34D399)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .background(Color(0xFF4A4955), CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Header: Title + Close (X) Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (state.editingId == null) "New Payment" else "Edit Payment",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 24.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (state.editingId == null) "Log a transaction" else "Update payment record",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.5.sp,
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFF22212E), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 2. Type Selector Pill Switch (Expense vs Income)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF161522))
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Expense tab
                val isExpense = state.type == TransactionType.EXPENSE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isExpense) Color(0xFF2A1518) else Color.Transparent)
                        .border(
                            width = if (isExpense) 1.dp else 0.dp,
                            color = if (isExpense) Color(0xFF5E262C) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { viewModel.onTypeChange(TransactionType.EXPENSE) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (isExpense) CoralExpense else TextMuted,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Expense",
                            fontSize = 14.sp,
                            fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Medium,
                            color = if (isExpense) CoralExpense else TextMuted,
                        )
                    }
                }

                // Income tab
                val isIncome = state.type == TransactionType.INCOME
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isIncome) Color(0xFF10281E) else Color.Transparent)
                        .border(
                            width = if (isIncome) 1.dp else 0.dp,
                            color = if (isIncome) Color(0xFF1E523A) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { viewModel.onTypeChange(TransactionType.INCOME) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = if (isIncome) GreenIncome else TextMuted,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Income",
                            fontSize = 14.sp,
                            fontWeight = if (isIncome) FontWeight.Bold else FontWeight.Medium,
                            color = if (isIncome) GreenIncome else TextMuted,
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
                                    color = Color(0xFF484658),
                                )
                            }
                            BasicTextField(
                                value = state.amountText,
                                onValueChange = viewModel::onAmountChange,
                                textStyle = TextStyle(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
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
                                color = Color(0xFF222032),
                                border = BorderStroke(1.dp, Color(0xFF322E46)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.addNudgeAmount(nudge) },
                            ) {
                                Text(
                                    text = "+₹$nudge",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD4D3E2),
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
                            color = if (isSelected) jewelColor.copy(alpha = 0.22f) else Color(0xFF191824),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) jewelColor else Color(0xFF272538),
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
                                    tint = if (isSelected) jewelColor else Color(0xFF888698),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = category.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFFB0B0BD),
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
                            tint = Color(0xFF6B6A7D),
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
                                    color = Color(0xFF555368),
                                )
                            }
                            BasicTextField(
                                value = state.note,
                                onValueChange = viewModel::onNoteChange,
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = Color.White,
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
                                color = if (isChosen) colors.accent.copy(alpha = 0.20f) else Color(0xFF1B1A28),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isChosen) colors.accent else Color(0xFF2B283D),
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.selectMessage(item) },
                            ) {
                                Text(
                                    text = item.message,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChosen) Color.White else Color(0xFF9E9EA8),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 6. RECORD DATE & TIME (Defaults to updating current date & time, with option for old records!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "RECORD DATE & TIME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp,
                )

                if (state.editingId != null) {
                    // Updating an existing log:
                    // Option 1: Update to Current Time (Default!)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (state.useCurrentDateTime) Color(0xFF12231A) else CardBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (state.useCurrentDateTime) Color(0xFF1F4A38) else CardBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.setUseCurrentDateTime(true) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (state.useCurrentDateTime) MintCta.copy(alpha = 0.20f) else Color(0xFF242232)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FlashOn,
                                        contentDescription = null,
                                        tint = if (state.useCurrentDateTime) MintCta else TextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Update to current time (Default)",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.useCurrentDateTime) Color.White else Color(0xFFD4D3E2),
                                    )
                                    Text(
                                        text = "Now · $formattedNow",
                                        fontSize = 12.sp,
                                        color = if (state.useCurrentDateTime) MintCta else TextMuted,
                                    )
                                }
                            }

                            if (state.useCurrentDateTime) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MintCta,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Option 2: Keep original date & time (in case editing an old record!)
                    if (formattedOriginal != null) {
                        val isOriginalSelected = !state.useCurrentDateTime &&
                            state.originalTimestamp == state.selectedDateTime.atZone(zone).toInstant().toEpochMilli()

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isOriginalSelected) Color(0xFF1F1A2E) else CardBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isOriginalSelected) Color(0xFF3F325E) else CardBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.setUseCurrentDateTime(false) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (isOriginalSelected) colors.accent.copy(alpha = 0.20f) else Color(0xFF242232)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (isOriginalSelected) colors.accent else TextMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "Keep original record time",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOriginalSelected) Color.White else Color(0xFFD4D3E2),
                                        )
                                        Text(
                                            text = formattedOriginal,
                                            fontSize = 12.sp,
                                            color = if (isOriginalSelected) colors.accent else TextMuted,
                                        )
                                    }
                                }

                                if (isOriginalSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom Date & Time Picker Pills (Always accessible to fine-tune date/time)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Date button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1B1A28),
                        border = BorderStroke(1.dp, Color(0xFF2D2A40)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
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
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = state.selectedDateTime.format(dateFormatter),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }

                    // Time button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1B1A28),
                        border = BorderStroke(1.dp, Color(0xFF2D2A40)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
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
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = state.selectedDateTime.format(timeFormatter),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // 7. Primary Action Button ("Update Payment" / "Save Payment")
            Button(
                onClick = { viewModel.save(onSaved = onDismiss) },
                enabled = state.isValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintCta,
                    contentColor = Color(0xFF06180E),
                    disabledContainerColor = Color(0xFF222624),
                    disabledContentColor = Color(0xFF555F59),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (state.editingId == null) "Save Payment" else "Update Payment",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // 8. Delete Record Button (if editing existing record)
            if (state.editingId != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF201316),
                    border = BorderStroke(1.dp, Color(0xFF3F1F24)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDeleteConfirmDialog = true },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = CoralExpense,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Delete this payment record",
                            fontSize = 13.5.sp,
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
            containerColor = Color(0xFF191824),
            title = {
                Text(
                    text = "Delete record?",
                    color = Color.White,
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
                        viewModel.delete(onDeleted = onDismiss)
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
