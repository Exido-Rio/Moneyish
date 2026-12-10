package com.aditya.moneyish.feature.home

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.res.Configuration
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.MotionTokens
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.CategoryIcons
import com.aditya.moneyish.core.design.components.LiquidAuroraBackdrop
import com.aditya.moneyish.core.design.components.LiquidGlassSheetSurface
import com.aditya.moneyish.core.design.components.ProvideAuroraBackdrop
import com.aditya.moneyish.core.design.components.consumePointerPasses
import com.aditya.moneyish.core.design.components.glassScreenBackground
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidBackdropSource
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.design.components.rememberLiquidBackdropSourceState
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.widget.WidgetUpdater
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Currency
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val KeypadDateFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)
private val KeypadTimeFormat = DateTimeFormatter.ofPattern("h:mm a", Money.DISPLAY_LOCALE)

@Immutable
private data class SavedBannerState(
    val savedId: Long,
    val amountMinor: Long,
    val categoryName: String,
    val type: TransactionType,
    val currency: String,
    val undoSnapshot: AddEditUiState,
)

@Immutable
private data class PillSparkSpec(
    val seed: Int,
    val targetType: TransactionType,
    val accentColor: Color,
    val secondaryColor: Color,
    val originOffset: Offset,
)

/**
 * Ambient Studio Keypad for fast manual transaction logging:
 * - Semantic MoneyishTheme colors (Dark, Light & Liquid Glass) with category-tinted ambient radial glow
 * - Crisp top Expense | Income segmented toggle + interactive Date & Time stepper/picker
 * - Squircle CategoryIcon anchor + tabular Hero Amount + single calm live pace impact line
 * - Unified Note + One-off + Recent notes ribbon with automatic keyword-to-category inference
 * - Tactile keypad (long-press backspace clears all) + dual save (bottom CTA OR vertical flick gesture)
 * - Celebration sparks + inline "Saved · Undo" capsule
 */
@Composable
fun AmountKeypad(
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit = {},
    prefillNote: String? = null,
    viewModel: AddEditViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.startNew(TransactionType.EXPENSE)
    }

    LaunchedEffect(prefillNote) {
        if (!prefillNote.isNullOrBlank()) {
            viewModel.onNoteChange(prefillNote)
        }
    }

    val expenseCategories by viewModel.categoriesFor(TransactionType.EXPENSE)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomeCategories by viewModel.categoriesFor(TransactionType.INCOME)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val expenseMessages by viewModel.messagesFor(TransactionType.EXPENSE)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomeMessages by viewModel.messagesFor(TransactionType.INCOME)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val monthIncome by viewModel.monthIncomeMinor.collectAsStateWithLifecycle()
    val monthExpense by viewModel.monthExpenseMinor.collectAsStateWithLifecycle()
    val monthEverydayExpense by viewModel.monthEverydayExpenseMinor.collectAsStateWithLifecycle()
    val monthBudget by viewModel.monthBudgetMinor.collectAsStateWithLifecycle()

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showNoteSheet by remember { mutableStateOf(false) }
    var showDateTimeSheet by remember { mutableStateOf(false) }

    AmountKeypadContent(
        state = state,
        expenseCategories = expenseCategories,
        incomeCategories = incomeCategories,
        expenseMessages = expenseMessages,
        incomeMessages = incomeMessages,
        monthIncomeMinor = monthIncome,
        monthExpenseMinor = monthExpense,
        monthEverydayExpenseMinor = monthEverydayExpense,
        monthBudgetMinor = monthBudget,
        onDismiss = onDismiss,
        onTypeChange = viewModel::onTypeChange,
        onAmountChange = viewModel::onAmountChange,
        onToggleOneOff = { viewModel.setOneOff(!state.isOneOff) },
        onSelectMessage = viewModel::selectMessage,
        onPrevDay = { viewModel.onDateChange(state.date.minusDays(1)) },
        onNextDay = { viewModel.onDateChange(state.date.plusDays(1)) },
        onOpenDateTimeSheet = { showDateTimeSheet = true },
        onOpenCategoryPicker = { showCategoryPicker = true },
        onOpenNoteSheet = { showNoteSheet = true },
        onCommitSave = { saveType, onDone ->
            viewModel.save(overrideType = saveType) { savedId ->
                WidgetUpdater.updateAll(context)
                onSaved(savedId)
                onDone(savedId)
            }
        },
        onResetAfterSave = {
            viewModel.resetForNextEntry(defaultType = state.type)
        },
        onUndoSaved = { savedId, snapshot ->
            viewModel.undoSavedTransaction(savedId = savedId, restoredState = snapshot) {
                WidgetUpdater.updateAll(context)
            }
        },
    )

    if (showCategoryPicker) {
        CategoryPickerSheet(
            viewModel = viewModel,
            initialType = state.type,
            selectedCategoryId = state.categoryId,
            onDismiss = { showCategoryPicker = false },
            onPicked = { pickedId, pickedType ->
                showCategoryPicker = false
                viewModel.selectCategoryForType(pickedId, pickedType)
            },
        )
    }

    if (showNoteSheet) {
        val activeMessages = if (state.type == TransactionType.INCOME) incomeMessages else expenseMessages
        val activeCategories = if (state.type == TransactionType.INCOME) incomeCategories else expenseCategories
        QuickNoteSheet(
            currentNote = state.note,
            activeType = state.type,
            savedNotes = activeMessages,
            categories = activeCategories,
            selectedCategoryId = state.categoryId,
            onDismiss = { showNoteSheet = false },
            onApplyCustomNote = { text, suggestedCatId ->
                showNoteSheet = false
                if (text.isBlank()) {
                    viewModel.onNoteChange("")
                } else {
                    if (suggestedCatId != null) {
                        viewModel.onCategoryChange(suggestedCatId)
                    }
                    viewModel.addCustomMessage(text)
                }
            },
            onSelectExistingNote = { item ->
                showNoteSheet = false
                viewModel.selectMessage(item)
            },
        )
    }

    if (showDateTimeSheet) {
        DateTimeQuickSheet(
            selectedDateTime = state.selectedDateTime,
            useCurrentDateTime = state.useCurrentDateTime,
            onDismiss = { showDateTimeSheet = false },
            onResetNow = {
                showDateTimeSheet = false
                viewModel.setUseCurrentDateTime(true)
            },
            onSelectYesterday = {
                showDateTimeSheet = false
                viewModel.onDateChange(LocalDate.now().minusDays(1))
            },
            onPickDate = {
                val cur = state.selectedDateTime
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        viewModel.onDateChange(LocalDate.of(year, month + 1, dayOfMonth))
                    },
                    cur.year,
                    cur.monthValue - 1,
                    cur.dayOfMonth,
                ).show()
            },
            onPickTime = {
                val cur = state.selectedDateTime
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        viewModel.onTimeChange(hourOfDay, minute)
                    },
                    cur.hour,
                    cur.minute,
                    false,
                ).show()
            },
        )
    }
}

