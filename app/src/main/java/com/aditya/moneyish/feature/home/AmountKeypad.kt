package com.aditya.moneyish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val KeycapsDateFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

/**
 * Add-transaction screen, styled on the reference:
 * - green "INCOME THIS MONTH" band on top (wavy bottom edge)
 * - flickable amount card ("↑ Income" / big amount / "↓ Spend · ₹X left")
 * - category chips with direction arrows + "+ New" to create your own
 * - "‹ Today ›" date stepper pill
 * - borderless keypad (flick the card = save; tap a total = switch)
 * - gold "SPENT THIS MONTH" band at the bottom (wavy top edge)
 */
@Composable
fun AmountKeypad(
    onDismiss: () -> Unit,
    viewModel: AddEditViewModel = org.koin.androidx.compose.koinViewModel(),
) {
    val colors = MoneyishTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by remember(state.type) { viewModel.categoriesFor(state.type) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val monthIncome by viewModel.monthIncomeMinor.collectAsStateWithLifecycle()
    val monthExpense by viewModel.monthExpenseMinor.collectAsStateWithLifecycle()
    val monthBudget by viewModel.monthBudgetMinor.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxDragPx = with(density) { 150.dp.toPx() }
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
    var showNewCategory by remember { mutableStateOf(false) }
    var burstSeed by remember { mutableStateOf(0) }
    val exitTranslate = remember { Animatable(0f) }

    LaunchedEffect(Unit) { viewModel.startNew(TransactionType.EXPENSE) }
    LaunchedEffect(state.amountText, state.categoryId) {
        if (state.amountText.isNotEmpty() && state.categoryId != null) hint = null
    }
    BackHandler(onBack = onDismiss)

    fun commit(saveType: TransactionType) {
        if (saving) return
        val amountOk = state.amountText.isNotEmpty() &&
            (Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L) > 0L
        if (!amountOk) {
            hint = "Type an amount first — then flick to save"
            scope.launch { dragOffset.animateTo(0f, MotionTokens.springStandard()) }
            return
        }
        if (state.categoryId == null) {
            hint = "Pick a category chip (or create your own)"
            scope.launch { dragOffset.animateTo(0f, MotionTokens.springStandard()) }
            return
        }
        saving = true
        // The flick direction IS the transaction type — switch first, then save.
        viewModel.onTypeChange(saveType)
        val direction = if (saveType == TransactionType.INCOME) -1f else 1f
        burstSeed++
        scope.launch {
            launch { exitTranslate.animateTo(direction * 1600f, tween(280)) }
            viewModel.save(onSaved = onDismiss)
        }
    }

    Box(Modifier.fillMaxSize().background(colors.background)) {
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
                        .align(Alignment.BottomCenter),
                    waveAtTop = false,
                )
            }

            // ── Flickable amount card ──
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .graphicsLayer { translationY = dragOffset.value * 0.45f + exitTranslate.value }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                scope.launch {
                                    dragOffset.snapTo(
                                        (dragOffset.value + amount).coerceIn(-maxDragPx, maxDragPx),
                                    )
                                }
                            },
                            onDragEnd = {
                                val dy = dragOffset.value
                                when {
                                    dy < -saveThresholdPx -> commit(TransactionType.INCOME)
                                    dy > saveThresholdPx -> commit(TransactionType.EXPENSE)
                                    else -> scope.launch {
                                        dragOffset.animateTo(0f, MotionTokens.springStandard())
                                    }
                                }
                            },
                        )
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "↑ Income",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isExpense) colors.textTertiary else colors.income,
                        modifier = Modifier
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
                    Text(
                        text = categoryName ?: "Pick a category",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                    )

                    val spendCaption = if (monthBudget != null) {
                        Money.formatMinorCompact((monthBudget ?: 0L) - monthExpense, state.homeCurrency) + " left this month"
                    } else {
                        Money.formatMinorCompact(monthExpense, state.homeCurrency) + " spent this month"
                    }
                    Text(
                        text = "↓ Spend · $spendCaption",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isExpense) colors.spend else colors.textTertiary,
                        modifier = Modifier
                            .clickable { viewModel.onTypeChange(TransactionType.EXPENSE) }
                            .padding(4.dp),
                    )
                }
            }

            // ── Category chips (with direction arrows) + "+ New" ──
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories.size) { index ->
                    val category = categories[index]
                    val selected = state.categoryId == category.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.onCategoryChange(category.id) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (state.type == TransactionType.INCOME) "↑" else "↓",
                                    color = if (selected) colors.onCtaCream else accent,
                                )
                                Text(category.name)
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
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showNewCategory = true },
                        label = { Text("+ New") },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.Transparent,
                            labelColor = colors.accent,
                        ),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Date stepper pill ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                val label = when {
                    state.date == LocalDate.now() -> "Today"
                    else -> state.date.format(KeycapsDateFormat)
                }
                Surface(shape = CircleShape, color = colors.surface) {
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

        // Celebration burst on save
        if (burstSeed > 0) {
            FireworkBurst(
                seed = burstSeed,
                baseColor = accent,
                altColor = colors.ctaCream,
            )
        }
    }

    if (showNewCategory) {
        NewCategoryDialog(
            type = state.type,
            onDismiss = { showNewCategory = false },
            onCreated = { newId ->
                showNewCategory = false
                viewModel.onCategoryChange(newId)
            },
            viewModel = viewModel,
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

@Composable
private fun NewCategoryDialog(
    type: TransactionType,
    onDismiss: () -> Unit,
    onCreated: (Long) -> Unit,
    viewModel: AddEditViewModel,
) {
    val colors = MoneyishTheme.colors
    var name by remember { mutableStateOf("") }
    var duplicate by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New ${if (type == TransactionType.EXPENSE) "expense" else "income"} category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(24)
                        duplicate = false
                    },
                    label = { Text("Name") },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = if (duplicate) {
                        { Text("That category already exists", color = colors.spend) }
                    } else {
                        null
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    viewModel.addUserCategory(name, type) { newId ->
                        if (newId == null) {
                            duplicate = true
                        } else {
                            onCreated(newId)
                        }
                    }
                },
            ) { Text("Create", color = colors.income) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
