package com.aditya.moneyish.feature.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.money.Money

private val SheetBackground: Color @Composable get() = MoneyishTheme.colors.surface
private val CardBackground: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val CardBorder: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val TrackLineColor: Color @Composable get() = MoneyishTheme.colors.surfaceHigh
private val LavenderGlow: Color @Composable get() = MoneyishTheme.colors.accent
private val LavenderPrimary: Color @Composable get() = MoneyishTheme.colors.accent
private val GreenSaved: Color @Composable get() = MoneyishTheme.colors.income
private val TextMuted: Color @Composable get() = MoneyishTheme.colors.textSecondary
private val CreamButtonBg: Color @Composable get() = MoneyishTheme.colors.ctaCream

/**
 * Goal Progress Sheet:
 * - Drag handle & header (title, saved amount, target, monthly pace)
 * - Goal title and current progress
 * - Custom milestone tracker line with 4 milestone stops & current progress puck
 * - "NEXT STOP" card with remaining amount and "Add money" CTA button
 * - "+ Save for something else" button to add more goals
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalProgressSheet(
    goal: SavingsGoal,
    currency: String,
    onDismiss: () -> Unit,
    onAddMoney: (amountMinor: Long) -> Unit,
    onCreateGoal: (name: String, targetMinor: Long, monthlyPaceMinor: Long, targetDate: String) -> Unit,
    allGoals: List<SavingsGoal> = listOf(goal),
    onSelectGoal: (SavingsGoal) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showAddMoneyDialog by remember { mutableStateOf(false) }
    var showCreateGoalDialog by remember { mutableStateOf(false) }
    val livePaceMinor = remember(
        goal.id,
        goal.savedAmountMinor,
        goal.targetAmountMinor,
        goal.monthlyPaceMinor,
        goal.targetDateMonthYear,
    ) { goal.liveMonthlyPaceMinor() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = liquidGlassSheetContainerColor(SheetBackground),
        dragHandle = {
            val colors = MoneyishTheme.colors
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .background(colors.surfaceHigh, CircleShape),
            )
        },
        modifier = modifier,
    ) {
        val colors = MoneyishTheme.colors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            // 1. Header: "Goals" + "₹200 saved of ₹3,500 · ₹1,650 a month"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Goals",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Money.formatMinorCompact(goal.savedAmountMinor, currency),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GreenSaved,
                        )
                        Text(
                            text = if (goal.isGoalReached) {
                                " saved of ${Money.formatMinorCompact(goal.targetAmountMinor, currency)} · Goal reached!"
                            } else {
                                " saved of ${Money.formatMinorCompact(goal.targetAmountMinor, currency)} · ${Money.formatMinorCompact(livePaceMinor, currency)} a month"
                            },
                            fontSize = 13.sp,
                            color = TextMuted,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .background(colors.surfaceHigh, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 2. Goal Title & Progress Numbers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = goal.name,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${Money.formatMinorCompact(goal.savedAmountMinor, currency)} of ${Money.formatMinorCompact(goal.targetAmountMinor, currency)}",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                )
            }

            // 3. Milestone Progress Tracker
            MilestoneTrackerView(
                targetMinor = goal.targetAmountMinor,
                savedMinor = goal.savedAmountMinor,
                milestones = goal.milestones,
                currency = currency,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            )

            Spacer(Modifier.height(16.dp))

            // 4. NEXT STOP Action Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "NEXT STOP · ${Money.formatMinorCompact(goal.nextStopMinor, currency)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LavenderPrimary,
                            letterSpacing = 0.5.sp,
                        )
                        Text(
                            text = "${Money.formatMinorCompact(goal.awayFromNextStopMinor, currency)} away",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (goal.isGoalReached) {
                                "Target reached!"
                            } else {
                                "Arrive by ${goal.targetDateMonthYear} at ${Money.formatMinorCompact(livePaceMinor, currency)} a month"
                            },
                            fontSize = 12.sp,
                            color = TextMuted,
                        )
                    }

                    // "Add money" CTA Button
                    Surface(
                        shape = CircleShape,
                        color = CreamButtonBg,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showAddMoneyDialog = true },
                    ) {
                        Text(
                            text = "Add money",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF131318),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // 5. "+ Save for something else"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showCreateGoalDialog = true }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "+ Save for something else",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }

            // Other goals selector if user has more than 1 goal
            if (allGoals.size > 1) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "OTHER GOALS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                allGoals.filter { it.id != goal.id }.forEach { otherGoal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceHigh)
                            .clickable { onSelectGoal(otherGoal) }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(otherGoal.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${otherGoal.progressPercent}% · ${Money.formatMinorCompact(otherGoal.savedAmountMinor, currency)}", color = TextMuted, fontSize = 12.sp)
                        }
                        Text(Money.formatMinorCompact(otherGoal.targetAmountMinor, currency), color = colors.textPrimary, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(36.dp))
        }
    }

    // Quick Add Money Dialog
    if (showAddMoneyDialog) {
        AddMoneyDialog(
            goalName = goal.name,
            currency = currency,
            savedMinor = goal.savedAmountMinor,
            targetMinor = goal.targetAmountMinor,
            onDismiss = { showAddMoneyDialog = false },
            onConfirm = { amountMinor ->
                showAddMoneyDialog = false
                onAddMoney(amountMinor)
            },
        )
    }

    // Create New Goal Dialog
    if (showCreateGoalDialog) {
        CreateGoalDialog(
            currency = currency,
            onDismiss = { showCreateGoalDialog = false },
            onConfirm = { name, targetMinor, paceMinor, targetDate ->
                showCreateGoalDialog = false
                onCreateGoal(name, targetMinor, paceMinor, targetDate)
            },
        )
    }
}

/**
 * Milestone progress tracker:
 * - A clean horizontal track
 * - Milestone stops along the track at 25%, 50%, 75%, 100%
 * - Current position thumb puck with lavender glow
 * - Labels underneath each milestone
 */