@Composable
private fun AmountKeypadContent(
    state: AddEditUiState,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    expenseMessages: List<MessageItem>,
    incomeMessages: List<MessageItem>,
    monthIncomeMinor: Long,
    monthExpenseMinor: Long,
    monthEverydayExpenseMinor: Long,
    monthBudgetMinor: Long?,
    onDismiss: () -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onAmountChange: (String) -> Unit,
    onToggleOneOff: () -> Unit,
    onSelectMessage: (MessageItem) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDateTimeSheet: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onOpenNoteSheet: () -> Unit,
    onCommitSave: (TransactionType, (Long) -> Unit) -> Unit,
    onResetAfterSave: () -> Unit,
    onUndoSaved: (Long, AddEditUiState) -> Unit,
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val saveThresholdPx = with(density) { 60.dp.toPx() }
    val returnSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardRestCenterY by remember { mutableFloatStateOf(0f) }
    var topSegmentCenterY by remember { mutableFloatStateOf(0f) }
    var bottomCtaCenterY by remember { mutableFloatStateOf(0f) }
    var topSegmentCenter by remember { mutableStateOf(Offset.Zero) }
    var bottomCtaCenter by remember { mutableStateOf(Offset.Zero) }

    val dragOffset = remember { Animatable(0f) }
    val flyShrink = remember { Animatable(0f) }
    val forceCardReveal = remember { Animatable(0f) }
    val cardOpacity = remember { Animatable(1f) }
    var saving by remember { mutableStateOf(false) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    var sparkSeed by remember { mutableIntStateOf(0) }
    var activeSpark by remember { mutableStateOf<PillSparkSpec?>(null) }
    val sparkProgress = remember { Animatable(0f) }

    var errorHint by remember { mutableStateOf<String?>(null) }
    var savedBanner by remember { mutableStateOf<SavedBannerState?>(null) }

    LaunchedEffect(state.amountText) {
        val amountOk = (Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L) > 0L
        if (amountOk) errorHint = null
    }

    LaunchedEffect(savedBanner?.savedId) {
        val currentId = savedBanner?.savedId ?: return@LaunchedEffect
        delay(3800)
        if (savedBanner?.savedId == currentId) {
            savedBanner = null
        }
    }

    BackHandler(onBack = onDismiss)

    val enteredMinor = Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L
    val currentDrag = dragOffset.value
    val isDraggingUp = currentDrag < -6f
    val isDraggingDown = currentDrag > 6f
    val isThresholdMet = abs(currentDrag) >= saveThresholdPx

    val previewType = when {
        isDraggingUp -> TransactionType.INCOME
        isDraggingDown -> TransactionType.EXPENSE
        else -> state.type
    }

    val activeCategories = if (previewType == TransactionType.INCOME) incomeCategories else expenseCategories
    val activeMessages = if (previewType == TransactionType.INCOME) incomeMessages else expenseMessages

    val displayCategory: CategoryEntity? = remember(
        previewType,
        state.type,
        state.categoryId,
        activeCategories,
    ) {
        val candidate = if (previewType == state.type) {
            activeCategories.firstOrNull { it.id == state.categoryId }
        } else {
            val defaultId = AddEditViewModel.defaultCategoryId(previewType)
            activeCategories.firstOrNull { it.id == defaultId } ?: activeCategories.firstOrNull()
        }
        candidate ?: activeCategories.firstOrNull {
            it.id == AddEditViewModel.defaultCategoryId(previewType)
        } ?: activeCategories.firstOrNull()
    }

    val defaultCatId = AddEditViewModel.defaultCategoryId(previewType)
    val catColor = CategoryColors.tileColor(
        categoryId = displayCategory?.id ?: defaultCatId,
        iconKey = displayCategory?.icon,
        categoryName = displayCategory?.name,
    )
    val animatedGlowColor by animateColorAsState(
        targetValue = when {
            isDraggingUp -> colors.income
            isDraggingDown -> colors.spend
            else -> catColor
        },
        animationSpec = tween(MotionTokens.DurationBase),
        label = "studioGlowColor",
    )

    val upMax = if (cardRestCenterY > 0f && topSegmentCenterY > 0f) {
        (cardRestCenterY - topSegmentCenterY).coerceAtLeast(saveThresholdPx * 1.4f)
    } else with(density) { 150.dp.toPx() }
    val downMax = if (bottomCtaCenterY > 0f && cardRestCenterY > 0f) {
        (bottomCtaCenterY - cardRestCenterY).coerceAtLeast(saveThresholdPx * 1.4f)
    } else with(density) { 150.dp.toPx() }
    val extraOvershootPx = with(density) { 64.dp.toPx() }

    val pullUpFraction = if (isDraggingUp) (abs(currentDrag) / saveThresholdPx).coerceIn(0f, 1.3f) else 0f
    val pullDownFraction = if (isDraggingDown) (abs(currentDrag) / saveThresholdPx).coerceIn(0f, 1.3f) else 0f

    fun commit(saveType: TransactionType) {
        if (saving) return
        val amountMinor = Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L
        if (amountMinor <= 0L) {
            errorHint = "Enter an amount first"
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch { dragOffset.animateTo(0f, returnSpring) }
            return
        }

        saving = true
        val undoSnapshot = state
        val targetCats = if (saveType == TransactionType.INCOME) incomeCategories else expenseCategories
        val savedCatName = (if (saveType == state.type) {
            state.categoryId?.let { id -> targetCats.firstOrNull { it.id == id }?.name }
        } else null)
            ?: targetCats.firstOrNull { it.id == AddEditViewModel.defaultCategoryId(saveType) }?.name
            ?: if (saveType == TransactionType.INCOME) "Income" else "Miscellaneous"

        val targetCenterY = if (saveType == TransactionType.INCOME) topSegmentCenterY else bottomCtaCenterY
        val targetDy = if (cardRestCenterY > 0f && targetCenterY > 0f) {
            targetCenterY - cardRestCenterY
        } else {
            if (saveType == TransactionType.INCOME) -upMax else downMax
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        scope.launch {
            if (!reduceMotion) {
                forceCardReveal.animateTo(1f, tween(70, easing = FastOutSlowInEasing))
                val flyJob = launch { dragOffset.animateTo(targetDy, tween(210, easing = FastOutSlowInEasing)) }
                val shrinkJob = launch { flyShrink.animateTo(1f, tween(210, easing = FastOutSlowInEasing)) }
                flyJob.join()
                shrinkJob.join()
            } else {
                flyShrink.snapTo(1f)
            }

            val saveDeferred = CompletableDeferred<Long>()
            onCommitSave(saveType) { id -> saveDeferred.complete(id) }

            val sparkTargetRoot = if (saveType == TransactionType.INCOME) topSegmentCenter else bottomCtaCenter
            val secondarySparkColor = if (saveType == TransactionType.INCOME) colors.income else colors.spend
            sparkSeed++
            activeSpark = PillSparkSpec(
                seed = sparkSeed,
                targetType = saveType,
                accentColor = colors.travel,
                secondaryColor = secondarySparkColor,
                originOffset = sparkTargetRoot - rootOrigin,
            )

            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

            if (!reduceMotion) {
                sparkProgress.snapTo(0f)
                val sparkJob = launch { sparkProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing)) }
                cardOpacity.snapTo(0f)
                dragOffset.snapTo(0f)
                flyShrink.snapTo(0f)
                forceCardReveal.snapTo(0f)
                onResetAfterSave()

                val finalSavedId = saveDeferred.await()
                savedBanner = SavedBannerState(
                    savedId = finalSavedId,
                    amountMinor = amountMinor,
                    categoryName = savedCatName,
                    type = saveType,
                    currency = state.homeCurrency,
                    undoSnapshot = undoSnapshot,
                )
                saving = false
                cardOpacity.animateTo(1f, tween(MotionTokens.DurationBase, easing = MotionTokens.EaseEmphasized))
                sparkJob.join()
            } else {
                dragOffset.snapTo(0f)
                flyShrink.snapTo(0f)
                forceCardReveal.snapTo(0f)
                val finalSavedId = saveDeferred.await()
                onResetAfterSave()
                savedBanner = SavedBannerState(
                    savedId = finalSavedId,
                    amountMinor = amountMinor,
                    categoryName = savedCatName,
                    type = saveType,
                    currency = state.homeCurrency,
                    undoSnapshot = undoSnapshot,
                )
                saving = false
            }
        }
    }

    val keypadBackdropState = rememberLiquidBackdropSourceState()

    ProvideAuroraBackdrop(keypadBackdropState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassScreenBackground(colors.background))
                .onGloballyPositioned { coords ->
                    rootOrigin = coords.positionInRoot()
                }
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
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                // ── 1. Top Header: Close + Segmented Type Toggle + Balanced Spacer ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ClosePill(onClick = onDismiss)

                    val topSegmentScale by animateFloatAsState(
                        targetValue = 1f + (0.05f * pullUpFraction.coerceAtMost(1f)),
                        animationSpec = MotionTokens.springStandard(),
                        label = "topSegmentScale",
                    )

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                topSegmentCenterY = pos.y + coords.size.height / 2f
                                topSegmentCenter = Offset(pos.x + coords.size.width / 2f, topSegmentCenterY)
                            }
                            .graphicsLayer {
                                scaleX = topSegmentScale
                                scaleY = topSegmentScale
                            },
                    ) {
                        TransactionTypeSegmentedPill(
                            activeType = previewType,
                            enabled = !saving,
                            onSelect = { target ->
                                if (target != state.type) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTypeChange(target)
                                }
                            },
                        )
                    }

                    Spacer(Modifier.size(38.dp))
                }

                // ── 2. Date & Time Quick Stepper Pill ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DateTimeStepperPill(
                        dateTime = state.selectedDateTime,
                        useCurrentDateTime = state.useCurrentDateTime,
                        enabled = !saving,
                        onPrevDay = onPrevDay,
                        onNextDay = onNextDay,
                        onOpenPicker = onOpenDateTimeSheet,
                    )
                }

                // ── 3. Hero Center Stage: Ambient Glow + Squircle Category + Tabular Amount + Live Pace ──
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .zIndex(10f)
                        .onGloballyPositioned { coords ->
                            cardRestCenterY = coords.positionInRoot().y + coords.size.height / 2f
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Ambient radial glow (subtle, matches NewCategorySheet visual language)
                    Box(
                        modifier = Modifier
                            .size(320.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        animatedGlowColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                        animatedGlowColor.copy(alpha = if (isDark) 0.05f else 0.03f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    val flyT = flyShrink.value
                    val dragStretchRatio = if (isDraggingUp) {
                        (abs(currentDrag) / upMax).coerceIn(0f, 1.05f)
                    } else if (isDraggingDown) {
                        (abs(currentDrag) / downMax).coerceIn(0f, 1.05f)
                    } else 0f

                    val activeDragPull = maxOf(pullUpFraction, pullDownFraction).coerceIn(0f, 1f)
                    val dragScale = 1f - 0.08f * dragStretchRatio.coerceIn(0f, 1f)
                    val cardScale = dragScale * (1f - 0.72f * flyT)
                    val cardAlpha = (cardOpacity.value * (1f - flyT)).coerceIn(0f, 1f)
                    val cardTiltX = when {
                        isDraggingUp -> 3.5f * pullUpFraction.coerceAtMost(1f)
                        isDraggingDown -> -3.5f * pullDownFraction.coerceAtMost(1f)
                        else -> 0f
                    }

                    val cardShape = RoundedCornerShape(28.dp)
                    val restingSurface = if (isDark) {
                        colors.surface.copy(alpha = 0.90f)
                    } else {
                        colors.surface.copy(alpha = 0.96f)
                    }
                    val tintColor = when {
                        isDraggingUp -> lerp(restingSurface, colors.income, 0.24f * pullUpFraction.coerceAtMost(1f))
                        isDraggingDown -> lerp(restingSurface, colors.spend, 0.24f * pullDownFraction.coerceAtMost(1f))
                        else -> restingSurface
                    }
                    val activeCardBorder = when {
                        isDraggingUp && isThresholdMet -> colors.income.copy(alpha = 0.80f)
                        isDraggingDown && isThresholdMet -> colors.spend.copy(alpha = 0.80f)
                        isDraggingUp -> colors.income.copy(alpha = 0.45f)
                        isDraggingDown -> colors.spend.copy(alpha = 0.45f)
                        else -> colors.surfaceHigh
                    }

                    val topCueText = when {
                        isDraggingUp && isThresholdMet -> "Release to log income"
                        isDraggingUp -> "Keep dragging up"
                        else -> "Income"
                    }
                    val topCueColor = when {
                        isDraggingUp -> colors.income
                        previewType == TransactionType.INCOME -> colors.income.copy(alpha = 0.85f)
                        else -> colors.textTertiary
                    }
                    val bottomCueText = when {
                        isDraggingDown && isThresholdMet -> "Release to log expense"
                        isDraggingDown -> "Keep dragging down"
                        else -> "Expense"
                    }
                    val bottomCueColor = when {
                        isDraggingDown -> colors.spend
                        previewType == TransactionType.EXPENSE -> colors.spend.copy(alpha = 0.85f)
                        else -> colors.textTertiary
                    }

                    val velocityTracker = remember { VelocityTracker() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 336.dp)
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                translationY = currentDrag
                                scaleX = cardScale
                                scaleY = cardScale
                                rotationX = cardTiltX
                                cameraDistance = 14f * density.density
                                alpha = cardAlpha
                            }
                            .pointerInput(upMax, downMax, enteredMinor, saving) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        velocityTracker.resetTracking()
                                        if (!saving) thresholdCrossed = false
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        if (saving) return@detectVerticalDragGestures
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        change.consume()
                                        scope.launch {
                                            val cur = dragOffset.value
                                            val resistance = if (enteredMinor <= 0L) 0.35f else 1f
                                            val next = (cur + dragAmount * resistance).coerceIn(
                                                -(upMax + extraOvershootPx),
                                                downMax + extraOvershootPx,
                                            )
                                            dragOffset.snapTo(next)
                                            if (enteredMinor > 0L) {
                                                val crossed = abs(next) >= saveThresholdPx
                                                if (crossed && !thresholdCrossed) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                } else if (!crossed && thresholdCrossed) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                thresholdCrossed = crossed
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (saving) return@detectVerticalDragGestures
                                        val dy = dragOffset.value
                                        val vy = velocityTracker.calculateVelocity().y
                                        val wasCrossed = thresholdCrossed
                                        thresholdCrossed = false
                                        val minFlickPx = with(density) { 20.dp.toPx() }
                                        when {
                                            enteredMinor <= 0L -> {
                                                if (abs(dy) > minFlickPx) {
                                                    errorHint = "Enter an amount first"
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                scope.launch { dragOffset.animateTo(0f, returnSpring) }
                                            }
                                            dy <= -saveThresholdPx ||
                                                (wasCrossed && dy < -saveThresholdPx * 0.75f) ||
                                                (vy < -750f && dy < -minFlickPx) ->
                                                commit(TransactionType.INCOME)
                                            dy >= saveThresholdPx ||
                                                (wasCrossed && dy > saveThresholdPx * 0.75f) ||
                                                (vy > 750f && dy > minFlickPx) ->
                                                commit(TransactionType.EXPENSE)
                                            else ->
                                                scope.launch { dragOffset.animateTo(0f, returnSpring) }
                                        }
                                    },
                                    onDragCancel = {
                                        thresholdCrossed = false
                                        if (!saving) {
                                            scope.launch { dragOffset.animateTo(0f, returnSpring) }
                                        }
                                    },
                                )
                            },
                    ) {
                        // Visible Apple-style studio card at rest; deepens in elevation & tint when dragged
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .then(
                                    if (isGlass) {
                                        Modifier.liquidGlass(
                                            shape = cardShape,
                                            borderWidth = (0.9f + 0.4f * activeDragPull).dp,
                                            tintOverride = tintColor,
                                            includeDepthShadow = true,
                                        )
                                    } else {
                                        Modifier
                                            .shadow(
                                                elevation = (if (isDark) 6f else 4f).dp + (10f * activeDragPull).dp,
                                                shape = cardShape,
                                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                                                spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.12f),
                                            )
                                            .clip(cardShape)
                                            .background(tintColor)
                                            .border((0.9f + 0.4f * activeDragPull).dp, activeCardBorder, cardShape)
                                    },
                                ),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Top Apple Grab Handle + Flick-Up Income Cue
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isDraggingDown) (1f - 0.7f * pullDownFraction).coerceIn(0.25f, 1f) else 1f
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDraggingUp) colors.income
                                            else colors.textTertiary.copy(alpha = 0.32f),
                                        ),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = topCueColor,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = topCueText,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = if (isDraggingUp) FontWeight.SemiBold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = topCueColor,
                                    )
                                }
                            }

                            // Hero Category Squircle Anchor Pill
                            val catLabel = displayCategory?.name
                                ?: if (previewType == TransactionType.INCOME) "Income" else "Miscellaneous"
                            val catShape = RoundedCornerShape(16.dp)
                            Surface(
                                shape = catShape,
                                color = glassSurfaceColor(colors.surfaceHigh.copy(alpha = if (isDark) 0.65f else 0.75f)),
                                border = if (isGlass) null else BorderStroke(0.85.dp, colors.surfaceHigh),
                                modifier = Modifier
                                    .height(38.dp)
                                    .liquidGlass(
                                        shape = catShape,
                                        borderWidth = 0.85.dp,
                                        includeDepthShadow = false,
                                    )
                                    .clip(catShape)
                                    .clickable(enabled = !saving, onClick = onOpenCategoryPicker),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(catColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CategoryIcon(
                                            categoryId = displayCategory?.id ?: defaultCatId,
                                            iconKey = displayCategory?.icon,
                                            tint = CategoryColors.TileIconDark,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        text = catLabel,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose category",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            // Hero Tabular Amount Display
                            val digitCount = state.amountText.length
                            val amountSize = when {
                                digitCount >= 9 -> 40.sp
                                digitCount >= 7 -> 50.sp
                                digitCount >= 5 -> 58.sp
                                else -> 64.sp
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = currencySymbol(state.homeCurrency),
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = (amountSize.value * 0.42f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (state.amountText.isEmpty()) colors.textTertiary else colors.textSecondary,
                                    modifier = Modifier.padding(bottom = 10.dp, end = 4.dp),
                                )
                                Text(
                                    text = formatKeypadAmount(state.amountText),
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = amountSize,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (state.amountText.isEmpty()) colors.textTertiary else colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            // Single Calm Live Pace / Impact Line
                            val todayLocal = remember { LocalDate.now() }
                            val daysRemaining = (todayLocal.lengthOfMonth() - todayLocal.dayOfMonth + 1).coerceAtLeast(1)
                            val (impactText, impactColor) = remember(
                                enteredMinor,
                                previewType,
                                state.isOneOff,
                                state.homeCurrency,
                                monthBudgetMinor,
                                monthExpenseMinor,
                                monthEverydayExpenseMinor,
                                monthIncomeMinor,
                                daysRemaining,
                                errorHint,
                                colors,
                            ) {
                                val dayWord = if (daysRemaining == 1) "day" else "days"
                                when {
                                    errorHint != null -> errorHint!! to colors.spend
                                    enteredMinor <= 0L -> "Type amount · flick card ↑ or ↓" to colors.textTertiary
                                    previewType == TransactionType.INCOME -> {
                                        val nextTotal = Money.formatMinorWhole(monthIncomeMinor + enteredMinor, state.homeCurrency)
                                        "Month income becomes $nextTotal" to colors.income
                                    }
                                    state.isOneOff -> "One-off · Excluded from everyday daily pace" to colors.travel
                                    monthBudgetMinor != null -> {
                                        val leftAfter = (monthBudgetMinor - monthEverydayExpenseMinor) - enteredMinor
                                        if (leftAfter >= 0L) {
                                            val perDay = leftAfter / daysRemaining
                                            "Leaves ${Money.formatMinorWhole(leftAfter, state.homeCurrency)} · ${Money.formatMinorWhole(perDay, state.homeCurrency)}/day for $daysRemaining $dayWord" to colors.textSecondary
                                        } else {
                                            "Over monthly budget by ${Money.formatMinorWhole(-leftAfter, state.homeCurrency)}" to colors.spend
                                        }
                                    }
                                    else -> "Month spend becomes ${Money.formatMinorWhole(monthExpenseMinor + enteredMinor, state.homeCurrency)}" to colors.textSecondary
                                }
                            }

                            Text(
                                text = impactText,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (errorHint != null || state.isOneOff) FontWeight.Medium else FontWeight.Normal,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = impactColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            // Bottom Apple Grab Handle + Flick-Down Expense Cue
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isDraggingUp) (1f - 0.7f * pullUpFraction).coerceIn(0.25f, 1f) else 1f
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = null,
                                        tint = bottomCueColor,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = bottomCueText,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = if (isDraggingDown) FontWeight.SemiBold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = bottomCueColor,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDraggingDown) colors.spend
                                            else colors.textTertiary.copy(alpha = 0.32f),
                                        ),
                                )
                            }
                        }
                    }
                }

                // ── 4. Single Unified Ribbon: Note + One-off + Recent Notes ──
                val topQuickNotes = activeMessages.take(6)
                val isListedNote = topQuickNotes.any { it.message.equals(state.note, ignoreCase = true) }
                val hasCustomActive = state.note.isNotBlank() && !isListedNote

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Surface(
                            shape = CircleShape,
                            color = glassSurfaceColor(
                                if (hasCustomActive) colors.accent.copy(alpha = if (isDark) 0.20f else 0.14f)
                                else colors.surface,
                            ),
                            border = if (isGlass) {
                                null
                            } else {
                                BorderStroke(
                                    0.75.dp,
                                    if (hasCustomActive) colors.accent.copy(alpha = 0.55f)
                                    else colors.surfaceHigh,
                                )
                            },
                            modifier = Modifier
                                .height(32.dp)
                                .liquidGlass(
                                    shape = CircleShape,
                                    borderWidth = 0.75.dp,
                                    tintOverride = if (hasCustomActive) colors.accent.copy(alpha = 0.24f) else null,
                                    includeDepthShadow = false,
                                )
                                .clip(CircleShape)
                                .clickable(enabled = !saving, onClick = onOpenNoteSheet),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (hasCustomActive) Icons.Rounded.Edit else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (hasCustomActive) state.note else "Add note",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (hasCustomActive) FontWeight.SemiBold else FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (hasCustomActive) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (previewType == TransactionType.EXPENSE) {
                        item {
                            val oneOffActive = state.isOneOff
                            Surface(
                                shape = CircleShape,
                                color = glassSurfaceColor(
                                    if (oneOffActive) colors.travel.copy(alpha = if (isDark) 0.20f else 0.14f)
                                    else colors.surface,
                                ),
                                border = if (isGlass) {
                                    null
                                } else {
                                    BorderStroke(
                                        0.75.dp,
                                        if (oneOffActive) colors.travel.copy(alpha = 0.60f)
                                        else colors.surfaceHigh,
                                    )
                                },
                                modifier = Modifier
                                    .height(32.dp)
                                    .liquidGlass(
                                        shape = CircleShape,
                                        borderWidth = 0.75.dp,
                                        tintOverride = if (oneOffActive) colors.travel.copy(alpha = 0.24f) else null,
                                        includeDepthShadow = false,
                                    )
                                    .clip(CircleShape)
                                    .clickable(enabled = !saving) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleOneOff()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (oneOffActive) {
                                                    Modifier.background(colors.travel)
                                                } else {
                                                    Modifier.border(1.25.dp, colors.textTertiary, CircleShape)
                                                },
                                            ),
                                    )
                                    Text(
                                        text = "One-off",
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (oneOffActive) FontWeight.SemiBold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = if (oneOffActive) colors.travel else colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    items(topQuickNotes.size) { index ->
                        val item = topQuickNotes[index]
                        val selected = state.note.equals(item.message, ignoreCase = true)
                        val noteDotColor = CategoryColors.tileColor(
                            categoryId = item.categoryId ?: defaultCatId,
                            iconKey = null,
                        )
                        val selectedTint = if (previewType == TransactionType.INCOME) colors.income else colors.accent

                        Surface(
                            shape = CircleShape,
                            color = glassSurfaceColor(
                                if (selected) selectedTint.copy(alpha = if (isDark) 0.20f else 0.14f)
                                else colors.surface,
                            ),
                            border = if (isGlass) {
                                null
                            } else {
                                BorderStroke(
                                    0.75.dp,
                                    if (selected) selectedTint.copy(alpha = 0.60f)
                                    else colors.surfaceHigh,
                                )
                            },
                            modifier = Modifier
                                .height(32.dp)
                                .liquidGlass(
                                    shape = CircleShape,
                                    borderWidth = 0.75.dp,
                                    tintOverride = if (selected) selectedTint.copy(alpha = 0.24f) else null,
                                    includeDepthShadow = false,
                                )
                                .clip(CircleShape)
                                .clickable(enabled = !saving) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMessage(item)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(noteDotColor),
                                )
                                Text(
                                    text = item.message,
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // ── 5. Tactile Numeric Keypad (Long-press ⌫ clears all) ──
                val fractionDigits = Money.defaultFractionDigits(state.homeCurrency)
                StudioKeypadGrid(
                    enabled = !saving,
                    onDigit = { d ->
                        savedBanner = null
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAmountChange(state.amountText + d)
                    },
                    onDot = {
                        if (fractionDigits > 0 && !state.amountText.contains('.')) {
                            savedBanner = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAmountChange(if (state.amountText.isEmpty()) "0." else state.amountText + ".")
                        }
                    },
                    onBackspace = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAmountChange(state.amountText.dropLast(1))
                    },
                    onClearAll = {
                        if (state.amountText.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAmountChange("")
                        }
                    },
                )

                Spacer(Modifier.height(10.dp))

                // ── 6. Bottom Primary Save CTA / Inline "Saved · Undo" Capsule ──
                val bottomCtaScale by animateFloatAsState(
                    targetValue = 1f + (0.03f * pullDownFraction.coerceAtMost(1f)),
                    animationSpec = MotionTokens.springStandard(),
                    label = "bottomCtaScale",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 20.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            bottomCtaCenterY = pos.y + coords.size.height / 2f
                            bottomCtaCenter = Offset(pos.x + coords.size.width / 2f, bottomCtaCenterY)
                        }
                        .graphicsLayer {
                            scaleX = bottomCtaScale
                            scaleY = bottomCtaScale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = savedBanner,
                        transitionSpec = {
                            fadeIn(tween(MotionTokens.DurationBase)) togetherWith fadeOut(tween(MotionTokens.DurationShort))
                        },
                        label = "bottomSaveCtaOrUndo",
                    ) { banner ->
                        if (banner != null) {
                            val formattedSaved = Money.formatMinorCompact(banner.amountMinor, banner.currency)
                            val undoAccent = if (banner.type == TransactionType.INCOME) colors.income else colors.spend
                            Surface(
                                shape = CircleShape,
                                color = glassSurfaceColor(colors.surface),
                                border = if (isGlass) null else BorderStroke(1.dp, undoAccent.copy(alpha = 0.45f)),
                                shadowElevation = if (isDark || isGlass) 0.dp else 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .liquidGlass(
                                        shape = CircleShape,
                                        borderWidth = 1.dp,
                                        tintOverride = undoAccent.copy(alpha = 0.18f),
                                        includeDepthShadow = false,
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = undoAccent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Saved $formattedSaved · ${banner.categoryName}",
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = undoAccent.copy(alpha = if (isDark) 0.18f else 0.13f),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                savedBanner = null
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onUndoSaved(banner.savedId, banner.undoSnapshot)
                                            },
                                    ) {
                                        Text(
                                            text = "Undo",
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = undoAccent,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        } else {
                            val canSave = enteredMinor > 0L && !saving
                            val activeColor = if (previewType == TransactionType.INCOME) colors.income else colors.spend
                            val containerColor by animateColorAsState(
                                targetValue = if (canSave) activeColor else colors.surfaceHigh,
                                animationSpec = tween(MotionTokens.DurationShort),
                                label = "saveBtnBg",
                            )
                            val contentColor = if (canSave) {
                                if (isDark) Color(0xFF0A0D0E) else Color.White
                            } else {
                                colors.textTertiary
                            }
                            val ctaLabel = if (enteredMinor > 0L) {
                                val formatted = Money.formatMinorCompact(enteredMinor, state.homeCurrency)
                                if (previewType == TransactionType.INCOME) "Log $formatted Income" else "Log $formatted Expense"
                            } else {
                                "Enter an amount"
                            }

                            Button(
                                onClick = { commit(previewType) },
                                enabled = canSave,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = containerColor,
                                    contentColor = contentColor,
                                    disabledContainerColor = colors.surfaceHigh.copy(alpha = if (isGlass) 0.55f else 1f),
                                    disabledContentColor = colors.textTertiary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (canSave) {
                                        Icon(
                                            imageVector = if (previewType == TransactionType.INCOME) {
                                                Icons.Rounded.ArrowUpward
                                            } else {
                                                Icons.Rounded.ArrowDownward
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = ctaLabel,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Unclipped Celebration Sparks Overlay
            val currentSpark = activeSpark
            if (currentSpark != null && sparkProgress.value in 0.001f..0.999f) {
                PillSparksOverlay(
                    spec = currentSpark,
                    progress = sparkProgress.value,
                )
            }
        }
    }
}

@Composable
private fun TransactionTypeSegmentedPill(
    activeType: TransactionType,
    enabled: Boolean,
    onSelect: (TransactionType) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(colors.surface),
        border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
        modifier = Modifier
            .height(38.dp)
            .liquidGlass(CircleShape, borderWidth = 0.75.dp, includeDepthShadow = false),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                TransactionType.EXPENSE to "Expense",
                TransactionType.INCOME to "Income",
            ).forEach { (type, label) ->
                val selected = activeType == type
                val accent = if (type == TransactionType.INCOME) colors.income else colors.spend
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(MotionTokens.DurationShort),
                    label = "segPillBg",
                )
                val pillTextColor by animateColorAsState(
                    targetValue = if (selected) accent else colors.textSecondary,
                    animationSpec = tween(MotionTokens.DurationShort),
                    label = "segPillText",
                )

                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable(enabled = enabled) { onSelect(type) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else colors.textTertiary.copy(alpha = 0.5f)),
                    )
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = pillTextColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateTimeStepperPill(
    dateTime: LocalDateTime,
    useCurrentDateTime: Boolean,
    enabled: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    val today = remember { LocalDate.now() }
    val date = dateTime.toLocalDate()
    val canAdvance = date < today

    val dateLabel = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(KeypadDateFormat)
    }
    val timeLabel = if (useCurrentDateTime && date == today) {
        "Now"
    } else {
        dateTime.format(KeypadTimeFormat)
    }

    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(colors.surface),
        border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
        modifier = Modifier
            .height(32.dp)
            .liquidGlass(CircleShape, borderWidth = 0.75.dp, includeDepthShadow = false),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onPrevDay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous day",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onOpenPicker)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "$dateLabel · $timeLabel",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = colors.textPrimary,
                )
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled && canAdvance, onClick = onNextDay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next day",
                    tint = if (canAdvance) colors.textSecondary else colors.textTertiary.copy(alpha = 0.38f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ClosePill(
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(colors.surface),
        border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
        modifier = Modifier
            .size(38.dp)
            .liquidGlass(CircleShape, borderWidth = 0.75.dp, includeDepthShadow = false)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioKeypadGrid(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onDot: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "⌫"),
        ).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowKeys.forEach { key ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else 1f,
                        animationSpec = tween(80),
                        label = "keyScale",
                    )
                    val keyShape = RoundedCornerShape(16.dp)
                    val keySurfaceColor = when {
                        isPressed -> colors.surfaceHigh
                        isGlass -> colors.surface.copy(alpha = if (isDark) 0.35f else 0.55f)
                        isDark -> colors.surface.copy(alpha = 0.72f)
                        else -> colors.surface
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(keyShape)
                            .background(keySurfaceColor)
                            .then(
                                if (!isDark && !isGlass) {
                                    Modifier.border(0.75.dp, colors.surfaceHigh, keyShape)
                                } else {
                                    Modifier
                                },
                            )
                            .combinedClickable(
                                enabled = enabled,
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    when (key) {
                                        "." -> onDot()
                                        "⌫" -> onBackspace()
                                        else -> onDigit(key)
                                    }
                                },
                                onLongClick = if (key == "⌫") onClearAll else null,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace (hold to clear)",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        } else {
                            Text(
                                text = key,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                ),
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SparkGrain(
    val direction: Offset,
    val distance: Float,
    val length: Float,
    val thickness: Float,
    val rotationDeg: Float,
    val color: Color,
    val isCapsule: Boolean,
)

@Composable
private fun PillSparksOverlay(
    spec: PillSparkSpec,
    progress: Float,
) {
    val grains = remember(spec.seed) {
        val rng = Random(spec.seed)
        List(26) { idx ->
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            SparkGrain(
                direction = Offset(cos(angle), sin(angle)),
                distance = 28f + rng.nextFloat() * 76f,
                length = 6f + rng.nextFloat() * 10f,
                thickness = 2.5f + rng.nextFloat() * 2f,
                rotationDeg = (angle * 180f / PI.toFloat()),
                color = if (idx % 3 == 0) spec.secondaryColor else spec.accentColor,
                isCapsule = idx % 2 == 0,
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = progress.coerceIn(0f, 1f)
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val gravityY = 20.dp.toPx() * t * t

        if (spec.originOffset != Offset.Zero) {
            grains.forEach { g ->
                val spreadX = g.direction.x * g.distance.dp.toPx() * t * 1.45f
                val spreadY = g.direction.y * (g.distance.dp.toPx() * 0.45f) * t + gravityY
                val center = Offset(spec.originOffset.x + spreadX, spec.originOffset.y + spreadY)
                if (g.isCapsule) {
                    rotate(degrees = g.rotationDeg, pivot = center) {
                        drawRoundRect(
                            color = g.color.copy(alpha = alpha),
                            topLeft = Offset(center.x - g.length / 2f, center.y - g.thickness / 2f),
                            size = Size(g.length, g.thickness),
                            cornerRadius = CornerRadius(g.thickness / 2f, g.thickness / 2f),
                        )
                    }
                } else {
                    drawCircle(
                        color = g.color.copy(alpha = alpha),
                        radius = g.thickness * 0.85f * (1f - 0.35f * t),
                        center = center,
                    )
                }
            }

            val ringRadius = (22.dp + 24.dp * t).toPx()
            val ringAlpha = ((1f - t) * 0.75f).coerceIn(0f, 0.75f)
            drawCircle(
                color = spec.secondaryColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = spec.originOffset,
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeQuickSheet(
    selectedDateTime: LocalDateTime,
    useCurrentDateTime: Boolean,
    onDismiss: () -> Unit,
    onResetNow: () -> Unit,
    onSelectYesterday: () -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val today = remember { LocalDate.now() }
    val date = selectedDateTime.toLocalDate()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LiquidGlassSheetSurface(
            solidBackground = colors.surface,
            solidBorderColor = colors.surfaceHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Date & time",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    ClosePill(onClick = onDismiss)
                }

                // Quick Presets: Now | Yesterday
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val isNowSelected = useCurrentDateTime && date == today
                    val isYesterdaySelected = date == today.minusDays(1)
                    listOf(
                        Triple("Now", isNowSelected, onResetNow),
                        Triple("Yesterday", isYesterdaySelected, onSelectYesterday),
                    ).forEach { (label, selected, action) ->
                        Surface(
                            onClick = action,
                            shape = RoundedCornerShape(14.dp),
                            color = glassSurfaceColor(
                                if (selected) colors.income.copy(alpha = if (isDark) 0.20f else 0.14f)
                                else colors.surfaceHigh,
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.income else colors.surfaceHigh,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .liquidGlass(RoundedCornerShape(14.dp), includeDepthShadow = false),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (selected) colors.income else colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                // Custom Date & Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onPickDate()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isGlass) Color.Transparent else colors.surfaceHigh,
                        border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlass(RoundedCornerShape(14.dp), includeDepthShadow = false),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = date.format(KeypadDateFormat),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onDismiss()
                            onPickTime()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isGlass) Color.Transparent else colors.surfaceHigh,
                        border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlass(RoundedCornerShape(14.dp), includeDepthShadow = false),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = selectedDateTime.format(KeypadTimeFormat),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Note & Smart Category Inference Sheet:
 * Typing a note (e.g., "Coffee", "Uber", "Rent") automatically suggests a matching category
 * from the active side and lets users reuse historical notes in one tap.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickNoteSheet(
    currentNote: String,
    activeType: TransactionType,
    savedNotes: List<MessageItem>,
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onDismiss: () -> Unit,
    onApplyCustomNote: (note: String, suggestedCategoryId: Long?) -> Unit,
    onSelectExistingNote: (MessageItem) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val accent = if (activeType == TransactionType.INCOME) colors.income else colors.accent
    var noteInput by remember(currentNote) { mutableStateOf(currentNote) }
    var applyAutoCategory by remember { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }

    val inferredCategory = remember(noteInput, categories) {
        val guessedIconKey = CategoryIcons.autoPickKey(noteInput) ?: return@remember null
        categories.firstOrNull { cat ->
            val cleanIcon = cat.icon?.substringBefore(":")
            cleanIcon == guessedIconKey ||
                CategoryIcons.autoPickKey(cat.name) == guessedIconKey ||
                cat.name.contains(noteInput.trim(), ignoreCase = true)
        }
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LiquidGlassSheetSurface(
            accentColor = accent,
            solidBackground = colors.surface,
            solidBorderColor = colors.surfaceHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (activeType == TransactionType.INCOME) "INCOME NOTE" else "EXPENSE NOTE",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        ),
                        color = accent,
                    )
                    ClosePill(onClick = onDismiss)
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(40) },
                    placeholder = {
                        Text(
                            text = if (activeType == TransactionType.INCOME) {
                                "e.g. Salary, Freelance, Refund..."
                            } else {
                                "e.g. Chai, Uber, Groceries..."
                            },
                            color = colors.textTertiary,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val targetCatId = if (applyAutoCategory && inferredCategory != null && inferredCategory.id != selectedCategoryId) {
                                inferredCategory.id
                            } else null
                            onApplyCustomNote(noteInput, targetCatId)
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = colors.surfaceHigh,
                    ),
                    trailingIcon = {
                        if (noteInput.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear note",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { noteInput = "" },
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )

                // Live Smart Category Auto-Suggestion Pill
                AnimatedVisibility(visible = inferredCategory != null && inferredCategory.id != selectedCategoryId) {
                    inferredCategory?.let { cat ->
                        val suggestedColor = CategoryColors.tileColor(cat.id, cat.icon, cat.name)
                        Surface(
                            onClick = { applyAutoCategory = !applyAutoCategory },
                            shape = RoundedCornerShape(14.dp),
                            color = if (applyAutoCategory) {
                                suggestedColor.copy(alpha = if (isDark) 0.16f else 0.12f)
                            } else {
                                colors.surfaceHigh
                            },
                            border = BorderStroke(
                                0.85.dp,
                                if (applyAutoCategory) suggestedColor.copy(alpha = 0.55f) else colors.surfaceHigh,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (applyAutoCategory) suggestedColor else colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (applyAutoCategory) {
                                        "Auto-tag category as ${cat.name}"
                                    } else {
                                        "Tap to auto-tag as ${cat.name}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (applyAutoCategory) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = suggestedColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (savedNotes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "RECENT & SAVED NOTES",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = colors.textSecondary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            savedNotes.take(14).forEach { item ->
                                val isCurrent = item.message.equals(currentNote, ignoreCase = true)
                                Surface(
                                    shape = CircleShape,
                                    color = glassSurfaceColor(
                                        if (isCurrent) accent.copy(alpha = if (isDark) 0.25f else 0.16f)
                                        else colors.surfaceHigh,
                                    ),
                                    border = if (isGlass) {
                                        null
                                    } else {
                                        BorderStroke(
                                            0.75.dp,
                                            if (isCurrent) accent else accent.copy(alpha = 0.25f),
                                        )
                                    },
                                    modifier = Modifier
                                        .height(34.dp)
                                        .liquidGlass(
                                            shape = CircleShape,
                                            borderWidth = 0.75.dp,
                                            includeDepthShadow = false,
                                        )
                                        .clip(CircleShape)
                                        .clickable { onSelectExistingNote(item) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = if (isCurrent) "✓" else if (activeType == TransactionType.INCOME) "↑" else "↓",
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = item.message,
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val targetCatId = if (applyAutoCategory && inferredCategory != null && inferredCategory.id != selectedCategoryId) {
                            inferredCategory.id
                        } else null
                        onApplyCustomNote(noteInput, targetCatId)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isDark) Color(0xFF0E1015) else Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = if (noteInput.isBlank()) "Clear note" else "Use note",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

private fun formatKeypadAmount(raw: String): String {
    if (raw.isEmpty()) return "0"
    val parts = raw.split(".")
    val intPart = parts[0].toLongOrNull() ?: return raw
    val grouped = NumberFormat.getIntegerInstance(Money.DISPLAY_LOCALE).format(intPart)
    return if (parts.size > 1) "$grouped.${parts[1]}" else grouped
}

private fun currencySymbol(currencyCode: String): String =
    runCatching { Currency.getInstance(currencyCode).getSymbol(Money.DISPLAY_LOCALE) }
        .getOrDefault(currencyCode)

/**
 * Clean "Pick a category" sheet filtered by active Expense / Income side,
 * with "+ New" pinned right in the header for fast category creation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerSheet(
    viewModel: AddEditViewModel,
    initialType: TransactionType,
    selectedCategoryId: Long? = null,
    onDismiss: () -> Unit,
    onPicked: (Long, TransactionType) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    var activeType by remember(initialType) { mutableStateOf(initialType) }
    var showNew by remember { mutableStateOf(false) }

    val expenses by viewModel.categoriesFor(TransactionType.EXPENSE)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomes by viewModel.categoriesFor(TransactionType.INCOME)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val shownCategories = if (activeType == TransactionType.INCOME) incomes else expenses
    val activeAccent = if (activeType == TransactionType.INCOME) colors.income else colors.spend

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.38f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LiquidGlassSheetSurface(
            solidBackground = colors.surface,
            solidBorderColor = colors.surfaceHigh,
            accentColor = activeAccent.copy(alpha = if (isDark) 0.25f else 0.14f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pick a category",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { showNew = true },
                            shape = CircleShape,
                            color = colors.income.copy(alpha = if (isDark) 0.16f else 0.12f),
                            border = BorderStroke(0.75.dp, colors.income.copy(alpha = 0.45f)),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "New",
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = colors.income,
                                )
                            }
                        }

                        ClosePill(onClick = onDismiss)
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TransactionTypeSegmentedPill(
                        activeType = activeType,
                        enabled = true,
                        onSelect = { activeType = it },
                    )
                }

                shownCategories.chunked(4).forEach { rowList ->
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
                                    isSelected = category.id == selectedCategoryId,
                                    accentColor = activeAccent,
                                    onClick = { onPicked(category.id, activeType) },
                                )
                            }
                        }
                        repeat(4 - rowList.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "Tip: typing a note like Coffee or Uber suggests a category automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showNew) {
        NewCategorySheet(
            initialType = activeType,
            existingCategories = expenses + incomes,
            onCreateCategory = viewModel::addUserCategory,
            onDismiss = { showNew = false },
            onCreated = { newId, newType ->
                showNew = false
                onPicked(newId, newType)
            },
        )
    }
}

@Composable
private fun CategoryTile(
    name: String,
    categoryId: Long,
    iconKey: String?,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val tileBg = CategoryColors.tileColor(categoryId, iconKey, name)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tileBg,
            border = if (isSelected) BorderStroke(2.2.dp, accentColor) else null,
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
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) accentColor else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private val PreviewExpenseCategories = listOf(
    CategoryEntity(id = 1L, name = "Food", type = "EXPENSE", isUserCreated = false, icon = "food"),
    CategoryEntity(id = 3L, name = "Transport", type = "EXPENSE", isUserCreated = false, icon = "car"),
    CategoryEntity(id = 6L, name = "Housing", type = "EXPENSE", isUserCreated = false, icon = "home"),
)

private val PreviewIncomeCategories = listOf(
    CategoryEntity(id = 100L, name = "Income", type = "INCOME", isUserCreated = false, icon = "money"),
)

private val PreviewExpenseMessages = listOf(
    MessageItem("Coffee", categoryId = 1L, type = TransactionType.EXPENSE),
    MessageItem("Uber", categoryId = 3L, type = TransactionType.EXPENSE),
    MessageItem("Wifi", categoryId = 6L, type = TransactionType.EXPENSE),
)

@Preview(
    name = "Studio Keypad - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AmountKeypadDarkPreview() {
    MoneyishTheme(themeMode = "DARK") {
        AmountKeypadContent(
            state = AddEditUiState(
                type = TransactionType.EXPENSE,
                amountText = "240",
                categoryId = 1L,
                note = "Coffee",
            ),
            expenseCategories = PreviewExpenseCategories,
            incomeCategories = PreviewIncomeCategories,
            expenseMessages = PreviewExpenseMessages,
            incomeMessages = emptyList(),
            monthIncomeMinor = 6_500_000L,
            monthExpenseMinor = 1_850_000L,
            monthEverydayExpenseMinor = 1_850_000L,
            monthBudgetMinor = 3_000_000L,
            onDismiss = {},
            onTypeChange = {},
            onAmountChange = {},
            onToggleOneOff = {},
            onSelectMessage = {},
            onPrevDay = {},
            onNextDay = {},
            onOpenDateTimeSheet = {},
            onOpenCategoryPicker = {},
            onOpenNoteSheet = {},
            onCommitSave = { _, _ -> },
            onResetAfterSave = {},
            onUndoSaved = { _, _ -> },
        )
    }
}

@Preview(
    name = "Studio Keypad - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
)
@Composable
private fun AmountKeypadLightPreview() {
    MoneyishTheme(themeMode = "LIGHT") {
        AmountKeypadContent(
            state = AddEditUiState(
                type = TransactionType.INCOME,
                amountText = "12500",
                categoryId = 100L,
            ),
            expenseCategories = PreviewExpenseCategories,
            incomeCategories = PreviewIncomeCategories,
            expenseMessages = PreviewExpenseMessages,
            incomeMessages = emptyList(),
            monthIncomeMinor = 4_200_000L,
            monthExpenseMinor = 1_400_000L,
            monthEverydayExpenseMinor = 1_400_000L,
            monthBudgetMinor = 3_000_000L,
            onDismiss = {},
            onTypeChange = {},
            onAmountChange = {},
            onToggleOneOff = {},
            onSelectMessage = {},
            onPrevDay = {},
            onNextDay = {},
            onOpenDateTimeSheet = {},
            onOpenCategoryPicker = {},
            onOpenNoteSheet = {},
            onCommitSave = { _, _ -> },
            onResetAfterSave = {},
            onUndoSaved = { _, _ -> },
        )
    }
}

@Preview(
    name = "Studio Keypad - Liquid Glass",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AmountKeypadGlassPreview() {
    MoneyishTheme(themeMode = "DARK", isLiquidGlassEnabled = true) {
        AmountKeypadContent(
            state = AddEditUiState(
                type = TransactionType.EXPENSE,
                amountText = "850",
                categoryId = 3L,
                isOneOff = true,
            ),
            expenseCategories = PreviewExpenseCategories,
            incomeCategories = PreviewIncomeCategories,
            expenseMessages = PreviewExpenseMessages,
            incomeMessages = emptyList(),
            monthIncomeMinor = 6_500_000L,
            monthExpenseMinor = 1_850_000L,
            monthEverydayExpenseMinor = 1_850_000L,
            monthBudgetMinor = 3_000_000L,
            onDismiss = {},
            onTypeChange = {},
            onAmountChange = {},
            onToggleOneOff = {},
            onSelectMessage = {},
            onPrevDay = {},
            onNextDay = {},
            onOpenDateTimeSheet = {},
            onOpenCategoryPicker = {},
            onOpenNoteSheet = {},
            onCommitSave = { _, _ -> },
            onResetAfterSave = {},
            onUndoSaved = { _, _ -> },
        )
    }
}
