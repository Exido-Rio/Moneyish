package com.aditya.moneyish.feature.home

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.widget.WidgetUpdater
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

@Immutable
private data class EditSheetPalette(
    val sheetBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val hairline: Color,
    val segmentTrack: Color,
    val segmentSelected: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val clearCircle: Color,
    val iconWell: Color,
    val text: Color,
    val muted: Color,
    val tertiary: Color,
    val mint: Color,
    val destructive: Color,
    val switchTrackOff: Color,
    val dragHandle: Color,
)

private val DarkEditSheetPalette = EditSheetPalette(
    sheetBg = Color(0xFF121215),
    cardBg = Color(0xFF17171C),
    cardBorder = Color(0xFF26262E),
    hairline = Color(0xFF23232B),
    segmentTrack = Color(0xFF1A1A20),
    segmentSelected = Color(0xFF2D2D36),
    pillBg = Color(0xFF1B1B22),
    pillBorder = Color(0xFF272730),
    clearCircle = Color(0xFF25252D),
    iconWell = Color(0xFF23232B),
    text = Color(0xFFF2F2F4),
    muted = Color(0xFF8A8A93),
    tertiary = Color(0xFF6B6B74),
    mint = Color(0xFF2ED8A3),
    destructive = Color(0xFFE56A54),
    switchTrackOff = Color(0xFF2D2D36),
    dragHandle = Color(0xFF3A3A44),
)

private val LightEditSheetPalette = EditSheetPalette(
    sheetBg = Color(0xFFF2F2F7),
    cardBg = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE2E2EA),
    hairline = Color(0xFFE8E8EF),
    segmentTrack = Color(0xFFE5E5EC),
    segmentSelected = Color(0xFFFFFFFF),
    pillBg = Color(0xFFFFFFFF),
    pillBorder = Color(0xFFE2E2EA),
    clearCircle = Color(0xFFE5E5EC),
    iconWell = Color(0xFFF0F0F6),
    text = Color(0xFF1C1C1E),
    muted = Color(0xFF636366),
    tertiary = Color(0xFF8E8E93),
    mint = Color(0xFF059669),
    destructive = Color(0xFFDC2626),
    switchTrackOff = Color(0xFFDCDCE4),
    dragHandle = Color(0xFFC7C7CC),
)

