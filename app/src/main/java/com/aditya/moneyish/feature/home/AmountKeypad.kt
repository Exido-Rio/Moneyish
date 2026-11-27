package com.aditya.moneyish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.CategoryIcons
import com.aditya.moneyish.core.design.components.LiquidAuroraBackdrop
import com.aditya.moneyish.core.design.components.ProvideAuroraBackdrop
import com.aditya.moneyish.core.design.components.consumePointerPasses
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidBackdropSource
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.liquidGlassSheetContainerColor
import com.aditya.moneyish.core.design.components.rememberLiquidBackdropSourceState
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.lerp
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon

private val KeycapsDateFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

/**
 * Add-transaction screen, styled on the reference:
 * - green "INCOME THIS MONTH" band on top (wavy bottom edge)
 * - flickable amount card ("↑ Income" / big amount / "↓ Spend · ₹X left") with spring physics
 * - message chips with direction arrows + "+ Note" to create custom notes
 * - "Choose a category" row which shows the picked category once chosen
 * - "‹ Today ›" date stepper pill
 * - borderless keypad (flick the card = save; tap a total = switch)
 * - gold "SPENT THIS MONTH" band at the bottom (wavy top edge)
 */
@Composable
fun AmountKeypad(
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit = {},
    prefillNote: String? = null,
    viewModel: AddEditViewModel = org.koin.androidx.compose.koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(prefillNote) {
        if (!prefillNote.isNullOrBlank()) {
            viewModel.onNoteChange(prefillNote)
        }
    }

    val categories by remember(state.type) { viewModel.categoriesFor(state.type) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val messages by remember(state.type) { viewModel.messagesFor(state.type) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val monthIncome by viewModel.monthIncomeMinor.collectAsStateWithLifecycle()
    val monthExpense by viewModel.monthExpenseMinor.collectAsStateWithLifecycle()
    val monthBudget by viewModel.monthBudgetMinor.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxDragPx = with(density) { 160.dp.toPx() }
    val saveThresholdPx = with(density) { 70.dp.toPx() }

    val isExpense = state.type == TransactionType.EXPENSE
    val accent by animateColorAsState(
        targetValue = if (isExpense) colors.spend else colors.income,
        animationSpec = tween(220),
        label = "accent",
    )

    val dragOffset = remember { Animatable(0f) }
    var saving by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var customNoteInput by remember { mutableStateOf("") }
    val exitTranslate = remember { Animatable(0f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var burstSeed by remember { mutableStateOf(0) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    // Dynamic elastic spring for tactile drag release
    val returnSpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)

    LaunchedEffect(Unit) { viewModel.startNew(TransactionType.EXPENSE) }
    LaunchedEffect(state.amountText, state.categoryId, state.note) {
        val amountOk = state.amountText.isNotEmpty() &&
            (Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L) > 0L
        if (amountOk) hint = null
    }
    BackHandler(onBack = onDismiss)

    fun fireConfetti(income: Boolean) {
        burstSeed++
    }

    fun commit(saveType: TransactionType) {
        if (saving) return
        val amountOk = state.amountText.isNotEmpty() &&
            (Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L) > 0L
        if (!amountOk) {
            hint = "Type an amount first — then flick to save"
            scope.launch { dragOffset.animateTo(0f, returnSpring) }
            return
        }
        saving = true
        val direction = if (saveType == TransactionType.INCOME) -1f else 1f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        fireConfetti(saveType == TransactionType.INCOME)
        scope.launch {
            launch { exitTranslate.animateTo(direction * 1800f, tween(260, easing = FastOutSlowInEasing)) }
            viewModel.save(overrideType = saveType) { savedId ->
                onSaved(savedId)
                onDismiss()
            }
        }
    }

    val isGlass = LocalLiquidGlassEnabled.current
    val keypadBackdropState = rememberLiquidBackdropSourceState()

    ProvideAuroraBackdrop(keypadBackdropState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .consumePointerPasses(),
        ) {
            if (isGlass) {
                LiquidAuroraBackdrop(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidBackdropSource(keypadBackdropState),
                )
            }
            Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ── Top band: INCOME THIS MONTH (wavy bottom edge) ──
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(colors.income.copy(alpha = 0.13f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ClosePill(onClick = onDismiss)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "INCOME THIS MONTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.income,
                        )
                        Text(
                            text = Money.formatMinorCompact(monthIncome, state.homeCurrency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.income,
                        )
                    }
                    Spacer(Modifier.width(40.dp))
                }
                WavyEdge(
                    color = colors.income.copy(alpha = 0.13f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            // Reactive stretch when pulling up toward income
                            translationY = (-dragOffset.value * 0.10f).coerceAtLeast(0f)
                        },
                    waveAtTop = false,
                )
            }

            // Drag physics progress calculations
            val currentDrag = dragOffset.value
            val pull = (currentDrag / maxDragPx).coerceIn(-1.2f, 1.2f)
            val progress = (abs(currentDrag) / saveThresholdPx).coerceIn(0f, 1.5f)
            val isPullUp = currentDrag < 0f
            val isPullDown = currentDrag > 0f

            val cardBorder = when {
                isPullUp && progress > 0.08f -> BorderStroke(
                    width = (1f + 1.5f * progress.coerceAtMost(1f)).dp,
                    color = colors.income.copy(alpha = (0.35f + 0.65f * progress.coerceAtMost(1f))),
                )
                isPullDown && progress > 0.08f -> BorderStroke(
                    width = (1f + 1.5f * progress.coerceAtMost(1f)).dp,
                    color = colors.spend.copy(alpha = (0.35f + 0.65f * progress.coerceAtMost(1f))),
                )
                else -> BorderStroke(1.dp, colors.surfaceHigh)
            }

            val cardBg = when {
                isPullUp -> lerp(colors.surface, colors.income.copy(alpha = 0.18f), progress.coerceAtMost(1f))
                isPullDown -> lerp(colors.surface, colors.spend.copy(alpha = 0.18f), progress.coerceAtMost(1f))
                else -> colors.surface
            }

            // ── Flickable amount card ──
            val amountCardShape = MaterialTheme.shapes.medium
            Surface(
                shape = amountCardShape,
                color = if (isGlass) {
                    when {
                        isPullUp -> lerp(Color.Transparent, colors.income.copy(alpha = 0.22f), progress.coerceAtMost(1f))
                        isPullDown -> lerp(Color.Transparent, colors.spend.copy(alpha = 0.22f), progress.coerceAtMost(1f))
                        else -> Color.Transparent
                    }
                } else {
                    cardBg
                },
                border = if (isGlass && progress <= 0.08f) null else cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .graphicsLayer {
                        translationY = currentDrag * 0.45f + exitTranslate.value
                        // 3D perspective tilt
                        rotationX = -pull * 12f
                        val scale = 1f - 0.04f * abs(pull).coerceAtMost(1f)
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(if (isGlass) Modifier.liquidGlass(amountCardShape, borderWidth = 1.dp) else Modifier)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                scope.launch {
                                    val old = dragOffset.value
                                    val new = (old + amount).coerceIn(-maxDragPx, maxDragPx)
                                    dragOffset.snapTo(new)
                                    val crossed = abs(new) >= saveThresholdPx
                                    if (crossed && !thresholdCrossed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (!crossed && thresholdCrossed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    thresholdCrossed = crossed
                                }
                            },
                            onDragEnd = {
                                val dy = dragOffset.value
                                thresholdCrossed = false
                                when {
                                    dy < -saveThresholdPx -> commit(TransactionType.INCOME)
                                    dy > saveThresholdPx -> commit(TransactionType.EXPENSE)
                                    else -> scope.launch { dragOffset.animateTo(0f, returnSpring) }
                                }
                            },
                        )
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val incomeScale = if (isPullUp) 1f + 0.16f * progress.coerceAtMost(1f) else 1f
                    Text(
                        text = "↑ Income",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPullUp) colors.income else (if (isExpense) colors.textTertiary else colors.income),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = incomeScale
                                scaleY = incomeScale
                            }
                            .clickable { viewModel.onTypeChange(TransactionType.INCOME) }
                            .padding(4.dp),
                    )

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = currencySymbol(state.homeCurrency) + " ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (state.amountText.isEmpty()) colors.textTertiary else accent,
                        )
                        Text(
                            text = formatKeypadAmount(state.amountText),
                            style = MaterialTheme.typography.displayLarge,
                            color = if (state.amountText.isEmpty()) colors.textTertiary else colors.textPrimary,
                        )
                    }

                    val categoryName = state.categoryId?.let { id -> categories.firstOrNull { it.id == id }?.name }
                    val cardLabel = when {
                        state.note.isNotBlank() -> state.note
                        categoryName != null -> categoryName
                        else -> "Pick a category"
                    }
                    Text(
                        text = cardLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (cardLabel == "Pick a category") colors.textTertiary else colors.textPrimary,
                    )

                    val spendCaption = if (monthBudget != null) {
                        Money.formatMinorCompact((monthBudget ?: 0L) - monthExpense, state.homeCurrency) + " left this month"
                    } else {
                        Money.formatMinorCompact(monthExpense, state.homeCurrency) + " spent this month"
                    }
                    val spendScale = if (isPullDown) 1f + 0.16f * progress.coerceAtMost(1f) else 1f
                    Text(
                        text = "↓ Spend · $spendCaption",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPullDown) colors.spend else (if (isExpense) colors.spend else colors.textTertiary),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = spendScale
                                scaleY = spendScale
                            }
                            .clickable { viewModel.onTypeChange(TransactionType.EXPENSE) }
                            .padding(4.dp),
                    )
                }
            }

            // ── Row 1: Quick Message chips (e.g. ↓ Wifi, ↓ Masala, ↓ Pasta) ──
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // + Note chip to enter a custom note/message
                item {
                    Surface(
                        shape = CircleShape,
                        color = glassSurfaceColor(colors.surfaceHigh),
                        modifier = Modifier
                            .height(34.dp)
                            .liquidGlass(CircleShape, borderWidth = 0.75.dp)
                            .clickable { showAddNoteDialog = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text("+", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Text("Note", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                    }
                }

                items(messages.size) { index ->
                    val item = messages[index]
                    val selected = state.note.equals(item.message, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectMessage(item) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.onCtaCream,
                                        modifier = Modifier.height(14.dp),
                                    )
                                } else {
                                    Text(
                                        text = if (state.type == TransactionType.INCOME) "↑" else "↓",
                                        color = accent,
                                    )
                                }
                                Text(item.message)
                            }
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surface,
                            selectedContainerColor = accent,
                            selectedLabelColor = colors.onCtaCream,
                            labelColor = colors.textSecondary,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Row 2: "Choose a category" row (shows picked category when selected) ──
            val selectedCategory = categories.firstOrNull { it.id == state.categoryId }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = glassSurfaceColor(colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .liquidGlass(MaterialTheme.shapes.small, borderWidth = 0.75.dp)
                    .clickable { showPicker = true },
            ) {
                if (selectedCategory == null) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(shape = CircleShape, color = colors.surfaceHigh, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Choose a category", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Or pick a name above and we fill it in",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                        Text("Choose ›", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                } else {
                    val tileBg = CategoryColors.tileColor(selectedCategory.id, selectedCategory.icon)
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tileBg,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CategoryIcon(
                                    categoryId = selectedCategory.id,
                                    iconKey = selectedCategory.icon,
                                    tint = CategoryColors.TileIconDark,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = selectedCategory.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                        Text("Change ›", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ── Date stepper pill ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                val label = when {
                    state.date == LocalDate.now() -> "Today"
                    else -> state.date.format(KeycapsDateFormat)
                }
                Surface(
                    shape = CircleShape,
                    color = glassSurfaceColor(colors.surface),
                    modifier = Modifier.liquidGlass(CircleShape, borderWidth = 0.75.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        TextButton(
                            onClick = { viewModel.onDateChange(state.date.minusDays(1)) },
                            enabled = !saving,
                        ) { Text("‹", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary) }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        TextButton(
                            onClick = { viewModel.onDateChange(state.date.plusDays(1)) },
                            enabled = !saving && state.date < LocalDate.now(),
                        ) { Text("›", style = MaterialTheme.typography.titleMedium, color = colors.textTertiary) }
                    }
                }
            }

            if (hint != null) {
                Text(
                    text = hint ?: "",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.spend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.weight(1f))

            // ── Borderless keypad ──
            val fractionDigits = Money.defaultFractionDigits(state.homeCurrency)
            Keypad(
                enabled = !saving,
                onDigit = { d -> viewModel.onAmountChange(state.amountText + d) },
                onDot = {
                    if (fractionDigits > 0 && !state.amountText.contains('.')) {
                        viewModel.onAmountChange(if (state.amountText.isEmpty()) "0." else state.amountText + ".")
                    }
                },
                onBackspace = { viewModel.onAmountChange(state.amountText.dropLast(1)) },
            )

            Text(
                text = "Flick the card up or down to save, or tap a total",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                textAlign = TextAlign.Center,
            )

            // ── Bottom band: SPENT THIS MONTH (wavy top edge) ──
            Box(Modifier.fillMaxWidth()) {
                WavyEdge(
                    color = colors.travel.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .align(Alignment.TopCenter),
                    waveAtTop = true,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.travel.copy(alpha = 0.16f))
                        .padding(top = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = Money.formatMinorCompact(monthExpense, state.homeCurrency),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "SPENT THIS MONTH",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.travel,
                    )
                }
            }
        }

        // Celebration particle firework burst on save.
        if (burstSeed > 0) {
            FireworkBurst(
                seed = burstSeed,
                baseColor = accent,
                altColor = colors.ctaCream,
                originFractionY = 0.35f,
            )
        }
        }
    }

    if (showPicker) {
        CategoryPickerSheet(
            viewModel = viewModel,
            initialType = state.type,
            onDismiss = { showPicker = false },
            onPicked = { id ->
                showPicker = false
                viewModel.onCategoryChange(id)
            },
        )
    }

    if (showAddNoteDialog) {
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("New message / note", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customNoteInput,
                    onValueChange = { customNoteInput = it.take(40) },
                    placeholder = { Text("e.g. Pasta, Dinner, Wifi…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customNoteInput.isNotBlank()) {
                            viewModel.addCustomMessage(customNoteInput)
                            customNoteInput = ""
                            showAddNoteDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface,
        )
    }
}

/** Filled sine-wave strip: colored area flows INTO the band from the top (waveAtTop) or bottom. */
@Composable
private fun WavyEdge(color: Color, modifier: Modifier = Modifier, waveAtTop: Boolean) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            val mid = if (waveAtTop) h else 0f
            moveTo(0f, mid)
            val waves = 5
            val amp = h * 0.55f
            var x = 0f
            val step = w / (waves * 2)
            for (i in 0 until waves * 2) {
                val cx = x + step / 2
                val nextX = x + step
                val nextY = if (i % 2 == 0) mid - amp else mid + amp
                quadraticBezierTo(cx, nextY, nextX, mid)
                x = nextX
            }
            // close toward the band body
            if (waveAtTop) {
                lineTo(w, 0f)
                lineTo(0f, 0f)
            } else {
                lineTo(w, h)
                lineTo(0f, h)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun ClosePill(onClick: () -> Unit) {
    val colors = MoneyishTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.surfaceHigh,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onClick),
            )
        }
    }
}

@Composable
private fun Keypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onDot: () -> Unit,
    onBackspace: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "⌫"),
        ).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clickable(enabled = enabled) {
                                when (key) {
                                    "." -> onDot()
                                    "⌫" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") {
                            Icon(
                                imageVector = Icons.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        } else {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class BurstParticle(
    val direction: Offset,
    val speed: Float,
    val radius: Float,
    val color: Color,
)

/**
 * One-shot particle burst ("firework"): 30 dots radiate from the amount
 * card, decelerate under gravity and fade over 750ms. Pure Canvas.
 */
@Composable
private fun FireworkBurst(
    seed: Int,
    baseColor: Color,
    altColor: Color,
    originFractionY: Float = 0.30f,
) {
    val progress = remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) {
        progress.animateTo(1f, animationSpec = tween(750))
    }
    val particles = remember(seed) {
        List(30) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            BurstParticle(
                direction = Offset(cos(angle), sin(angle)),
                speed = 0.55f + Random.nextFloat() * 0.45f,
                radius = 2.5f + Random.nextFloat() * 3.5f,
                color = if (Random.nextBoolean()) baseColor else altColor,
            )
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * originFractionY)
        val maxRadius = size.minDimension * 0.42f
        val gravity = Offset(0f, 0.35f) * maxRadius
        particles.forEach { p ->
            val displacement = p.direction * p.speed * t * maxRadius + gravity * (t * t)
            drawCircle(
                color = p.color.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = p.radius * (1f - 0.4f * t),
                center = origin + displacement,
            )
        }
    }
}

/** Indian-grouping live format of keypad input ("1234567.5" → "12,34,567.5"). */
private fun formatKeypadAmount(raw: String): String {
    if (raw.isEmpty()) return "0"
    val parts = raw.split(".")
    val intPart = parts[0].toLongOrNull() ?: return raw
    val grouped = NumberFormat.getIntegerInstance(Money.DISPLAY_LOCALE).format(intPart)
    return if (parts.size > 1) "$grouped.${parts[1]}" else grouped
}

private fun currencySymbol(currencyCode: String): String =
    runCatching { java.util.Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE) }
        .getOrDefault(currencyCode)

