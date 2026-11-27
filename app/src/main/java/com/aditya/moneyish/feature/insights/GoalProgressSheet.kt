package com.aditya.moneyish.feature.insights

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Goal Progress Sheet matching Image 2 1:1:
 * - Drag handle & header ("Goals", "₹200 saved of ₹3,500 · ₹1,650 a month")
 * - Goal title ("Cherapunji Gin", "₹200 of ₹3,500")
 * - Custom milestone tracker line with 4 milestone stops & current progress puck
 * - "NEXT STOP · ₹875" card with "₹675 away" and "Add money" CTA button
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
                            text = " saved of ${Money.formatMinorCompact(goal.targetAmountMinor, currency)} · ${Money.formatMinorCompact(goal.monthlyPaceMinor, currency)} a month",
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

            // 3. Milestone Progress Tracker (Matches Image 2)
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
                            text = "Arrive by ${goal.targetDateMonthYear} at ${Money.formatMinorCompact(goal.monthlyPaceMinor, currency)} a month",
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
 * Milestone progress tracker matching Image 2:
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
    onDismiss: () -> Unit,
    onConfirm: (amountMinor: Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var customAmountText by remember { mutableStateOf("") }
    val quickOptions = listOf(100_00L, 250_00L, 500_00L, 1000_00L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = "Add to $goalName",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Quick deposit amount:",
                    fontSize = 13.sp,
                    color = TextMuted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickOptions.forEach { opt ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onConfirm(opt) },
                        ) {
                            Text(
                                text = "+${Money.formatMinorCompact(opt, currency)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LavenderPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Or enter custom amount ($currency):",
                    fontSize = 13.sp,
                    color = TextMuted,
                )

                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { customAmountText = it.filter { c -> c.isDigit() } },
                    placeholder = { Text("500", color = colors.textTertiary) },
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
                    val custom = customAmountText.toLongOrNull()
                    if (custom != null && custom > 0) {
                        onConfirm(custom * 100L)
                    }
                },
            ) {
                Text("Add", color = LavenderPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
    )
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