@Composable
private fun MilestoneTrackerView(
    targetMinor: Long,
    savedMinor: Long,
    milestones: List<Long>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val progressFraction = if (targetMinor > 0) {
        (savedMinor.toFloat() / targetMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(modifier = modifier) {
        // Track row with stops and current thumb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            // Background line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(TrackLineColor, CircleShape),
            )

            // Filled active line
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = progressFraction)
                    .height(3.dp)
                    .background(LavenderPrimary, CircleShape),
            )

            // Milestone stop markers (at 25%, 50%, 75%, 100%)
            val stopPercentages = listOf(0.25f, 0.50f, 0.75f, 1.00f)
            stopPercentages.forEachIndexed { index, fraction ->
                val isReached = progressFraction >= fraction
                val isFinal = index == stopPercentages.size - 1

                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = fraction),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (isFinal) {
                        // 100% End goal circle
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(SheetBackground)
                                .border(
                                    width = 2.dp,
                                    color = if (isReached) LavenderPrimary else Color(0xFF555462),
                                    shape = CircleShape,
                                ),
                        )
                    } else {
                        // Intermediate milestone circle
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isReached) LavenderPrimary else SheetBackground)
                                .border(
                                    width = 2.dp,
                                    color = if (isReached) LavenderPrimary else Color(0xFF4C4B59),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }

            // Current progress thumb puck (if not at 0)
            if (progressFraction > 0.01f) {
                Box(
                    modifier = Modifier.fillMaxWidth(fraction = progressFraction),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(LavenderGlow)
                            .border(2.dp, Color.White, CircleShape),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Milestone Labels Row (₹875, ₹1,750, ₹2,625, ₹3,500)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            milestones.forEach { milestoneMinor ->
                Text(
                    text = Money.formatMinorCompact(milestoneMinor, currency),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Dialog to quickly deposit / add funds to a goal. */
@Composable
private fun AddMoneyDialog(
    goalName: String,
    currency: String,
    savedMinor: Long,
    targetMinor: Long,
    onDismiss: () -> Unit,
    onConfirm: (amountMinor: Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var customAmountText by remember { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val currSym = remember(currency) { Money.currencySymbol(currency) }
    val maxDecimals = remember(currency) { Money.defaultFractionDigits(currency) }
    val parsedMinor = remember(customAmountText, currency) { Money.parseToMinor(customAmountText, currency) }
    val canSubmit = parsedMinor != null && parsedMinor > 0L
    val remainingMinor = (targetMinor - savedMinor).coerceAtLeast(0L)
    val quickOptions = listOf(100_00L, 250_00L, 500_00L, 1000_00L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = liquidGlassSheetContainerColor(colors.surface),
            border = BorderStroke(0.75.dp, colors.surfaceHigh),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Add to $goalName",
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (remainingMinor > 0L) {
                                "${Money.formatMinorWhole(remainingMinor, currency)} left to target"
                            } else {
                                "Boost your savings goal"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceHigh)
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

                // Hero rounded input box
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceHigh.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (isFocused || canSubmit) 1.5.dp else 1.dp,
                        color = if (isFocused || canSubmit) LavenderPrimary else colors.surfaceHigh,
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
                            fontFamily = InterFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canSubmit) LavenderPrimary else colors.textSecondary,
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (customAmountText.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontFamily = InterFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = customAmountText,
                                onValueChange = { raw ->
                                    Money.sanitizeAmountInput(raw, currency)?.let { customAmountText = it }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(LavenderPrimary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (maxDecimals > 0) KeyboardType.Decimal else KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { if (parsedMinor != null && parsedMinor > 0L) onConfirm(parsedMinor) },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { isFocused = it.isFocused },
                            )
                        }

                        if (customAmountText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceHigh)
                                    .clickable { customAmountText = "" },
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

                // Quick deposit chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickOptions.forEach { opt ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    val nextMinor = (parsedMinor ?: 0L) + opt
                                    customAmountText = Money.formatDecimal(nextMinor, currency)
                                },
                        ) {
                            Text(
                                text = "+${Money.formatMinorCompact(opt, currency)}",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LavenderPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }

                // Action pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancel",
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Button(
                        enabled = canSubmit,
                        onClick = { if (canSubmit) onConfirm(parsedMinor!!) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CreamButtonBg,
                            contentColor = colors.onCtaCream,
                            disabledContainerColor = colors.surfaceHigh,
                            disabledContentColor = colors.textTertiary,
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (canSubmit) {
                                "Add ${Money.formatMinorCompact(parsedMinor!!, currency)}"
                            } else {
                                "Add"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Dialog to create a new savings goal. */
@Composable
private fun CreateGoalDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, targetMinor: Long, monthlyPaceMinor: Long, targetDate: String) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var paceText by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("Jan 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = "Save for something else",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name (e.g. MacBook, Trip)", color = TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = LavenderPrimary,
                        unfocusedBorderColor = colors.surfaceHigh,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                    label = { Text("Target Amount ($currency)", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = LavenderPrimary,
                        unfocusedBorderColor = colors.surfaceHigh,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = paceText,
                    onValueChange = { paceText = it.filter { c -> c.isDigit() } },
                    label = { Text("Monthly Pace ($currency / month)", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = LavenderPrimary,
                        unfocusedBorderColor = colors.surfaceHigh,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = targetText.toLongOrNull() ?: 0L
                    val pace = paceText.toLongOrNull() ?: (target / 3).coerceAtLeast(100L)
                    if (name.isNotBlank() && target > 0) {
                        onConfirm(name.trim(), target * 100L, pace * 100L, targetDate)
                    }
                },
            ) {
                Text("Save Goal", color = LavenderPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
    )
}

