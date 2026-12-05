package com.aditya.moneyish.feature.home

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.FEATURE_TABULAR_FIGURES
import com.aditya.moneyish.core.design.InterFontFamily
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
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
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val KeycapsDateFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

@Immutable
private data class KeypadPalette(
    val bg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val surfacePill: Color,
    val surfacePillBorder: Color,
    val incomeBg: Color,
    val incomeBorder: Color,
    val incomeBadge: Color,
    val incomeAccent: Color,
    val spendBg: Color,
    val spendBorder: Color,
    val spendBadge: Color,
    val spendAccent: Color,
    val noteChipBg: Color,
    val noteChipAccent: Color,
    val categoryChipBg: Color,
    val categoryChipBorder: Color,
    val undoBg: Color,
    val undoBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textTertiary: Color,
    val keyRipple: Color,
    val sparkGold: Color,
)

private val DarkKeypadPalette = KeypadPalette(
    bg = Color(0xFF09090D),
    cardBg = Color(0xFF16161D),
    cardBorder = Color(0xFF282834),
    surfacePill = Color(0xFF17171F),
    surfacePillBorder = Color(0xFF292935),
    incomeBg = Color(0xFF0D231A),
    incomeBorder = Color(0xFF1A4634),
    incomeBadge = Color(0xFF153D2C),
    incomeAccent = Color(0xFF34D399),
    spendBg = Color(0xFF291614),
    spendBorder = Color(0xFF4F2723),
    spendBadge = Color(0xFF45211D),
    spendAccent = Color(0xFFFF7A6B),
    noteChipBg = Color(0xFF211D2E),
    noteChipAccent = Color(0xFFB79CFF),
    categoryChipBg = Color(0xFF20222E),
    categoryChipBorder = Color(0xFF303344),
    undoBg = Color(0xFF161920),
    undoBorder = Color(0xFF27342F),
    textPrimary = Color(0xFFF4F4F6),
    textMuted = Color(0xFF8E8E98),
    textTertiary = Color(0xFF60606B),
    keyRipple = Color.White.copy(alpha = 0.08f),
    sparkGold = Color(0xFFFBBF24),
)

private val LightKeypadPalette = KeypadPalette(
    bg = Color(0xFFF2F2F7),
    cardBg = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE0E0E8),
    surfacePill = Color(0xFFFFFFFF),
    surfacePillBorder = Color(0xFFE0E0E8),
    incomeBg = Color(0xFFE8F7EF),
    incomeBorder = Color(0xFFA7E3C4),
    incomeBadge = Color(0xFFCDEFD9),
    incomeAccent = Color(0xFF059669),
    spendBg = Color(0xFFFCECE9),
    spendBorder = Color(0xFFF3B7AE),
    spendBadge = Color(0xFFFAD7D1),
    spendAccent = Color(0xFFDC2626),
    noteChipBg = Color(0xFFF2ECFF),
    noteChipAccent = Color(0xFF7C3AED),
    categoryChipBg = Color(0xFFF1F3FA),
    categoryChipBorder = Color(0xFFDDE2EE),
    undoBg = Color(0xFFFFFFFF),
    undoBorder = Color(0xFFD5E9DF),
    textPrimary = Color(0xFF1C1C1E),
    textMuted = Color(0xFF636366),
    textTertiary = Color(0xFF8E8E93),
    keyRipple = Color.Black.copy(alpha = 0.05f),
    sparkGold = Color(0xFFF59E0B),
)

private data class SavedBannerState(
    val savedId: Long,
    val amountMinor: Long,
    val categoryName: String,
    val type: TransactionType,
    val currency: String,
    val undoSnapshot: AddEditUiState,
)

private data class PillSparkSpec(
    val seed: Int,
    val targetType: TransactionType,
    val accentColor: Color,
    val secondaryColor: Color,
    val originOffset: Offset,
    val counterOffset: Offset,
)

/**
 * Interactive Apple-style Add-Transaction experience:
 * 1. Ready: Floating amount card centered between live Income (top) and Spend (bottom) dock pills
 * 2. Drag: Card tracks vertical drag toward Income or Spend, showing live budget impact preview
 * 3. Threshold hold & release: Target pill illuminates with haptic confirmation
 * 4. Card flies in: Card scales smoothly into the chosen dock pill
 * 5. Sparks · count up: Gold/accent sparks radiate across target pill while total smoothly counts up with ring halo
 * 6. Saved · Undo: Inline capsule banner with one-tap Undo restoring the entry onto the card
 */
