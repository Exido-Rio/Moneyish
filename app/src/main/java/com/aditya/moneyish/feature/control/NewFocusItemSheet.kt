package com.aditya.moneyish.feature.control

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.feature.insights.SavingsGoal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Modal bottom sheet for creating Goals, Caps, and Quit Streaks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewFocusItemSheet(
    currency: String,
    initialType: String = "GOAL",
    pinnedCount: Int,
    availableCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onCreateGoal: (name: String, targetMinor: Long, paceMinor: Long, targetDate: String, haveMinor: Long, pinToBoard: Boolean) -> Unit,
    onCreateCap: (categoryId: Long, name: String, limitMinor: Long, pinToBoard: Boolean) -> Unit,
    onCreateQuit: (title: String, costMinor: Long, pinToBoard: Boolean) -> Unit,
) {
    val tabs = listOf(
        Triple("GOAL", "Goal", FocusColors.Violet),
        Triple("CAP", "Cap", FocusColors.Amber),
        Triple("QUIT", "Streak", FocusColors.Mint),
    )
    var selectedTab by remember(initialType) {
        mutableIntStateOf(
            when (initialType) {
                "CAP", "CAPS" -> 1
                "QUIT" -> 2
                else -> 0
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(FocusColors.Card),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = FocusColors.Border)
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Header: Cancel (left) · New item (centered)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = FocusColors.Muted,
                    )
                }

                Text(
                    text = "New item",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = FocusColors.Text,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // 3-Segment Pill Selector (Goal | Cap | Streak)
            Surface(
                shape = CircleShape,
                color = FocusColors.Bg,
                border = BorderStroke(0.75.dp, FocusColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tabs.forEachIndexed { index, (_, label, accent) ->
                        val isSelected = selectedTab == index
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent,
                            border = if (isSelected) BorderStroke(0.75.dp, accent.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(CircleShape)
                                .clickable { selectedTab = index },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (isSelected) accent else FocusColors.Muted,
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> NewGoalForm(
                    currency = currency,
                    pinnedCount = pinnedCount,
                    onCreateGoal = onCreateGoal,
                )
                1 -> NewCapForm(
                    currency = currency,
                    pinnedCount = pinnedCount,
                    categories = availableCategories,
                    onCreateCap = onCreateCap,
                )
                else -> NewQuitForm(
                    currency = currency,
                    pinnedCount = pinnedCount,
                    onCreateQuit = onCreateQuit,
                )
            }
        }
    }
}

@Composable
private fun NewGoalForm(
    currency: String,
    pinnedCount: Int,
    onCreateGoal: (String, Long, Long, String, Long, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var targetStr by remember { mutableStateOf("") }
    var savedStr by remember { mutableStateOf("") }
    var selectedMonths by remember { mutableIntStateOf(6) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pinToBoard by remember(pinnedCount) { mutableStateOf(pinnedCount < 3) }

    val targetMinor = (targetStr.toLongOrNull() ?: 0L) * 100L
    val savedMinor = (savedStr.toLongOrNull() ?: 0L) * 100L
    val remainingMinor = maxOf(0L, targetMinor - savedMinor)
    val currSym = remember(currency) { Money.currencySymbol(currency) }
    val monthsSafe = selectedMonths.coerceAtLeast(1)
    val paceMinor = SavingsGoal.calculateMonthlyPaceMinor(remainingMinor, monthsSafe)

    val targetDate = remember(monthsSafe) {
        LocalDate.now().plusMonths(monthsSafe.toLong()).format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
    }
    val pct = if (targetMinor > 0L) ((savedMinor * 100L) / targetMinor).toInt().coerceIn(0, 100) else 0
    val isValid = name.isNotBlank() && targetMinor > 0L

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Live PREVIEW Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "PREVIEW",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = FocusColors.Violet,
                    )
                    Text(
                        text = if (name.isNotBlank()) name else "Goal name",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (name.isNotBlank()) FocusColors.Text else FocusColors.Tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Money.formatMinorWhole(savedMinor, currency),
                            style = focusTabularStyle(14f, FontWeight.Medium),
                            color = FocusColors.Text,
                        )
                        Text(
                            text = " of ${Money.formatMinorWhole(targetMinor, currency)}",
                            style = focusTabularStyle(14f, FontWeight.Normal),
                            color = FocusColors.Muted,
                        )
                    }
                    Text(
                        text = when {
                            targetMinor > 0L && remainingMinor == 0L -> "Goal reached · 100%"
                            paceMinor > 0L -> "≈ ${Money.formatMinorWhole(paceMinor, currency)}/mo · Target $targetDate"
                            else -> "Target $targetDate"
                        },
                        style = focusTabularStyle(12f, FontWeight.Normal),
                        color = if (targetMinor > 0L && remainingMinor == 0L) FocusColors.Violet else FocusColors.Muted,
                    )
                }

                Spacer(Modifier.width(12.dp))

                // 48dp preview ring
                val ringTrack = FocusColors.Track
                val ringAccent = FocusColors.Violet
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "$pct percent preview" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(2.5.dp)) {
                        drawCircle(
                            color = ringTrack,
                            style = Stroke(width = 5.dp.toPx()),
                        )
                        drawArc(
                            color = ringAccent,
                            startAngle = -90f,
                            sweepAngle = (pct / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "$pct%",
                        style = focusTabularStyle(13f, FontWeight.SemiBold),
                        color = FocusColors.Text,
                    )
                }
            }
        }

        // Grouped Form Card: Name / Target / Already saved
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                InlineFormRow(
                    label = "Name",
                    value = name,
                    placeholder = "e.g. Trip fund",
                    onValueChange = { name = it },
                    accentColor = FocusColors.Violet,
                    isNumeric = false,
                )
                HorizontalDivider(thickness = 0.75.dp, color = FocusColors.Hairline)
                InlineFormRow(
                    label = "Target",
                    value = targetStr,
                    placeholder = "30,000",
                    prefix = currSym,
                    onValueChange = { targetStr = it.filter(Char::isDigit).take(9) },
                    accentColor = FocusColors.Violet,
                    isNumeric = true,
                )
                HorizontalDivider(thickness = 0.75.dp, color = FocusColors.Hairline)
                InlineFormRow(
                    label = "Already saved",
                    value = savedStr,
                    placeholder = "0",
                    prefix = currSym,
                    onValueChange = { savedStr = it.filter(Char::isDigit).take(9) },
                    accentColor = FocusColors.Violet,
                    isNumeric = true,
                )
            }
        }

        // COMPLETE IN + Pick a date ›
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "COMPLETE IN",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.3.sp,
                ),
                color = FocusColors.Muted,
            )
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Pick a date",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = FocusColors.Violet,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Pick a target date",
                    tint = FocusColors.Violet,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // 3 Period Cards (3m, 6m, 12m — or custom badge reflected)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf(3, 6, 12).forEach { months ->
                val isSelected = selectedMonths == months
                val mPace = SavingsGoal.calculateMonthlyPaceMinor(remainingMinor, months)
                val byDate = LocalDate.now().plusMonths(months.toLong()).format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) FocusColors.Violet.copy(alpha = 0.14f) else FocusColors.CardElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.25.dp else 0.75.dp,
                        color = if (isSelected) FocusColors.Violet else FocusColors.Border,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedMonths = months },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "$months months",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = if (isSelected) FocusColors.Violet else FocusColors.Muted,
                        )
                        Text(
                            text = Money.formatMinorWhole(mPace, currency),
                            style = focusTabularStyle(16f, FontWeight.SemiBold),
                            color = FocusColors.Text,
                            maxLines = 1,
                        )
                        Text(
                            text = "per month",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                            ),
                            color = FocusColors.Muted,
                        )
                        Text(
                            text = "by $byDate",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                            ),
                            color = if (isSelected) FocusColors.Text else FocusColors.Muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        PinToBoardSwitchCard(
            checked = pinToBoard,
            onCheckedChange = { pinToBoard = it },
            pinnedCount = pinnedCount,
            accentColor = FocusColors.Violet,
        )

        FocusPrimaryPillButton(
            text = "Add goal",
            accentColor = FocusColors.Violet,
            enabled = isValid,
            onClick = {
                onCreateGoal(name.trim(), targetMinor, paceMinor, targetDate, savedMinor, pinToBoard)
            },
        )
    }

    if (showDatePicker) {
        TargetMonthsPickerDialog(
            currentMonths = selectedMonths,
            onConfirm = { months ->
                selectedMonths = months
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun NewCapForm(
    currency: String,
    pinnedCount: Int,
    categories: List<CategoryEntity>,
    onCreateCap: (Long, String, Long, Boolean) -> Unit,
) {
    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull()) }
    var limitStr by remember { mutableStateOf("") }
    var pinToBoard by remember(pinnedCount) { mutableStateOf(pinnedCount < 3) }

    val limitMinor = (limitStr.toLongOrNull() ?: 0L) * 100L
    val currSym = remember(currency) { Money.currencySymbol(currency) }
    val isValid = selectedCategory != null && limitMinor > 0L

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Preview Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "PREVIEW",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = FocusColors.Amber,
                )
                Text(
                    text = "${selectedCategory?.name ?: "Category"} Cap",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = FocusColors.Text,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${Money.formatMinorWhole(0L, currency)} spent of ${Money.formatMinorWhole(limitMinor, currency)} limit",
                        style = focusTabularStyle(13.5f, FontWeight.Normal),
                        color = FocusColors.Muted,
                    )
                    Text(
                        text = "${Money.formatMinorWhole(limitMinor, currency)} left",
                        style = focusTabularStyle(13.5f, FontWeight.Medium),
                        color = FocusColors.Amber,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FocusColors.Track),
                )
            }
        }

        if (categories.isNotEmpty()) {
            Text(
                text = "WHICH CATEGORY",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.3.sp,
                ),
                color = FocusColors.Muted,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory?.id == cat.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = cat }
                            .padding(vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) FocusColors.Amber.copy(alpha = 0.22f) else FocusColors.CardElevated,
                                )
                                .border(
                                    width = if (isSelected) 1.25.dp else 0.75.dp,
                                    color = if (isSelected) FocusColors.Amber else FocusColors.Border,
                                    shape = RoundedCornerShape(16.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CategoryIcon(
                                categoryId = cat.id,
                                tint = if (isSelected) FocusColors.Amber else FocusColors.Muted,
                                iconKey = cat.icon,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = cat.name,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) FocusColors.Text else FocusColors.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            InlineFormRow(
                label = "Monthly limit",
                value = limitStr,
                placeholder = "5,000",
                prefix = currSym,
                onValueChange = { limitStr = it.filter(Char::isDigit).take(9) },
                accentColor = FocusColors.Amber,
                isNumeric = true,
            )
        }

        PinToBoardSwitchCard(
            checked = pinToBoard,
            onCheckedChange = { pinToBoard = it },
            pinnedCount = pinnedCount,
            accentColor = FocusColors.Amber,
        )

        FocusPrimaryPillButton(
            text = "Add cap",
            accentColor = FocusColors.Amber,
            enabled = isValid,
            onClick = {
                val cat = selectedCategory ?: return@FocusPrimaryPillButton
                onCreateCap(cat.id, cat.name, limitMinor, pinToBoard)
            },
        )
    }
}

