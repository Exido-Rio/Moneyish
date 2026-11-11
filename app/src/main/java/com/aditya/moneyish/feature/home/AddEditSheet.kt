package com.aditya.moneyish.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

/**
 * Manual add/edit expense or income (Phase 1). v1 always records the home
 * currency; fxRate/currency editing arrives with travel mode (Phase 7).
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

    LaunchedEffect(editId) {
        if (editId == null) viewModel.startNew(TransactionType.EXPENSE) else viewModel.startEdit(editId)
    }

    val categories by remember(state.type) {
        viewModel.categoriesFor(state.type)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (state.editingId == null) "Add transaction" else "Edit transaction",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.type == TransactionType.EXPENSE,
                    onClick = { viewModel.onTypeChange(TransactionType.EXPENSE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Expense") }
                SegmentedButton(
                    selected = state.type == TransactionType.INCOME,
                    onClick = { viewModel.onTypeChange(TransactionType.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Income") }
            }

            OutlinedTextField(
                value = state.amountText,
                onValueChange = viewModel::onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount") },
                prefix = { Text(text = currencySymbol(state.homeCurrency), color = colors.textSecondary) },
                singleLine = true,
                isError = state.amountText.isNotEmpty() && state.amountMinor == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = state.categoryId == category.id,
                        onClick = { viewModel.onCategoryChange(category.id) },
                        label = {
                            Row(
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                com.aditya.moneyish.core.design.components.CategoryIcon(
                                    categoryId = category.id,
                                    iconKey = category.icon,
                                    tint = if (state.categoryId == category.id) {
                                        colors.onCtaCream
                                    } else {
                                        colors.accent
                                    },
                                    modifier = Modifier.height(16.dp),
                                )
                                Text(category.name)
                            }
                        },
                    )
                }
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (optional)") },
                singleLine = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(
                    text = state.date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Money.DISPLAY_LOCALE)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                TextButton(onClick = { showDatePicker = true }) { Text("Change date") }
            }
            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text("OK") }
                    },
                ) {
                    val pickerState = rememberDatePickerState(
                        initialSelectedDateMillis = Periods.toMillis(state.date),
                    )
                    LaunchedEffect(pickerState.selectedDateMillis) {
                        pickerState.selectedDateMillis?.let { millis ->
                            // DatePicker reports UTC millis; take the calendar date as-is.
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC")).toLocalDate()
                            viewModel.onDateChange(date)
                        }
                    }
                    DatePicker(state = pickerState)
                }
            }

            Button(
                onClick = { viewModel.save(onSaved = onDismiss) },
                enabled = state.isValid,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                ),
            ) { Text(if (state.editingId == null) "Save" else "Update") }

            if (state.editingId != null) {
                HorizontalDivider()
                TextButton(
                    onClick = { viewModel.delete(onDeleted = onDismiss) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete", color = colors.spend)
                }
            }
        }
    }
}

private fun currencySymbol(currencyCode: String): String =
    runCatching { Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE) }
        .getOrDefault(currencyCode)