@Composable
fun AmountKeypad(
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit = {},
    prefillNote: String? = null,
    viewModel: AddEditViewModel = org.koin.androidx.compose.koinViewModel(),
) {
    val context = LocalContext.current
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val palette = if (isDark) DarkKeypadPalette else LightKeypadPalette

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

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

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val saveThresholdPx = with(density) { 64.dp.toPx() }
    val returnSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    // Coordinates in root for exact fly-to-pill & spark/ring placement
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardRestCenterY by remember { mutableFloatStateOf(0f) }
    var incomePillCenterY by remember { mutableFloatStateOf(0f) }
    var spendPillCenterY by remember { mutableFloatStateOf(0f) }
    var incomeCounterCenter by remember { mutableStateOf(Offset.Zero) }
    var spendCounterCenter by remember { mutableStateOf(Offset.Zero) }
    var incomePillCenter by remember { mutableStateOf(Offset.Zero) }
    var spendPillCenter by remember { mutableStateOf(Offset.Zero) }

    // Drag & flight physics states
    val dragOffset = remember { Animatable(0f) }
    val flyShrink = remember { Animatable(0f) }
    val forceCardReveal = remember { Animatable(0f) }
    val cardOpacity = remember { Animatable(1f) }
    var saving by remember { mutableStateOf(false) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    // Count-up override state so pill numbers roll smoothly 0..1 on save
    var incomeAnimActive by remember { mutableStateOf(false) }
    var incomeAnimFrom by remember { mutableLongStateOf(0L) }
    var incomeAnimDelta by remember { mutableLongStateOf(0L) }
    val incomeCountProgress = remember { Animatable(0f) }

    var spendAnimActive by remember { mutableStateOf(false) }
    var spendAnimFrom by remember { mutableLongStateOf(0L) }
    var spendAnimDelta by remember { mutableLongStateOf(0L) }
    val spendCountProgress = remember { Animatable(0f) }

    var sparkSeed by remember { mutableIntStateOf(0) }
    var activeSpark by remember { mutableStateOf<PillSparkSpec?>(null) }
    val sparkProgress = remember { Animatable(0f) }

    // Sub-sheets & inline feedback
    var errorHint by remember { mutableStateOf<String?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showNoteSheet by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf<SavedBannerState?>(null) }

    LaunchedEffect(Unit) {
        viewModel.startNew(TransactionType.EXPENSE)
    }

    LaunchedEffect(state.amountText) {
        val amountOk = (Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L) > 0L
        if (amountOk) errorHint = null
    }

    // Auto-dismiss inline "Saved · Undo" toast after 3.8s unless replaced/undone
    LaunchedEffect(savedBanner?.savedId) {
        val currentId = savedBanner?.savedId ?: return@LaunchedEffect
        delay(3800)
        if (savedBanner?.savedId == currentId) {
            savedBanner = null
        }
    }

    BackHandler(onBack = onDismiss)

    val displayedIncomeMinor = if (incomeAnimActive) {
        incomeAnimFrom + (incomeAnimDelta * incomeCountProgress.value).roundToLong()
    } else {
        monthIncome
    }
    val displayedSpendMinor = if (spendAnimActive) {
        spendAnimFrom + (spendAnimDelta * spendCountProgress.value).roundToLong()
    } else {
        monthExpense
    }

    val enteredMinor = Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L
    val currentDrag = dragOffset.value
    val isDraggingUp = currentDrag < -6f
    val isDraggingDown = currentDrag > 6f

    val upMax = if (cardRestCenterY > 0f && incomePillCenterY > 0f) {
        (cardRestCenterY - incomePillCenterY).coerceAtLeast(saveThresholdPx * 1.4f)
    } else with(density) { 140.dp.toPx() }
    val downMax = if (spendPillCenterY > 0f && cardRestCenterY > 0f) {
        (spendPillCenterY - cardRestCenterY).coerceAtLeast(saveThresholdPx * 1.4f)
    } else with(density) { 140.dp.toPx() }
    val extraOvershootPx = with(density) { 78.dp.toPx() }

    val pullUpFraction = if (isDraggingUp) (abs(currentDrag) / saveThresholdPx).coerceIn(0f, 1.3f) else 0f
    val pullDownFraction = if (isDraggingDown) (abs(currentDrag) / saveThresholdPx).coerceIn(0f, 1.3f) else 0f
    val dragProgress = maxOf(pullUpFraction, pullDownFraction)
    val isThresholdMet = abs(currentDrag) >= saveThresholdPx

    // Effective preview side tracks active drag direction, otherwise state.type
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
        }
    }

    fun commit(saveType: TransactionType) {
        if (saving) return
        val amountMinor = Money.parseToMinor(state.amountText, state.homeCurrency) ?: 0L
        if (amountMinor <= 0L) {
            errorHint = "Enter an amount first, then flick to save"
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

        val startFromMinor = if (saveType == TransactionType.INCOME) monthIncome else monthExpense
        val targetCenterY = if (saveType == TransactionType.INCOME) incomePillCenterY else spendPillCenterY
        val targetDy = if (cardRestCenterY > 0f && targetCenterY > 0f) {
            targetCenterY - cardRestCenterY
        } else {
            if (saveType == TransactionType.INCOME) -upMax else downMax
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        scope.launch {
            // 1. Activate initial frozen pre-save counter before Room writes
            if (saveType == TransactionType.INCOME) {
                incomeAnimFrom = startFromMinor
                incomeAnimDelta = amountMinor
                incomeCountProgress.snapTo(0f)
                incomeAnimActive = true
            } else {
                spendAnimFrom = startFromMinor
                spendAnimDelta = amountMinor
                spendCountProgress.snapTo(0f)
                spendAnimActive = true
            }

            // 2. Step 4: Card materializes (if tapped) & flies smoothly into target pill
            if (!reduceMotion) {
                forceCardReveal.animateTo(1f, tween(70, easing = FastOutSlowInEasing))
                val flyJob = launch { dragOffset.animateTo(targetDy, tween(210, easing = FastOutSlowInEasing)) }
                val shrinkJob = launch { flyShrink.animateTo(1f, tween(210, easing = FastOutSlowInEasing)) }
                flyJob.join()
                shrinkJob.join()
            } else {
                flyShrink.snapTo(1f)
            }

            // 3. Persist to database & launch Step 5: Sparks + Ring + Count-Up
            val saveDeferred = CompletableDeferred<Long>()
            viewModel.save(overrideType = saveType) { id ->
                saveDeferred.complete(id)
                onSaved(id)
            }

            val targetCounterRoot = if (saveType == TransactionType.INCOME) incomeCounterCenter else spendCounterCenter
            val targetPillRoot = if (saveType == TransactionType.INCOME) incomePillCenter else spendPillCenter
            val originRoot = if (targetPillRoot != Offset.Zero) {
                Offset(
                    x = (targetPillRoot.x + targetCounterRoot.x) * 0.52f,
                    y = targetPillRoot.y,
                )
            } else targetCounterRoot

            sparkSeed++
            val pillAccent = if (saveType == TransactionType.INCOME) palette.incomeAccent else palette.spendAccent
            activeSpark = PillSparkSpec(
                seed = sparkSeed,
                targetType = saveType,
                accentColor = palette.sparkGold,
                secondaryColor = pillAccent,
                originOffset = originRoot - rootOrigin,
                counterOffset = targetCounterRoot - rootOrigin,
            )

            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

            if (!reduceMotion) {
                sparkProgress.snapTo(0f)
                val sparkJob = launch { sparkProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing)) }
                val countJob = launch {
                    if (saveType == TransactionType.INCOME) {
                        incomeCountProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    } else {
                        spendCountProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    }
                }
                countJob.join()
                delay(80)
                if (saveType == TransactionType.INCOME) incomeAnimActive = false else spendAnimActive = false

                // 4. Step 6: Show Saved · Undo capsule & gently respawn fresh open amount block
                cardOpacity.snapTo(0f)
                dragOffset.snapTo(0f)
                flyShrink.snapTo(0f)
                forceCardReveal.snapTo(0f)
                viewModel.resetForNextEntry(defaultType = TransactionType.EXPENSE)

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
                cardOpacity.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                sparkJob.join()
            } else {
                if (saveType == TransactionType.INCOME) incomeAnimActive = false else spendAnimActive = false
                dragOffset.snapTo(0f)
                flyShrink.snapTo(0f)
                forceCardReveal.snapTo(0f)
                val finalSavedId = saveDeferred.await()
                viewModel.resetForNextEntry(defaultType = TransactionType.EXPENSE)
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

    fun nudgeForSideSwitch(targetSide: TransactionType) {
        if (saving) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.onTypeChange(targetSide)
        if (!reduceMotion) {
            scope.launch {
                val nudgePx = with(density) { (if (targetSide == TransactionType.INCOME) -14.dp else 14.dp).toPx() }
                dragOffset.animateTo(nudgePx, tween(130, easing = FastOutSlowInEasing))
                dragOffset.animateTo(0f, returnSpring)
            }
        }
    }

    val keypadBackdropState = rememberLiquidBackdropSourceState()

    ProvideAuroraBackdrop(keypadBackdropState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassScreenBackground(palette.bg))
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
                    .padding(bottom = 10.dp),
            ) {
                // ── Top Bar: Close button (left) & Date Stepper (right) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ClosePill(
                        palette = palette,
                        onClick = onDismiss,
                    )

                    DateStepperCapsule(
                        date = state.date,
                        enabled = !saving,
                        palette = palette,
                        onPrevDay = { viewModel.onDateChange(state.date.minusDays(1)) },
                        onNextDay = { viewModel.onDateChange(state.date.plusDays(1)) },
                        onResetToday = { viewModel.onDateChange(LocalDate.now()) },
                    )
                }

                Spacer(Modifier.height(4.dp))

                // ── Top Dock Capsule: INCOME ──
                val incomeHighlight = if (isDraggingUp) pullUpFraction.coerceIn(0f, 1f) else 0f
                val incomeDimAlpha by animateFloatAsState(
                    targetValue = if (isDraggingDown) (1f - 0.68f * pullDownFraction.coerceAtMost(1f)).coerceIn(0.32f, 1f) else 1f,
                    animationSpec = tween(140),
                    label = "incomeDim",
                )
                val incomeScale by animateFloatAsState(
                    targetValue = 1f + (0.04f * incomeHighlight),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "incomePillScale",
                )
                val incomeSubtitle = remember(enteredMinor, monthBudget, monthExpense, state.homeCurrency) {
                    if (monthBudget != null) {
                        val nextLeft = (monthBudget!! - monthExpense) + enteredMinor
                        "Raises what's left to ${Money.formatMinorWhole(nextLeft, state.homeCurrency)}"
                    } else {
                        "Adds ${Money.formatMinorWhole(enteredMinor, state.homeCurrency)} this month"
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .graphicsLayer { alpha = incomeDimAlpha },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                incomePillCenterY = pos.y + coords.size.height / 2f
                                incomePillCenter = Offset(pos.x + coords.size.width / 2f, incomePillCenterY)
                            }
                            .graphicsLayer {
                                scaleX = incomeScale
                                scaleY = incomeScale
                            },
                    ) {
                        DockTargetPill(
                            title = "Income",
                            amountText = Money.formatMinorCompact(displayedIncomeMinor, state.homeCurrency),
                            isIncome = true,
                            isSelected = previewType == TransactionType.INCOME,
                            highlightStrength = incomeHighlight,
                            palette = palette,
                            onCounterPositioned = { center -> incomeCounterCenter = center },
                            onClick = {
                                if (enteredMinor > 0L) {
                                    commit(TransactionType.INCOME)
                                } else {
                                    nudgeForSideSwitch(TransactionType.INCOME)
                                }
                            },
                        )
                    }

                    PillImpactSubtitle(
                        visible = enteredMinor > 0L,
                        text = incomeSubtitle,
                        color = palette.textMuted,
                    )
                }

                // ── Center Stage: Borderless Open Block at Rest -> Floating Card on Drag/Flight ──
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
                    val flyT = flyShrink.value
                    val dragStretchRatio = if (isDraggingUp) {
                        (abs(currentDrag) / upMax).coerceIn(0f, 1.05f)
                    } else if (isDraggingDown) {
                        (abs(currentDrag) / downMax).coerceIn(0f, 1.05f)
                    } else 0f

                    val revealPx = with(density) { 14.dp.toPx() }
                    val dragReveal = (abs(currentDrag) / revealPx).coerceIn(0f, 1f)
                    val cardReveal = maxOf(dragReveal, forceCardReveal.value).coerceIn(0f, 1f)

                    // Flat scaling during drag (1f -> ~0.80f), then zooms straight into dock capsule on release.
                    val dragScale = 1f - 0.20f * dragStretchRatio.coerceIn(0f, 1f)
                    val cardScale = dragScale * (1f - 0.72f * flyT)
                    val cardAlpha = (cardOpacity.value * (1f - flyT)).coerceIn(0f, 1f)

                    val glassBaseTint = if (isDark) Color(0xFF141822) else Color(0xFFFFFFFF)
                    val cardTint = when {
                        isDraggingUp -> lerp(glassBaseTint, palette.incomeAccent, 0.36f * pullUpFraction.coerceAtMost(1f))
                        isDraggingDown -> lerp(glassBaseTint, palette.spendAccent, 0.36f * pullDownFraction.coerceAtMost(1f))
                        else -> glassBaseTint
                    }
                    val solidCardBg = when {
                        isDraggingUp -> lerp(palette.cardBg, palette.incomeBg, pullUpFraction.coerceAtMost(1f) * 0.45f)
                        isDraggingDown -> lerp(palette.cardBg, palette.spendBg, pullDownFraction.coerceAtMost(1f) * 0.45f)
                        else -> palette.cardBg
                    }
                    val activeCardBorderColor = when {
                        isDraggingUp && isThresholdMet -> palette.incomeAccent.copy(alpha = 0.65f)
                        isDraggingDown && isThresholdMet -> palette.spendAccent.copy(alpha = 0.65f)
                        else -> palette.cardBorder
                    }

                    val cardShape = RoundedCornerShape(24.dp)
                    val helperPrompt = when {
                        isDraggingUp && isThresholdMet -> "Let go to log income"
                        isDraggingDown && isThresholdMet -> "Let go to log spending"
                        isDraggingUp -> "Keep dragging up"
                        isDraggingDown -> "Keep dragging down"
                        else -> ""
                    }
                    val helperColor = when {
                        isDraggingUp && isThresholdMet -> palette.incomeAccent
                        isDraggingDown && isThresholdMet -> palette.spendAccent
                        else -> palette.textMuted
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 328.dp)
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                translationY = currentDrag
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            }
                            .pointerInput(upMax, downMax, enteredMinor, saving) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        if (!saving) thresholdCrossed = false
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        if (saving) return@detectVerticalDragGestures
                                        change.consume()
                                        scope.launch {
                                            val cur = dragOffset.value
                                            val resistance = if (enteredMinor <= 0L) 0.38f else 1f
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
                                        val wasCrossed = thresholdCrossed
                                        thresholdCrossed = false
                                        when {
                                            enteredMinor <= 0L -> {
                                                if (abs(dy) > 20f) {
                                                    errorHint = "Type an amount first, then flick to save"
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                scope.launch { dragOffset.animateTo(0f, returnSpring) }
                                            }
                                            dy <= -saveThresholdPx || (wasCrossed && dy < -saveThresholdPx * 0.8f) ->
                                                commit(TransactionType.INCOME)
                                            dy >= saveThresholdPx || (wasCrossed && dy > saveThresholdPx * 0.8f) ->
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
                        // Card background materializes cleanly ONLY during drag/flight (invisible at rest!)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = cardReveal }
                                .then(
                                    if (isGlass) {
                                        Modifier.liquidGlass(
                                            shape = cardShape,
                                            borderWidth = 1.dp,
                                            tintOverride = cardTint,
                                            includeDepthShadow = false,
                                        )
                                    } else {
                                        Modifier
                                            .shadow(
                                                elevation = if (isDark) 16.dp else 10.dp,
                                                shape = cardShape,
                                                ambientColor = Color.Black.copy(alpha = 0.45f),
                                                spotColor = Color.Black.copy(alpha = 0.50f),
                                            )
                                            .clip(cardShape)
                                            .background(solidCardBg)
                                            .border(0.9.dp, activeCardBorderColor, cardShape)
                                    },
                                ),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // 1. Fixed-height drag action header (invisible at rest so numbers never shift)
                            Box(
                                modifier = Modifier
                                    .height(16.dp)
                                    .graphicsLayer { alpha = cardReveal },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (helperPrompt.isNotEmpty()) {
                                    Text(
                                        text = helperPrompt,
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isThresholdMet) FontWeight.SemiBold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = helperColor,
                                    )
                                }
                            }

                            // 2. Hero Numeric Display (₹ bottom-aligned next to crisp bold figure)
                            val digitCount = state.amountText.length
                            val amountSize = when {
                                digitCount >= 9 -> 44.sp
                                digitCount >= 7 -> 54.sp
                                digitCount >= 5 -> 62.sp
                                else -> 70.sp
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = currencySymbol(state.homeCurrency),
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = (amountSize.value * 0.40f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (state.amountText.isEmpty()) palette.textTertiary else palette.textMuted,
                                    modifier = Modifier.padding(bottom = 11.dp, end = 4.dp),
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
                                    color = if (state.amountText.isEmpty()) palette.textTertiary else palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            // 3. Selected Category Capsule Pill (supports Income OR Expense selection)
                            val pickedCat = if (previewType == state.type && state.categoryId != null) {
                                activeCategories.firstOrNull { it.id == state.categoryId }
                            } else {
                                displayCategory
                            } ?: displayCategory
                            val defaultCatId = AddEditViewModel.defaultCategoryId(previewType)
                            val catColor = CategoryColors.tileColor(
                                categoryId = pickedCat?.id ?: defaultCatId,
                                iconKey = pickedCat?.icon,
                                categoryName = pickedCat?.name,
                            )
                            val catLabel = pickedCat?.name
                                ?: if (previewType == TransactionType.INCOME) "Income" else "Miscellaneous"

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glassSurfaceColor(palette.categoryChipBg),
                                    border = if (isGlass) null else BorderStroke(0.75.dp, palette.categoryChipBorder),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .liquidGlass(CircleShape, borderWidth = 0.75.dp, includeDepthShadow = false)
                                        .clip(CircleShape)
                                        .clickable(enabled = !saving) { showCategoryPicker = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(catColor),
                                        )
                                        Text(
                                            text = catLabel,
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Choose category",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = previewType == TransactionType.EXPENSE) {
                                    val oneOffActive = state.isOneOff
                                    val oneOffAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                                    val oneOffBg = if (oneOffActive) {
                                        oneOffAccent.copy(alpha = if (isDark) 0.18f else 0.14f)
                                    } else {
                                        palette.surfacePill
                                    }
                                    val oneOffBorder = if (oneOffActive) {
                                        oneOffAccent.copy(alpha = 0.55f)
                                    } else {
                                        palette.surfacePillBorder
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = glassSurfaceColor(oneOffBg),
                                        border = if (isGlass) null else BorderStroke(0.75.dp, oneOffBorder),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .liquidGlass(
                                                shape = CircleShape,
                                                borderWidth = 0.75.dp,
                                                tintOverride = if (oneOffActive) oneOffAccent.copy(alpha = 0.24f) else null,
                                                includeDepthShadow = false,
                                            )
                                            .clip(CircleShape)
                                            .clickable(enabled = !saving) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setOneOff(!oneOffActive)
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
                                                            Modifier.background(oneOffAccent)
                                                        } else {
                                                            Modifier.border(1.25.dp, palette.textMuted.copy(alpha = 0.7f), CircleShape)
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
                                                color = if (oneOffActive) oneOffAccent else palette.textMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Compact Note Pills Row (+ Note + reusable recent/saved notes with category dots)
                            val topQuickNotes = activeMessages.take(6)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val isListedNote = topQuickNotes.any {
                                    it.message.equals(state.note, ignoreCase = true)
                                }
                                val hasCustomActive = state.note.isNotBlank() && !isListedNote

                                item {
                                    Surface(
                                        shape = CircleShape,
                                        color = glassSurfaceColor(
                                            if (hasCustomActive) palette.noteChipBg
                                            else palette.surfacePill,
                                        ),
                                        border = if (isGlass) {
                                            null
                                        } else {
                                            BorderStroke(
                                                0.75.dp,
                                                if (hasCustomActive) palette.noteChipAccent.copy(alpha = 0.55f)
                                                else palette.surfacePillBorder,
                                            )
                                        },
                                        modifier = Modifier
                                            .height(30.dp)
                                            .liquidGlass(
                                                shape = CircleShape,
                                                borderWidth = 0.75.dp,
                                                tintOverride = if (hasCustomActive) {
                                                    palette.noteChipAccent.copy(alpha = 0.24f)
                                                } else null,
                                                includeDepthShadow = false,
                                            )
                                            .clip(CircleShape)
                                            .clickable(enabled = !saving) { showNoteSheet = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (hasCustomActive) Icons.Rounded.Edit else Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = palette.noteChipAccent,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = if (hasCustomActive) state.note else "Note",
                                                style = TextStyle(
                                                    fontFamily = InterFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (hasCustomActive) FontWeight.SemiBold else FontWeight.Medium,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                                color = if (hasCustomActive) palette.textPrimary else palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                val topCount = topQuickNotes.size
                                items(topCount) { index ->
                                    val item = topQuickNotes[index]
                                    val selected = state.note.equals(item.message, ignoreCase = true)
                                    val noteDotColor = CategoryColors.tileColor(
                                        categoryId = item.categoryId ?: defaultCatId,
                                        iconKey = null,
                                    )
                                    val selectedTint = if (previewType == TransactionType.INCOME) {
                                        palette.incomeAccent
                                    } else {
                                        palette.noteChipAccent
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = glassSurfaceColor(
                                            if (selected) palette.noteChipBg
                                            else palette.surfacePill,
                                        ),
                                        border = if (isGlass) {
                                            null
                                        } else {
                                            BorderStroke(
                                                0.75.dp,
                                                if (selected) selectedTint.copy(alpha = 0.60f)
                                                else palette.surfacePillBorder,
                                            )
                                        },
                                        modifier = Modifier
                                            .height(30.dp)
                                            .liquidGlass(
                                                shape = CircleShape,
                                                borderWidth = 0.75.dp,
                                                tintOverride = if (selected) selectedTint.copy(alpha = 0.26f) else null,
                                                includeDepthShadow = false,
                                            )
                                            .clip(CircleShape)
                                            .clickable(enabled = !saving) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.selectMessage(item)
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
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                ),
                                                color = if (selected) palette.textPrimary else palette.textMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Bottom Dock Capsule: SPEND ──
                val spendHighlight = if (isDraggingDown) pullDownFraction.coerceIn(0f, 1f) else 0f
                val spendDimAlpha by animateFloatAsState(
                    targetValue = if (isDraggingUp) (1f - 0.68f * pullUpFraction.coerceAtMost(1f)).coerceIn(0.32f, 1f) else 1f,
                    animationSpec = tween(140),
                    label = "spendDim",
                )
                val spendScale by animateFloatAsState(
                    targetValue = 1f + (0.04f * spendHighlight),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "spendPillScale",
                )
                val todayLocal = remember { LocalDate.now() }
                val daysRemaining = (todayLocal.lengthOfMonth() - todayLocal.dayOfMonth + 1).coerceAtLeast(1)
                val spendSubtitle = remember(
                    enteredMinor,
                    monthBudget,
                    monthExpense,
                    monthEverydayExpense,
                    daysRemaining,
                    state.homeCurrency,
                    state.isOneOff,
                ) {
                    val dayWord = if (daysRemaining == 1) "day" else "days"
                    when {
                        state.isOneOff -> "One-off · Excluded from everyday budget"
                        monthBudget != null -> {
                            val leftAfter = (monthBudget!! - monthEverydayExpense) - enteredMinor
                            if (leftAfter >= 0L) {
                                "Leaves ${Money.formatMinorWhole(leftAfter, state.homeCurrency)} for the next $daysRemaining $dayWord"
                            } else {
                                "Over monthly budget by ${Money.formatMinorWhole(-leftAfter, state.homeCurrency)}"
                            }
                        }
                        else -> "Raises spent to ${Money.formatMinorWhole(monthExpense + enteredMinor, state.homeCurrency)}"
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .graphicsLayer { alpha = spendDimAlpha },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                spendPillCenterY = pos.y + coords.size.height / 2f
                                spendPillCenter = Offset(pos.x + coords.size.width / 2f, spendPillCenterY)
                            }
                            .graphicsLayer {
                                scaleX = spendScale
                                scaleY = spendScale
                            },
                    ) {
                        DockTargetPill(
                            title = "Spend",
                            amountText = Money.formatMinorCompact(displayedSpendMinor, state.homeCurrency),
                            isIncome = false,
                            isSelected = previewType == TransactionType.EXPENSE,
                            highlightStrength = spendHighlight,
                            palette = palette,
                            onCounterPositioned = { center -> spendCounterCenter = center },
                            onClick = {
                                if (enteredMinor > 0L) {
                                    commit(TransactionType.EXPENSE)
                                } else {
                                    nudgeForSideSwitch(TransactionType.EXPENSE)
                                }
                            },
                        )
                    }

                    PillImpactSubtitle(
                        visible = enteredMinor > 0L,
                        text = spendSubtitle,
                        color = palette.textMuted,
                    )
                }

                Spacer(Modifier.height(4.dp))

                // ── Borderless Keypad ──
                val fractionDigits = Money.defaultFractionDigits(state.homeCurrency)
                Keypad(
                    enabled = !saving,
                    palette = palette,
                    onDigit = { d ->
                        savedBanner = null
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.onAmountChange(state.amountText + d)
                    },
                    onDot = {
                        if (fractionDigits > 0 && !state.amountText.contains('.')) {
                            savedBanner = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onAmountChange(if (state.amountText.isEmpty()) "0." else state.amountText + ".")
                        }
                    },
                    onBackspace = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.onAmountChange(state.amountText.dropLast(1))
                    },
                )

                // ── Step 6 Footer: Hint OR Inline "Saved · Undo" Capsule ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = savedBanner,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "footerSaveState",
                    ) { banner ->
                        if (banner != null) {
                            val formattedSaved = Money.formatMinorCompact(banner.amountMinor, banner.currency)
                            val undoAccent = palette.incomeAccent
                            Surface(
                                shape = CircleShape,
                                color = glassSurfaceColor(palette.undoBg),
                                border = if (isGlass) null else BorderStroke(0.85.dp, palette.undoBorder),
                                shadowElevation = if (isDark || isGlass) 0.dp else 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .liquidGlass(CircleShape, borderWidth = 0.85.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = undoAccent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Saved $formattedSaved · ${banner.categoryName}",
                                            style = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Text(
                                        text = "Undo",
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        color = undoAccent,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val target = banner
                                                savedBanner = null
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.undoSavedTransaction(
                                                    savedId = target.savedId,
                                                    restoredState = target.undoSnapshot,
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        } else {
                            val defaultCaption = if (enteredMinor > 0L) {
                                "Flick up for income, down for spend, or tap a total"
                            } else {
                                "Flick the amount up for income, down for spend"
                            }
                            Text(
                                text = errorHint ?: defaultCaption,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (errorHint != null) FontWeight.Medium else FontWeight.Normal,
                                ),
                                color = if (errorHint != null) palette.spendAccent else palette.textTertiary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // ── Step 5 Overlay: Unclipped Pill Sparks + Count-Up Glow Ring ──
            val currentSpark = activeSpark
            if (currentSpark != null && sparkProgress.value in 0.001f..0.999f) {
                PillSparksAndRingOverlay(
                    spec = currentSpark,
                    progress = sparkProgress.value,
                )
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            viewModel = viewModel,
            initialType = previewType,
            selectedCategoryId = state.categoryId,
            onDismiss = { showCategoryPicker = false },
            onPicked = { pickedId, pickedType ->
                showCategoryPicker = false
                viewModel.selectCategoryForType(pickedId, pickedType)
            },
        )
    }

    if (showNoteSheet) {
        QuickNoteSheet(
            currentNote = state.note,
            activeType = previewType,
            savedNotes = activeMessages,
            palette = palette,
            onDismiss = { showNoteSheet = false },
            onApplyCustomNote = { text ->
                showNoteSheet = false
                if (text.isBlank()) {
                    viewModel.onNoteChange("")
                } else {
                    viewModel.addCustomMessage(text)
                }
            },
            onSelectExistingNote = { item ->
                showNoteSheet = false
                viewModel.selectMessage(item)
            },
        )
    }
}

@Composable
private fun DockTargetPill(
    title: String,
    amountText: String,
    isIncome: Boolean,
    isSelected: Boolean,
    highlightStrength: Float,
    palette: KeypadPalette,
    onCounterPositioned: (Offset) -> Unit,
    onClick: () -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    val isDark = MoneyishTheme.colors.background.luminance() < 0.5f

    val accent = if (isIncome) palette.incomeAccent else palette.spendAccent
    val baseBg = if (isIncome) palette.incomeBg else palette.spendBg
    val baseBorder = if (isIncome) palette.incomeBorder else palette.spendBorder
    val badgeBg = if (isIncome) palette.incomeBadge else palette.spendBadge

    val animatedBg by animateColorAsState(
        targetValue = lerp(baseBg, accent.copy(alpha = if (isDark) 0.30f else 0.22f), highlightStrength),
        animationSpec = tween(140),
        label = "pillBg",
    )
    val animatedBorder by animateColorAsState(
        targetValue = lerp(
            if (isSelected) accent.copy(alpha = 0.50f) else baseBorder,
            accent,
            highlightStrength,
        ),
        animationSpec = tween(140),
        label = "pillBorder",
    )

    val pillShape = CircleShape
    val glassBase = if (isDark) Color(0xFF141822) else Color(0xFFFFFFFF)
    val glassTint = lerp(
        glassBase,
        accent,
        if (isDark) (0.28f + 0.36f * highlightStrength) else (0.16f + 0.24f * highlightStrength),
    )

    val glowModifier = if (highlightStrength > 0.05f && !isGlass) {
        Modifier.shadow(
            elevation = (14f * highlightStrength).dp,
            shape = pillShape,
            ambientColor = accent,
            spotColor = accent,
        )
    } else {
        Modifier
    }

    Surface(
        shape = pillShape,
        color = if (isGlass) Color.Transparent else animatedBg,
        border = if (isGlass && highlightStrength < 0.1f && !isSelected) {
            null
        } else {
            BorderStroke((0.85f + 0.65f * highlightStrength).dp, animatedBorder)
        },
        modifier = glowModifier
            .liquidGlass(
                shape = pillShape,
                borderWidth = (0.85f + 0.65f * highlightStrength).dp,
                tintOverride = glassTint,
                includeDepthShadow = false,
            )
            .clip(pillShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
            }

            Text(
                text = title,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = palette.textPrimary,
            )

            Text(
                text = amountText,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = accent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        val p = coords.positionInRoot()
                        onCounterPositioned(
                            Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f),
                        )
                    },
            )
        }
    }
}

@Composable
private fun PillImpactSubtitle(
    visible: Boolean,
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DateStepperCapsule(
    date: LocalDate,
    enabled: Boolean,
    palette: KeypadPalette,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onResetToday: () -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    val today = remember { LocalDate.now() }
    val canAdvance = date < today
    val label = if (date == today) "Today" else date.format(KeycapsDateFormat)

    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(palette.surfacePill),
        border = if (isGlass) null else BorderStroke(0.75.dp, palette.surfacePillBorder),
        modifier = Modifier
            .height(36.dp)
            .liquidGlass(CircleShape, borderWidth = 0.75.dp, includeDepthShadow = false),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onPrevDay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous day",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }

            Text(
                text = label,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = palette.textPrimary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = enabled && date != today, onClick = onResetToday)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled && canAdvance, onClick = onNextDay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next day",
                    tint = if (canAdvance) palette.textMuted else palette.textTertiary.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ClosePill(
    palette: KeypadPalette,
    onClick: () -> Unit,
) {
    val isGlass = LocalLiquidGlassEnabled.current
    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(palette.surfacePill),
        border = if (isGlass) null else BorderStroke(0.75.dp, palette.surfacePillBorder),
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
                tint = palette.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun Keypad(
    enabled: Boolean,
    palette: KeypadPalette,
    onDigit: (String) -> Unit,
    onDot: () -> Unit,
    onBackspace: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "⌫"),
        ).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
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
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        } else {
                            Text(
                                text = key,
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFeatureSettings = FEATURE_TABULAR_FIGURES,
                                ),
                                color = palette.textPrimary,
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

/**
 * Overlay rendering golden/accent sparks bursting across the target dock pill AND
 * a glowing circular halo pulsing cleanly around its rolling counter.
 */
@Composable
private fun PillSparksAndRingOverlay(
    spec: PillSparkSpec,
    progress: Float,
) {
    val grains = remember(spec.seed) {
        val rng = Random(spec.seed)
        List(28) { idx ->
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
        val gravityY = 22.dp.toPx() * t * t

        // 1. Sparks bursting across target pill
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
        }

        // 2. Halo highlight ring expanding around the right-side pill total
        if (spec.counterOffset != Offset.Zero) {
            val ringRadius = (18.dp + 18.dp * t).toPx()
            val ringAlpha = ((1f - t) * 0.9f).coerceIn(0f, 0.9f)
            drawCircle(
                color = spec.accentColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = spec.counterOffset,
                style = Stroke(width = 1.8.dp.toPx()),
            )
        }
    }
}

/**
 * Apple-style Custom Note & Old Note Reuse Sheet:
 * Allows typing a custom short note OR tapping any historical/saved note to reuse in one tap.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickNoteSheet(
    currentNote: String,
    activeType: TransactionType,
    savedNotes: List<MessageItem>,
    palette: KeypadPalette,
    onDismiss: () -> Unit,
    onApplyCustomNote: (String) -> Unit,
    onSelectExistingNote: (MessageItem) -> Unit,
) {
    val isDark = MoneyishTheme.colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val accent = if (activeType == TransactionType.INCOME) palette.incomeAccent else palette.noteChipAccent
    var noteInput by remember(currentNote) { mutableStateOf(currentNote) }
    val focusRequester = remember { FocusRequester() }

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
            solidBackground = palette.cardBg,
            solidBorderColor = palette.cardBorder,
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
                    ClosePill(palette = palette, onClick = onDismiss)
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(40) },
                    placeholder = {
                        Text(
                            text = if (activeType == TransactionType.INCOME) {
                                "e.g. Salary, Freelance, Refund..."
                            } else {
                                "e.g. Chai, Dinner with friends, Wifi..."
                            },
                            color = palette.textTertiary,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { onApplyCustomNote(noteInput) },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = palette.cardBorder,
                    ),
                    trailingIcon = {
                        if (noteInput.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear note",
                                tint = palette.textMuted,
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
                            color = palette.textMuted,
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
                                        else palette.noteChipBg,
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
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onApplyCustomNote(noteInput) },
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

/** Indian-grouping live format of keypad input ("1234567.5" -> "12,34,567.5"). */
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
 * Full "Pick a category" sheet supporting BOTH Spent (Expense) and Earned (Income) sides,
 * styled cleanly in Dark, Light, and Liquid Glass.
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
    val palette = if (isDark) DarkKeypadPalette else LightKeypadPalette
    var showNew by remember { mutableStateOf(false) }

    val expenses by viewModel.categoriesFor(TransactionType.EXPENSE)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomes by viewModel.categoriesFor(TransactionType.INCOME)
        .collectAsStateWithLifecycle(initialValue = emptyList())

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
            solidBackground = palette.cardBg,
            solidBorderColor = palette.cardBorder,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    ClosePill(palette = palette, onClick = onDismiss)
                }

                Text(
                    text = "SPENT",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                    color = palette.spendAccent,
                )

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
                                    isSelected = category.id == selectedCategoryId,
                                    accentColor = palette.spendAccent,
                                    onClick = { onPicked(category.id, TransactionType.EXPENSE) },
                                )
                            }
                        }
                        repeat(4 - rowList.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "EARNED",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    fontWeight = FontWeight.Bold,
                    color = palette.incomeAccent,
                )

                incomes.plus<CategoryEntity?>(null).chunked(4).forEach { rowList ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowList.forEach { category ->
                            if (category != null) {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    CategoryTile(
                                        name = category.name,
                                        categoryId = category.id,
                                        iconKey = category.icon,
                                        isSelected = category.id == selectedCategoryId,
                                        accentColor = palette.incomeAccent,
                                        onClick = { onPicked(category.id, TransactionType.INCOME) },
                                    )
                                }
                            } else {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.clickable { showNew = true },
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.5.dp, palette.incomeAccent),
                                            modifier = Modifier.size(56.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "+",
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = palette.incomeAccent,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "New",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.incomeAccent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        repeat(4 - rowList.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "Tip: pick a saved note and your category fills in automatically.",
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
            viewModel = viewModel,
            initialType = initialType,
            onDismiss = { showNew = false },
            onCreated = { newId, newType ->
                showNew = false
                onPicked(newId, newType)
            },
        )
    }
}

/** Icon tile in the picker: pastel rounded square + optional selection halo + centered name below. */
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
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tileBg,
            border = if (isSelected) BorderStroke(2.dp, accentColor) else null,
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

/**
 * New-category creator sheet cleanly integrated with Dark, Light, and Liquid Glass.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCategorySheet(
    viewModel: AddEditViewModel,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onCreated: (Long, TransactionType) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val palette = if (isDark) DarkKeypadPalette else LightKeypadPalette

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
    var selectedColorIndex by remember { mutableIntStateOf(2) }
    val selectedColor = colorOptions[selectedColorIndex].second
    val selectedColorName = colorOptions[selectedColorIndex].first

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
            solidBackground = palette.cardBg,
            solidBorderColor = palette.cardBorder,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.width(38.dp))
                    Text(
                        text = "NEW CATEGORY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                    )
                    ClosePill(palette = palette, onClick = onDismiss)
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

                Box(
                    modifier = Modifier.padding(top = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = selectedColor,
                        modifier = Modifier.size(92.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CategoryIcon(
                                categoryId = 0L,
                                iconKey = iconKey,
                                tint = CategoryColors.TileIconDark,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.ctaCream,
                        modifier = Modifier
                            .size(26.dp)
                            .align(Alignment.TopEnd),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = colors.onCtaCream,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }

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
                                    .size(if (selected) 36.dp else 28.dp)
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
                                onCreated(newId, type)
                            }
                        }
                    },
                    enabled = name.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.ctaCream,
                        contentColor = colors.onCtaCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Add category", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