@Composable
private fun NewQuitForm(
    currency: String,
    pinnedCount: Int,
    onCreateQuit: (String, Long, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var costStr by remember { mutableStateOf("") }
    var pinToBoard by remember(pinnedCount) { mutableStateOf(pinnedCount < 3) }

    val costMinor = (costStr.toLongOrNull() ?: 0L) * 100L
    val isValid = title.isNotBlank() && costMinor > 0L
    val currSym = remember(currency) { Money.currencySymbol(currency) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Preview Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "PREVIEW",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = FocusColors.Mint,
                    )
                    Text(
                        text = if (title.isNotBlank()) title else "Habit to quit",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (title.isNotBlank()) FocusColors.Text else FocusColors.Tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "≈ ${Money.formatMinorWhole(costMinor, currency)}/day cost avoided",
                        style = focusTabularStyle(12.5f, FontWeight.Normal),
                        color = FocusColors.Muted,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FocusColors.Mint.copy(alpha = 0.14f),
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = if (FocusColors.IsDark) Color(0xFF1C3B31) else FocusColors.Mint.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp)
                        .height(50.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "0",
                            style = focusTabularStyle(22f, FontWeight.SemiBold),
                            color = FocusColors.Mint,
                        )
                        Text(
                            text = "days clean",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 10.5.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = FocusColors.Muted,
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                InlineFormRow(
                    label = "Habit",
                    value = title,
                    placeholder = "e.g. Cigarettes",
                    onValueChange = { title = it },
                    accentColor = FocusColors.Mint,
                    isNumeric = false,
                )
                HorizontalDivider(thickness = 0.75.dp, color = FocusColors.Hairline)
                InlineFormRow(
                    label = "Daily cost",
                    value = costStr,
                    placeholder = "100",
                    prefix = currSym,
                    onValueChange = { costStr = it.filter(Char::isDigit).take(7) },
                    accentColor = FocusColors.Mint,
                    isNumeric = true,
                )
            }
        }

        PinToBoardSwitchCard(
            checked = pinToBoard,
            onCheckedChange = { pinToBoard = it },
            pinnedCount = pinnedCount,
            accentColor = FocusColors.Mint,
        )

        FocusPrimaryPillButton(
            text = "Add streak",
            accentColor = FocusColors.Mint,
            enabled = isValid,
            onClick = { onCreateQuit(title.trim(), costMinor, pinToBoard) },
        )
    }
}