/**
 * Clean Add / Edit Payment bottom sheet with inline Expense/Income switch,
 * giant editable hero amount, grouped metadata rows, timestamp presets,
 * and an in-sheet searchable Category picker view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSheet(
    editId: Long?,
    onDismiss: () -> Unit,
    viewModel: AddEditViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val palette = if (isDark) DarkEditSheetPalette else LightEditSheetPalette
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    var showCategoryPicker by remember { mutableStateOf(false) }
    var categoryQuery by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }

    val formattedOriginalTime = remember(state.originalTimestamp) {
        state.originalTimestamp?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone).format(timeFormatter)
        }
    }

    val selectedCategory = remember(categories, state.categoryId, state.type) {
        categories.firstOrNull { it.id == state.categoryId }
            ?: categories.firstOrNull { it.id == AddEditViewModel.defaultCategoryId(state.type) }
            ?: categories.firstOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (showCategoryPicker) {
                showCategoryPicker = false
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = liquidGlassSheetContainerColor(palette.sheetBg),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(palette.dragHandle, CircleShape),
            )
        },
    ) {
        BackHandler(enabled = showCategoryPicker) {
            showCategoryPicker = false
        }

        if (showCategoryPicker) {
            CategoryPickerSheetContent(
                categories = categories,
                selectedCategoryId = selectedCategory?.id,
                query = categoryQuery,
                onQueryChange = { categoryQuery = it },
                palette = palette,
                onBack = { showCategoryPicker = false },
                onSelect = { category ->
                    viewModel.onCategoryChange(category.id)
                    showCategoryPicker = false
                },
            )
        } else {
            EditPaymentSheetContent(
                state = state,
                isDark = isDark,
                palette = palette,
                selectedCategory = selectedCategory,
                dateFormatter = dateFormatter,
                timeFormatter = timeFormatter,
                formattedOriginalTime = formattedOriginalTime,
                zone = zone,
                onCancel = onDismiss,
                onSave = {
                    viewModel.save {
                        WidgetUpdater.updateAll(context)
                        onDismiss()
                    }
                },
                onTypeChange = viewModel::onTypeChange,
                onAmountChange = viewModel::onAmountChange,
                onNoteChange = viewModel::onNoteChange,
                onAddNudge = viewModel::addNudgeAmount,
                onOpenCategoryPicker = {
                    categoryQuery = ""
                    showCategoryPicker = true
                },
                onPickDate = {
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
                onPickTime = {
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
                onToggleOneOff = viewModel::setOneOff,
                onSetToNow = { viewModel.setUseCurrentDateTime(true) },
                onUseOriginal = { viewModel.setUseCurrentDateTime(false) },
                onRequestDelete = { showDeleteConfirmDialog = true },
            )
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = "Delete payment?",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.text,
                )
            },
            text = {
                Text(
                    text = "This action cannot be undone.",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                    ),
                    color = palette.muted,
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = palette.muted)
                }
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
                    Text(
                        text = "Delete",
                        color = palette.destructive,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun EditPaymentSheetContent(
    state: AddEditUiState,
    isDark: Boolean,
    palette: EditSheetPalette,
    selectedCategory: CategoryEntity?,
    dateFormatter: DateTimeFormatter,
    timeFormatter: DateTimeFormatter,
    formattedOriginalTime: String?,
    zone: ZoneId,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onAmountChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onAddNudge: (Long) -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onToggleOneOff: (Boolean) -> Unit,
    onSetToNow: () -> Unit,
    onUseOriginal: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1. Header Bar: Cancel | Edit payment | Save
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Cancel",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = palette.muted,
                )
            }

            Text(
                text = if (state.editingId == null) "New payment" else "Edit payment",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.text,
                modifier = Modifier.align(Alignment.Center),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = state.isValid, onClick = onSave)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Save",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (state.isValid) palette.mint else palette.mint.copy(alpha = 0.35f),
                )
            }
        }

        // 2. Centered Segmented Pill: Expense | Income
        Surface(
            shape = CircleShape,
            color = palette.segmentTrack,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier.width(216.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    TransactionType.EXPENSE to "Expense",
                    TransactionType.INCOME to "Income",
                ).forEach { (type, label) ->
                    val selected = state.type == type
                    Surface(
                        shape = CircleShape,
                        color = if (selected) palette.segmentSelected else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .clickable { onTypeChange(type) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = if (selected) palette.text else palette.muted,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // 3. Giant Centered Hero Amount + Clear ("×") Circle
        val symbol = currencySymbol(state.homeCurrency)
        val displayAmount = if (state.amountText.isEmpty()) "0" else state.amountText
        val amountFontSize = when {
            displayAmount.length <= 6 -> 48.sp
            displayAmount.length <= 8 -> 40.sp
            else -> 32.sp
        }
        val symbolFontSize = when {
            displayAmount.length <= 6 -> 22.sp
            displayAmount.length <= 8 -> 19.sp
            else -> 16.sp
        }
        val amountTextStyle = TextStyle(
            fontFamily = InterFontFamily,
            fontSize = amountFontSize,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = FEATURE_TABULAR_FIGURES,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(40.dp))

            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = symbol,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = symbolFontSize,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = palette.muted,
                    modifier = Modifier.padding(top = 6.dp, end = 4.dp),
                )

                // Mirror Text sizes the container accurately to the exact amount width
                // so small & large amounts never collapse or clip inside BasicTextField.
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 28.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = displayAmount,
                        style = amountTextStyle,
                        color = Color.Transparent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                    if (state.amountText.isEmpty()) {
                        Text(
                            text = "0",
                            style = amountTextStyle,
                            color = palette.tertiary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    BasicTextField(
                        value = state.amountText,
                        onValueChange = onAmountChange,
                        textStyle = amountTextStyle.copy(color = palette.text),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        cursorBrush = SolidColor(palette.mint),
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(
                        if (state.amountText.isNotEmpty()) {
                            Modifier.clickable { onAmountChange("") }
                        } else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (state.amountText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.clearCircle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear amount",
                            tint = palette.muted,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 4. Centered Merchant or Note Input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.note.isEmpty()) {
                Text(
                    text = "Merchant or note",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = palette.muted,
                    textAlign = TextAlign.Center,
                )
            }
            BasicTextField(
                value = state.note,
                onValueChange = onNoteChange,
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.text,
                    textAlign = TextAlign.Center,
                ),
                singleLine = true,
                cursorBrush = SolidColor(palette.mint),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(14.dp))

        // 5. 4 Quick-Add Amount Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(100L, 500L, 1000L, 2000L).forEach { nudge ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .clickable { onAddNudge(nudge) },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.pillBg,
                        border = BorderStroke(0.75.dp, palette.pillBorder),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${Money.formatMinorWhole(nudge * 100L, state.homeCurrency)}",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = palette.text,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // 6. Grouped Details Bento Card (Category, Date, Time, One-off expense)
        val categoryColor = if (selectedCategory != null) {
            CategoryColors.tileColor(selectedCategory.id, selectedCategory.icon, selectedCategory.name)
        } else {
            palette.muted
        }
        val categoryLabel = selectedCategory?.name
            ?: if (state.type == TransactionType.EXPENSE) "Miscellaneous" else "Income"

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardBg,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Category
                GroupedSheetNavigationRow(
                    label = "Category",
                    palette = palette,
                    onClick = onOpenCategoryPicker,
                    trailingContent = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(categoryColor),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = categoryLabel,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = palette.hairline,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                // Row 2: Date
                GroupedSheetNavigationRow(
                    label = "Date",
                    palette = palette,
                    onClick = onPickDate,
                    trailingContent = {
                        Text(
                            text = state.selectedDateTime.format(dateFormatter),
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            ),
                            color = palette.muted,
                        )
                    },
                )

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = palette.hairline,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                // Row 3: Time
                GroupedSheetNavigationRow(
                    label = "Time",
                    palette = palette,
                    onClick = onPickTime,
                    trailingContent = {
                        Text(
                            text = state.selectedDateTime.format(timeFormatter),
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            ),
                            color = palette.muted,
                        )
                    },
                )

                // Row 4: One-off Expense Toggle (Expense only)
                if (state.type == TransactionType.EXPENSE) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = palette.hairline,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleOneOff(!state.isOneOff) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "One-off expense",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                color = palette.text,
                            )
                            Text(
                                text = "Excluded from budget gauge & pace",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                ),
                                color = palette.muted,
                            )
                        }

                        Switch(
                            checked = state.isOneOff,
                            onCheckedChange = onToggleOneOff,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isDark) Color(0xFF0B0B0D) else Color.White,
                                checkedTrackColor = palette.mint,
                                uncheckedThumbColor = palette.text,
                                uncheckedTrackColor = palette.switchTrackOff,
                                uncheckedBorderColor = palette.cardBorder,
                            ),
                        )
                    }
                }
            }
        }

        // 7. Quick Timestamp Row ("⚡ Set to now" & "↻ Use original (5:03 PM)")
        if (state.editingId != null) {
            val isOriginalActive = !state.useCurrentDateTime &&
                state.originalTimestamp == state.selectedDateTime.atZone(zone).toInstant().toEpochMilli()

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSetToNow)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = palette.mint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Set to now",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.mint,
                    )
                }

                if (formattedOriginalTime != null) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onUseOriginal)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = if (isOriginalActive) palette.text else palette.muted,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Use original ($formattedOriginalTime)",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = if (isOriginalActive) FontWeight.Medium else FontWeight.Normal,
                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                            ),
                            color = if (isOriginalActive) palette.text else palette.muted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 8. Centered Destructive Text Action ("🗑 Delete payment")
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRequestDelete)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = palette.destructive,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Delete payment",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.destructive,
                )
            }
        }
    }
}

@Composable
private fun GroupedSheetNavigationRow(
    label: String,
    palette: EditSheetPalette,
    onClick: () -> Unit,
    trailingContent: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = palette.text,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            trailingContent()
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.tertiary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun CategoryPickerSheetContent(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    query: String,
    onQueryChange: (String) -> Unit,
    palette: EditSheetPalette,
    onBack: () -> Unit,
    onSelect: (CategoryEntity) -> Unit,
) {
    val filteredCategories = remember(categories, query) {
        val sorted = categories.sortedBy { it.name.lowercase(Locale.ENGLISH) }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) sorted
        else sorted.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        // 1. Header: < Back | Category
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = palette.muted,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Back",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = palette.muted,
                )
            }

            Text(
                text = "Category",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.text,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // 2. Search Bar
        Surface(
            shape = CircleShape,
            color = palette.cardBg,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(18.dp),
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = palette.muted,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.text,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(palette.mint),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3. Grouped Category List Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardBg,
            border = BorderStroke(0.75.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (filteredCategories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching categories",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                        ),
                        color = palette.muted,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    filteredCategories.forEachIndexed { idx, category ->
                        val isSelected = selectedCategoryId == category.id
                        val catColor = CategoryColors.tileColor(category.id, category.icon, category.name)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { onSelect(category) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) catColor.copy(alpha = 0.22f)
                                        else palette.iconWell,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                CategoryIcon(
                                    categoryId = category.id,
                                    iconKey = category.icon,
                                    tint = if (isSelected) catColor else palette.muted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Text(
                                text = category.name,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = palette.mint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (idx < filteredCategories.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = palette.hairline,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun currencySymbol(currencyCode: String): String =
    runCatching { Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE) }
        .getOrDefault(currencyCode)
