package com.aditya.moneyish.feature.home

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.design.LocalLiquidGlassEnabled
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.design.components.CategoryColorOption
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.design.components.CategoryIcon
import com.aditya.moneyish.core.design.components.CategoryIcons
import com.aditya.moneyish.core.design.components.LiquidGlassSheetSurface
import com.aditya.moneyish.core.design.components.glassSurfaceColor
import com.aditya.moneyish.core.design.components.liquidGlass
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Redesigned "New category" bottom sheet integrated with Dark, Light, and Liquid Glass themes.
 * - Compact Expense / Income segmented capsule
 * - Hero squircle preview with dynamic ambient radial glow & pencil edit badge
 * - Minimal centered underline input with live icon inference as you type
 * - Curved horizontal left-to-right & right-to-left scrollable color wheel with scroll tick haptics
 * - Collapsible "Existing categories (N)" footer
 * - Nested "Choose icon" sheet with search & contextual suggestions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCategorySheet(
    initialType: TransactionType,
    existingCategories: List<CategoryEntity>,
    onCreateCategory: (name: String, type: TransactionType, icon: String, onResult: (Long?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onCreated: (Long, TransactionType) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val sheetScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var type by remember { mutableStateOf(initialType) }
    var name by remember { mutableStateOf("") }
    var isNameFocused by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }

    var iconKey by remember { mutableStateOf("tag") }
    var hasManualIconOverride by remember { mutableStateOf(false) }
    var isAutoPickedIcon by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showExistingCategories by remember { mutableStateOf(false) }

    val colorOptions = CategoryColors.CREATOR_OPTIONS
    var selectedColorIndex by remember { mutableIntStateOf(CategoryColors.DEFAULT_CREATOR_INDEX) }
    val selectedOption = colorOptions[selectedColorIndex]
    val animatedCategoryColor by animateColorAsState(
        targetValue = selectedOption.color,
        animationSpec = tween(durationMillis = 220),
        label = "categoryHeroColor",
    )

    val filteredExisting = remember(existingCategories, type) {
        existingCategories.filter { it.type == type.name }
    }

    val submitCategory = {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            val combinedIconKey = "$iconKey:${selectedOption.token}"
            onCreateCategory(trimmed, type, combinedIconKey) { newId ->
                if (newId == null) {
                    duplicate = true
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCreated(newId, type)
                }
            }
        }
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
            solidBackground = colors.surface,
            solidBorderColor = colors.surfaceHigh,
            accentColor = animatedCategoryColor.copy(alpha = if (isDark) 0.55f else 0.32f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(sheetScrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 24.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: centered title + circular close pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(36.dp))
                    Text(
                        text = "New category",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    SheetCloseButton(
                        onClick = onDismiss,
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Compact Expense / Income capsule toggle
                CategoryTypeToggle(
                    selectedType = type,
                    isDark = isDark,
                    onSelectType = { nextType ->
                        if (type != nextType) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            type = nextType
                            duplicate = false
                        }
                    },
                )

                Spacer(Modifier.height(18.dp))

                // Hero squircle with ambient radial glow + pencil edit badge
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to animatedCategoryColor.copy(alpha = if (isDark) 0.34f else 0.24f),
                                0.55f to animatedCategoryColor.copy(alpha = if (isDark) 0.11f else 0.08f),
                                1.0f to Color.Transparent,
                                radius = size.minDimension * 0.52f,
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = animatedCategoryColor,
                            shadowElevation = if (isDark) 6.dp else 4.dp,
                            modifier = Modifier
                                .size(102.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .clickable {
                                    focusManager.clearFocus()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showIconPicker = true
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = iconKey,
                                    transitionSpec = {
                                        (fadeIn(tween(150)) togetherWith fadeOut(tween(120)))
                                    },
                                    label = "heroIconTransition",
                                ) { currentKey ->
                                    CategoryIcon(
                                        categoryId = 0L,
                                        iconKey = currentKey,
                                        tint = CategoryColors.TileIconDark,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }
                        }

                        // Pencil edit badge at top-right corner
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) colors.textPrimary else Color(0xFF1C1C1E),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable {
                                    focusManager.clearFocus()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showIconPicker = true
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Choose icon",
                                    tint = if (isDark) colors.background else Color(0xFFF6F6F8),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Centered minimal underline text input
                Column(
                    modifier = Modifier.fillMaxWidth(0.76f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (name.isEmpty()) {
                            Text(
                                text = "Category name",
                                style = TextStyle(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textTertiary,
                                    textAlign = TextAlign.Center,
                                ),
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { raw ->
                                val next = raw.take(24)
                                name = next
                                duplicate = false
                                if (next.isBlank()) {
                                    if (!hasManualIconOverride) {
                                        iconKey = "tag"
                                    }
                                    isAutoPickedIcon = false
                                    if (next.isEmpty()) {
                                        hasManualIconOverride = false
                                        iconKey = "tag"
                                    }
                                } else if (!hasManualIconOverride) {
                                    val inferred = CategoryIcons.autoPickKey(next)
                                    if (inferred != null) {
                                        iconKey = inferred
                                        isAutoPickedIcon = true
                                    } else {
                                        iconKey = "tag"
                                        isAutoPickedIcon = false
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(animatedCategoryColor),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isNameFocused = it.isFocused },
                        )
                    }

                    val underlineColor by animateColorAsState(
                        targetValue = when {
                            duplicate -> colors.spend
                            name.isNotBlank() || isNameFocused -> animatedCategoryColor.copy(alpha = 0.85f)
                            else -> colors.textTertiary.copy(alpha = 0.35f)
                        },
                        animationSpec = tween(180),
                        label = "nameUnderlineColor",
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(underlineColor, CircleShape),
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Contextual helper / error caption
                val captionText = when {
                    duplicate -> "That category already exists"
                    isAutoPickedIcon -> "Icon picked from your name. Tap the pencil to change it."
                    hasManualIconOverride -> "Tap the pencil to change the icon."
                    else -> "The icon appears as you type"
                }
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = if (duplicate) colors.spend else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                Spacer(Modifier.height(22.dp))

                // Curved left-to-right & right-to-left horizontal scrollable color picker
                ArcColorCarousel(
                    colorOptions = colorOptions,
                    initialIndex = CategoryColors.DEFAULT_CREATOR_INDEX,
                    isDark = isDark,
                    onColorSelected = { selectedColorIndex = it },
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = selectedOption.label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "Swipe to change colour",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.textTertiary,
                )

                Spacer(Modifier.height(24.dp))

                // Full-width capsule CTA
                val isEnabled = name.isNotBlank()
                Button(
                    onClick = submitCategory,
                    enabled = isEnabled,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = animatedCategoryColor,
                        contentColor = CategoryColors.TileIconDark,
                        disabledContainerColor = if (isGlass) {
                            colors.surfaceHigh.copy(alpha = if (isDark) 0.45f else 0.70f)
                        } else {
                            colors.surfaceHigh
                        },
                        disabledContentColor = colors.textTertiary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text(
                        text = "Add category",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Collapsible "Existing categories (N)" footer
                val chevronRotation by animateFloatAsState(
                    targetValue = if (showExistingCategories) 180f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "existingChevron",
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = !showExistingCategories
                            showExistingCategories = next
                            if (next) {
                                coroutineScope.launch {
                                    sheetScrollState.animateScrollTo(sheetScrollState.maxValue + 240)
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Existing categories (${filteredExisting.size})",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textSecondary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (showExistingCategories) "Collapse" else "Expand",
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }

                AnimatedVisibility(
                    visible = showExistingCategories,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filteredExisting.forEach { cat ->
                            val tileBg = CategoryColors.tileColor(cat.id, cat.icon, cat.name)
                            Surface(
                                shape = CircleShape,
                                color = glassSurfaceColor(colors.surfaceHigh),
                                border = if (isGlass) {
                                    null
                                } else {
                                    BorderStroke(
                                        0.75.dp,
                                        if (isDark) Color(0xFF2B2B36) else colors.surfaceHigh,
                                    )
                                },
                                modifier = Modifier.liquidGlass(
                                    shape = CircleShape,
                                    borderWidth = 0.75.dp,
                                    includeDepthShadow = false,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 6.dp,
                                        end = 12.dp,
                                        top = 5.dp,
                                        bottom = 5.dp,
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(tileBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CategoryIcon(
                                            categoryId = cat.id,
                                            iconKey = cat.icon,
                                            tint = CategoryColors.TileIconDark,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIconPicker) {
        ChooseIconSheet(
            categoryName = name,
            currentIconKey = iconKey,
            accentColor = selectedOption.color,
            isDark = isDark,
            onSelectIcon = { chosenKey ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                iconKey = chosenKey
                hasManualIconOverride = true
                isAutoPickedIcon = false
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false },
        )
    }
}

/**
 * Circular-arc horizontal scrollable color carousel.
 * Supports smooth left-to-right and right-to-left swipes, flings, snapping, tap-to-center,
 * and crisp haptic ticks as each color passes the center selection ring.
 */
@Composable
private fun ArcColorCarousel(
    colorOptions: List<CategoryColorOption>,
    initialIndex: Int,
    isDark: Boolean,
    onColorSelected: (Int) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val colorCount = colorOptions.size
    val loopMultiplier = 1000
    val totalVirtualItems = colorCount * loopMultiplier
    val startVirtualIndex = (loopMultiplier / 2) * colorCount + initialIndex

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startVirtualIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val itemWidth = 56.dp
    val baseDotSize = 38.dp
    val topCenterY = 28.dp
    val arcRadiusPx = with(density) { 315.dp.toPx() }
    val topCenterYPx = with(density) { topCenterY.toPx() }
    val ringGapPx = with(density) { 26.dp.toPx() }

    val centeredVirtualIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
            layoutInfo.visibleItemsInfo.minByOrNull {
                abs((it.offset + it.size / 2f) - viewportCenter)
            }?.index ?: startVirtualIndex
        }
    }

    val currentColorIndex = ((centeredVirtualIndex % colorCount) + colorCount) % colorCount
    val activeColor = colorOptions[currentColorIndex].color

    LaunchedEffect(listState) {
        snapshotFlow { centeredVirtualIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { virtualIdx ->
                val idx = ((virtualIdx % colorCount) + colorCount) % colorCount
                onColorSelected(idx)
                val performed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                if (!performed) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHalfWidthPx = (maxWidthPx / 2f).coerceAtLeast(1f)
        val sidePadding = ((maxWidth - itemWidth) / 2f).coerceAtLeast(0.dp)

        // Subtle curved track arc behind dots (leaves clean gap inside the center selection ring
        // so it stays spotless on Dark, Light, and Liquid Glass surfaces without needing an opaque mask)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val trackBrush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.12f to colors.textTertiary.copy(alpha = if (isDark) 0.28f else 0.34f),
                0.88f to colors.textTertiary.copy(alpha = if (isDark) 0.28f else 0.34f),
                1.0f to Color.Transparent,
            )
            val stroke = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
            val stepPx = 6f

            fun buildArcSegment(startX: Float, endX: Float): Path {
                val path = Path()
                if (endX <= startX) return path
                var x = startX
                var started = false
                while (x <= endX) {
                    val y = topCenterYPx + computeArcDropPx(x - centerX, arcRadiusPx)
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else {
                        path.lineTo(x, y)
                    }
                    x += stepPx
                }
                val finalY = topCenterYPx + computeArcDropPx(endX - centerX, arcRadiusPx)
                path.lineTo(endX, finalY)
                return path
            }

            val leftEnd = (centerX - ringGapPx).coerceAtLeast(0f)
            val rightStart = (centerX + ringGapPx).coerceAtMost(size.width)
            drawPath(path = buildArcSegment(0f, leftEnd), brush = trackBrush, style = stroke)
            drawPath(path = buildArcSegment(rightStart, size.width), brush = trackBrush, style = stroke)
        }

        // Fixed center selection ring anchored at topCenterY
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topCenterY - 27.dp)
                .size(54.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Outer soft halo tinted with active color
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(activeColor.copy(alpha = if (isDark) 0.24f else 0.18f)),
            )
            // Crisp selection ring
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .border(2.dp, colors.textPrimary, CircleShape),
            )
        }

        // Scrollable circular row of color dots
        LazyRow(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(horizontal = sidePadding),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(
                count = totalVirtualItems,
                key = { it },
            ) { virtualIndex ->
                val option = colorOptions[virtualIndex % colorCount]
                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            scope.launch {
                                listState.animateScrollToItem(virtualIndex)
                            }
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = topCenterY - baseDotSize / 2)
                            .size(baseDotSize)
                            .graphicsLayer {
                                val layoutInfo = listState.layoutInfo
                                val viewportCenter =
                                    (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull {
                                    it.index == virtualIndex
                                }
                                val itemCenter = if (itemInfo != null) {
                                    itemInfo.offset + itemInfo.size / 2f
                                } else {
                                    viewportCenter
                                }
                                val dx = itemCenter - viewportCenter
                                val norm = (abs(dx) / maxHalfWidthPx).coerceIn(0f, 1f)
                                translationY = computeArcDropPx(dx, arcRadiusPx)
                                val dotScale = lerp(1.0f, 0.56f, norm)
                                scaleX = dotScale
                                scaleY = dotScale
                                alpha = lerp(1.0f, 0.78f, norm)
                            }
                            .clip(CircleShape)
                            .background(option.color),
                    )
                }
            }
        }
    }
}

private fun computeArcDropPx(dxPx: Float, radiusPx: Float): Float {
    val maxDx = radiusPx * 0.90f
    val clamped = dxPx.coerceIn(-maxDx, maxDx)
    return radiusPx - sqrt((radiusPx * radiusPx - clamped * clamped).coerceAtLeast(0f))
}

@Composable
private fun CategoryTypeToggle(
    selectedType: TransactionType,
    isDark: Boolean,
    onSelectType: (TransactionType) -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    val containerFallback = if (isDark) colors.surfaceHigh.copy(alpha = 0.72f) else colors.surfaceHigh
    val containerBorder = if (isDark) Color(0xFF282834) else Color(0xFFDCDCE6)

    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(containerFallback),
        border = if (isGlass) null else BorderStroke(0.75.dp, containerBorder),
        modifier = Modifier.liquidGlass(
            shape = CircleShape,
            borderWidth = 0.75.dp,
            includeDepthShadow = false,
        ),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                TransactionType.EXPENSE to "Expense",
                TransactionType.INCOME to "Income",
            ).forEach { (optionType, label) ->
                val isSelected = selectedType == optionType
                val activeBg = when {
                    isSelected && isGlass -> if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
                    isSelected && isDark -> Color(0xFF2A2A35)
                    isSelected && !isDark -> colors.surface
                    else -> Color.Transparent
                }
                val pillBg by animateColorAsState(
                    targetValue = activeBg,
                    animationSpec = tween(160),
                    label = "typeSegmentBg",
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable { onSelectType(optionType) }
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetCloseButton(
    onClick: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isDark = colors.background.luminance() < 0.5f
    val isGlass = LocalLiquidGlassEnabled.current
    val pillBorder = if (isDark) Color(0xFF32323E) else Color(0xFFDADAE4)

    Surface(
        shape = CircleShape,
        color = glassSurfaceColor(colors.surfaceHigh),
        border = if (isGlass) null else BorderStroke(0.75.dp, pillBorder),
        modifier = Modifier
            .size(36.dp)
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

/**
 * Nested "Choose icon" modal bottom sheet with search bar, contextual suggestions,
 * and 5-column icon grid. Follows Dark, Light, and Liquid Glass themes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseIconSheet(
    categoryName: String,
    currentIconKey: String,
    accentColor: Color,
    isDark: Boolean,
    onSelectIcon: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MoneyishTheme.colors
    val isGlass = LocalLiquidGlassEnabled.current
    var searchQuery by remember { mutableStateOf("") }

    val suggestedIcons = remember(categoryName) {
        CategoryIcons.suggestIcons(categoryName, limit = 3)
    }
    val filteredIcons = remember(searchQuery) {
        CategoryIcons.searchIcons(searchQuery)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.35f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LiquidGlassSheetSurface(
            solidBackground = colors.surface,
            solidBorderColor = colors.surfaceHigh,
            accentColor = accentColor.copy(alpha = if (isDark) 0.35f else 0.20f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 28.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Choose icon",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                    )
                    SheetCloseButton(
                        onClick = onDismiss,
                    )
                }

                // Search bar
                val searchShape = RoundedCornerShape(16.dp)
                Surface(
                    shape = searchShape,
                    color = glassSurfaceColor(colors.surfaceHigh),
                    border = if (isGlass) null else BorderStroke(0.75.dp, colors.surfaceHigh),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .liquidGlass(
                            shape = searchShape,
                            borderWidth = 0.75.dp,
                            includeDepthShadow = false,
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search icons",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                    color = colors.textSecondary,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" },
                            )
                        }
                    }
                }

                // Suggested icons row when user typed a matching category name
                if (searchQuery.isBlank() && suggestedIcons.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "SUGGESTED FOR \"${categoryName.trim().uppercase()}\"",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textSecondary,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            suggestedIcons.forEach { choice ->
                                val isSelected = choice.key == currentIconKey
                                val tileShape = RoundedCornerShape(16.dp)
                                Surface(
                                    shape = tileShape,
                                    color = if (isSelected) {
                                        accentColor.copy(alpha = if (isDark) 0.16f else 0.14f)
                                    } else {
                                        glassSurfaceColor(colors.surfaceHigh)
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, accentColor)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .size(58.dp)
                                        .then(
                                            if (!isSelected && isGlass) {
                                                Modifier.liquidGlass(
                                                    shape = tileShape,
                                                    borderWidth = 0.75.dp,
                                                    includeDepthShadow = false,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clip(tileShape)
                                        .clickable { onSelectIcon(choice.key) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = choice.vector,
                                            contentDescription = choice.label,
                                            tint = if (isSelected) accentColor else colors.textPrimary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // All Icons 5-column circular grid
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = if (searchQuery.isBlank()) "ALL ICONS" else "MATCHING ICONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textSecondary,
                    )

                    if (filteredIcons.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No icons matching \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textTertiary,
                            )
                        }
                    } else {
                        filteredIcons.chunked(5).forEach { rowChoices ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowChoices.forEach { choice ->
                                    val isSelected = choice.key == currentIconKey
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) {
                                                accentColor.copy(alpha = if (isDark) 0.16f else 0.14f)
                                            } else {
                                                glassSurfaceColor(colors.surfaceHigh)
                                            },
                                            border = if (isSelected) {
                                                BorderStroke(1.5.dp, accentColor)
                                            } else {
                                                null
                                            },
                                            modifier = Modifier
                                                .size(54.dp)
                                                .then(
                                                    if (!isSelected && isGlass) {
                                                        Modifier.liquidGlass(
                                                            shape = CircleShape,
                                                            borderWidth = 0.75.dp,
                                                            includeDepthShadow = false,
                                                        )
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .clip(CircleShape)
                                                .clickable { onSelectIcon(choice.key) },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = choice.vector,
                                                    contentDescription = choice.label,
                                                    tint = if (isSelected) accentColor else colors.textSecondary,
                                                    modifier = Modifier.size(23.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(5 - rowChoices.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