@Composable
private fun InlineFormRow(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    isNumeric: Boolean,
    prefix: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
            color = FocusColors.Muted,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (prefix.isNotEmpty() && value.isNotEmpty()) {
                Text(
                    text = prefix,
                    style = focusTabularStyle(15.5f, FontWeight.SemiBold),
                    color = FocusColors.Text,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = if (isNumeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                cursorBrush = SolidColor(accentColor),
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FocusColors.Text,
                    textAlign = TextAlign.End,
                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                ),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty()) {
                            Text(
                                text = if (prefix.isNotEmpty()) "$prefix$placeholder" else placeholder,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    color = FocusColors.Tertiary,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                ),
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
    }
}

@Composable
private fun PinToBoardSwitchCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    pinnedCount: Int,
    accentColor: Color,
) {
    val isFull = pinnedCount >= 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = FocusColors.CardElevated,
            border = BorderStroke(0.75.dp, FocusColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pin to Focus board",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = FocusColors.Text,
                    )
                    Text(
                        text = if (isFull) "Board is full · 3 of 3" else "Will use slot ${pinnedCount + 1} of 3",
                        style = focusTabularStyle(12.5f, FontWeight.Normal),
                        color = FocusColors.Muted,
                    )
                }

                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = FocusColors.OnAccent,
                        checkedTrackColor = accentColor,
                        uncheckedThumbColor = FocusColors.Text,
                        uncheckedTrackColor = FocusColors.Track,
                        uncheckedBorderColor = FocusColors.Border,
                    ),
                )
            }
        }

        if (isFull) {
            Text(
                text = "Turn on to choose which item steps off the board.",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                ),
                color = FocusColors.Tertiary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun FocusPrimaryPillButton(
    text: String,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = FocusColors.OnAccent,
            disabledContainerColor = accentColor.copy(alpha = 0.25f),
            disabledContentColor = FocusColors.OnAccent.copy(alpha = 0.6f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

@Composable
private fun TargetMonthsPickerDialog(
    currentMonths: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var months by remember(currentMonths) { mutableIntStateOf(currentMonths.coerceIn(1, 60)) }
    val previewDate = LocalDate.now().plusMonths(months.toLong()).format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FocusColors.Card,
        title = {
            Text(
                text = "Choose target date",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = FocusColors.Text,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = previewDate,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = FocusColors.Violet,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(FocusColors.CardElevated)
                            .border(0.75.dp, FocusColors.Border, CircleShape)
                            .clickable { months = (months - 1).coerceAtLeast(1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Fewer months", tint = FocusColors.Text)
                    }
                    Text(
                        text = "$months ${if (months == 1) "month" else "months"}",
                        style = focusTabularStyle(15f, FontWeight.Medium),
                        color = FocusColors.Text,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(FocusColors.CardElevated)
                            .border(0.75.dp, FocusColors.Border, CircleShape)
                            .clickable { months = (months + 1).coerceAtMost(60) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "More months", tint = FocusColors.Text)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FocusColors.Muted)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(months) }) {
                Text("Set", color = FocusColors.Violet, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