/**
 * Full "Pick a category" sheet: Spent section (4-column icon tiles),
 * Earned section, and a "+ New category" tile that opens the creator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerSheet(
    viewModel: AddEditViewModel,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onPicked: (Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var showNew by remember { mutableStateOf(false) }

    val expenses by viewModel.categoriesFor(TransactionType.EXPENSE)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomes by viewModel.categoriesFor(TransactionType.INCOME)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pick a category", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                ClosePill(onClick = onDismiss)
            }

            Text("Spent", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)

            // 4-column balanced grid for Spent
            expenses.chunked(4).forEach { rowList ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowList.forEach { category ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CategoryTile(
                                name = category.name,
                                categoryId = category.id,
                                iconKey = category.icon,
                                onClick = { onPicked(category.id) },
                            )
                        }
                    }
                    repeat(4 - rowList.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            Text("Earned", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)

            // 4-column balanced row for Earned
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                incomes.forEach { category ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CategoryTile(
                            name = category.name,
                            categoryId = category.id,
                            iconKey = category.icon,
                            onClick = { onPicked(category.id) },
                        )
                    }
                }
                // + New category tile
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { showNew = true },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, colors.income),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", style = MaterialTheme.typography.headlineMedium, color = colors.income)
                            }
                        }
                        Text(
                            "New category",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.income,
                            maxLines = 1,
                        )
                    }
                }
                val remaining = 4 - (incomes.size + 1).coerceAtMost(4)
                repeat(remaining.coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }

            Text(
                "Tip: pick a name first and this fills itself in.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showNew) {
        NewCategorySheet(
            viewModel = viewModel,
            initialType = initialType,
            onDismiss = { showNew = false },
            onCreated = { newId ->
                showNew = false
                onPicked(newId)
            },
        )
    }
}

/** Icon tile in the picker: pastel rounded square + centered name below. */
@Composable
private fun CategoryTile(
    name: String,
    categoryId: Long,
    iconKey: String?,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val tileBg = CategoryColors.tileColor(categoryId, iconKey)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tileBg,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CategoryIcon(
                    categoryId = categoryId,
                    iconKey = iconKey,
                    tint = CategoryColors.TileIconDark,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * New-category creator sheet:
 * - Expense/Income segmented toggle
 * - 21 outline icons (3 rows of 7)
 * - Big preview tile with chosen color & edit badge
 * - Category name text field with "The icon appears as you type" subtitle
 * - Color picker arc / horizontal row (Lime, Green, Teal, Blue, Purple)
 * - "Add category" CTA button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCategorySheet(
    viewModel: AddEditViewModel,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onCreated: (Long) -> Unit,
) {
    val colors = MoneyishTheme.colors
    var type by remember { mutableStateOf(initialType) }
    var iconKey by remember { mutableStateOf(CategoryIcons.CHOICES.first().first) }
    var name by remember { mutableStateOf("") }
    var duplicate by remember { mutableStateOf(false) }

    val colorOptions = remember {
        listOf(
            "Lime" to Color(0xFFBEF264),
            "Green" to Color(0xFF86EFAC),
            "Teal" to Color(0xFF2DD4BF),
            "Blue" to Color(0xFF60A5FA),
            "Purple" to Color(0xFFA78BFA),
        )
    }
    var selectedColorIndex by remember { mutableStateOf(2) } // default Teal
    val selectedColor = colorOptions[selectedColorIndex].second
    val selectedColorName = colorOptions[selectedColorIndex].first

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = liquidGlassSheetContainerColor(colors.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(40.dp))
                Text(
                    "NEW CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                ClosePill(onClick = onDismiss)
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == TransactionType.EXPENSE,
                    onClick = { type = TransactionType.EXPENSE },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Expense") }
                SegmentedButton(
                    selected = type == TransactionType.INCOME,
                    onClick = { type = TransactionType.INCOME },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Income") }
            }

            // 21-icon grid: 3 rows of 7 icons evenly spaced
            CategoryIcons.CHOICES.chunked(7).forEach { rowChoices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    rowChoices.forEach { (key, vector) ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    if (selected) colors.surfaceHigh else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(1.5.dp, colors.textPrimary, RoundedCornerShape(10.dp))
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = vector,
                                contentDescription = key,
                                tint = if (selected) colors.textPrimary else colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Preview tile with edit pencil badge
            Box(
                modifier = Modifier.padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = selectedColor,
                    modifier = Modifier.size(100.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CategoryIcon(
                            categoryId = 0L,
                            iconKey = iconKey,
                            tint = CategoryColors.TileIconDark,
                            modifier = Modifier.size(46.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.ctaCream,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.TopEnd),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.onCtaCream,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            // Name field
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(24)
                        duplicate = false
                    },
                    label = { Text("Category name") },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = if (duplicate) {
                        { Text("That category already exists", color = colors.spend) }
                    } else {
                        { Text("The icon appears as you type", color = colors.textTertiary) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Color picker
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    colorOptions.forEachIndexed { index, (_, colorVal) ->
                        val selected = index == selectedColorIndex
                        Box(
                            modifier = Modifier
                                .size(if (selected) 38.dp else 28.dp)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(if (selected) 4.dp else 0.dp)
                                .background(colorVal, CircleShape)
                                .clickable { selectedColorIndex = index },
                        )
                    }
                }
                Text(
                    text = selectedColorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }

            Button(
                onClick = {
                    val combinedIconKey = "$iconKey:${selectedColorName.lowercase()}"
                    viewModel.addUserCategory(name, type, combinedIconKey) { newId ->
                        if (newId == null) {
                            duplicate = true
                        } else {
                            onCreated(newId)
                        }
                    }
                },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = colors.ctaCream,
                    contentColor = colors.onCtaCream,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("Add category") }
        }
    }
}
