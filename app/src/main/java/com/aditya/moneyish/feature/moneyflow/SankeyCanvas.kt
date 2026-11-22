package com.aditya.moneyish.feature.moneyflow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.MoneyishTheme
import java.util.Locale

private data class RenderNode(
    val node: FlowNode,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val centerY: Float get() = y + (height / 2f)
}

private data class LabelPlacement(
    val node: FlowNode,
    val textLayout: TextLayoutResult,
    val x: Float,
    val idealCenterY: Float,
    val height: Float,
    var currentY: Float = 0f,
)

/**
 * 1D relaxation algorithm to prevent label collisions and text overlapping.
 * Ensures all labels maintain at least [minSeparationPx] gap while staying
 * strictly within [topBound] and [bottomBound], distributing proportionally if space is constrained.
 */
private fun relaxLabelPositions(
    placements: List<LabelPlacement>,
    topBound: Float,
    bottomBound: Float,
    minSeparationPx: Float,
) {
    if (placements.isEmpty()) return

    val n = placements.size
    val avail = (bottomBound - topBound).coerceAtLeast(10f)
    val totalHeight = placements.sumOf { it.height.toDouble() }.toFloat()
    val totalRequired = totalHeight + (n - 1) * minSeparationPx

    if (totalRequired > avail && n > 1) {
        // Space is tight: distribute with proportional spacing across available height
        val dynamicGap = ((avail - totalHeight) / (n - 1)).coerceAtLeast(1f)
        var y = topBound
        for (p in placements) {
            p.currentY = y
            y += p.height + dynamicGap
        }
    } else {
        // 1. Initial pass: center each label at idealCenterY
        for (p in placements) {
            p.currentY = p.idealCenterY - (p.height / 2f)
        }

        // 2. Forward pass: push downwards from topBound
        var topCursor = topBound
        for (p in placements) {
            if (p.currentY < topCursor) {
                p.currentY = topCursor
            }
            topCursor = p.currentY + p.height + minSeparationPx
        }

        // 3. Backward pass: push upwards from bottomBound
        var bottomCursor = bottomBound
        for (i in placements.indices.reversed()) {
            val p = placements[i]
            if (p.currentY + p.height > bottomCursor) {
                p.currentY = bottomCursor - p.height
            }
            bottomCursor = p.currentY - minSeparationPx
        }

        // 4. Final safety pass: strictly prevent overlapping
        var cursor = topBound
        for (p in placements) {
            if (p.currentY < cursor) {
                p.currentY = cursor
            }
            cursor = p.currentY + p.height + 2f
        }
    }
}

/**
 * Custom Jetpack Compose Sankey Canvas rendering:
 * - Fluid Cubic Bezier gradient ribbons connecting nodes
 * - Fair proportional rounded node bars with guaranteed minimum heights
 * - Collision-free vertical label layout with 1D relaxation
 * - Responsive text layout via TextMeasurer (0 composable overhead)
 * - Interactive tap selection to highlight individual flow paths
 */
@Composable
fun SankeyCanvas(
    state: MoneyFlowState,
    onNodeSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    val textMeasurer = rememberTextMeasurer()

    // Smooth entrance sweep animation
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(state.links, state.nodes) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        )
    }

    // Cache computed node positions for tap detection
    val renderedNodes = remember { mutableListOf<RenderNode>() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(state.nodes) {
                detectTapGestures { tapOffset ->
                    val hit = renderedNodes.firstOrNull { r ->
                        tapOffset.x in (r.x - 24f)..(r.x + r.width + 24f) &&
                            tapOffset.y in (r.y - 8f)..(r.y + r.height + 8f)
                    }
                    if (hit != null) {
                        if (state.selectedNodeId == hit.node.id) {
                            onNodeSelected(null)
                        } else {
                            onNodeSelected(hit.node.id)
                        }
                    } else {
                        onNodeSelected(null)
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val t = animProgress.value

        val topPadding = 18.dp.toPx()
        val bottomPadding = 18.dp.toPx()
        val availableHeight = (h - topPadding - bottomPadding).coerceAtLeast(100f)

        val barWidth = 6.dp.toPx()
        val barCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        // Column X coordinates
        val col0X = 14.dp.toPx()
        val col1X = w * 0.38f
        val col2X = w * 0.65f

        // Partition nodes by column
        val col0Nodes = state.nodes.filter { it.column == 0 }
        val col1Nodes = state.nodes.filter { it.column == 1 }
        val col2Nodes = state.nodes.filter { it.column == 2 }

        val nodeMap = mutableMapOf<String, RenderNode>()
        renderedNodes.clear()

        // 1. Calculate Column 1 Node Positions (Category Groups)
        // Uses fair proportional allocation with guaranteed minimum node height
        val col1Total = col1Nodes.sumOf { it.amount.toDouble() }.toFloat().coerceAtLeast(1f)
        val col1Gap = 10.dp.toPx()
        val col1TotalGaps = (col1Nodes.size - 1).coerceAtLeast(0) * col1Gap
        val col1UsableH = (availableHeight - col1TotalGaps).coerceAtLeast(col1Nodes.size * 10f)

        val minBarH1 = 14.dp.toPx()
        val hasHeadroom1 = col1UsableH >= (col1Nodes.size * minBarH1)
        val baseH1 = if (hasHeadroom1) minBarH1 else (col1UsableH / col1Nodes.size).coerceAtLeast(6.dp.toPx())
        val remH1 = (col1UsableH - (col1Nodes.size * baseH1)).coerceAtLeast(0f)

        var currY1 = topPadding
        col1Nodes.forEach { node ->
            val nodeH = baseH1 + (node.amount / col1Total) * remH1
            val renderNode = RenderNode(
                node = node,
                x = col1X,
                y = currY1,
                width = barWidth,
                height = nodeH,
            )
            nodeMap[node.id] = renderNode
            renderedNodes.add(renderNode)
            currY1 += nodeH + col1Gap
        }

        // 2. Calculate Column 2 Node Positions (Individual Destinations)
        // Uses fair proportional allocation with guaranteed minimum node height
        val col2Total = col2Nodes.sumOf { it.amount.toDouble() }.toFloat().coerceAtLeast(1f)
        val col2Gap = 6.dp.toPx()
        val col2TotalGaps = (col2Nodes.size - 1).coerceAtLeast(0) * col2Gap
        val col2UsableH = (availableHeight - col2TotalGaps).coerceAtLeast(col2Nodes.size * 8f)

        val minBarH2 = 10.dp.toPx()
        val hasHeadroom2 = col2UsableH >= (col2Nodes.size * minBarH2)
        val baseH2 = if (hasHeadroom2) minBarH2 else (col2UsableH / col2Nodes.size).coerceAtLeast(4.dp.toPx())
        val remH2 = (col2UsableH - (col2Nodes.size * baseH2)).coerceAtLeast(0f)

        var currY2 = topPadding
        col2Nodes.forEach { node ->
            val nodeH = baseH2 + (node.amount / col2Total) * remH2
            val renderNode = RenderNode(
                node = node,
                x = col2X,
                y = currY2,
                width = barWidth,
                height = nodeH,
            )
            nodeMap[node.id] = renderNode
            renderedNodes.add(renderNode)
            currY2 += nodeH + col2Gap
        }

        // 3. Calculate Column 0 Node Position (Inflow Source on left)
        if (col0Nodes.isNotEmpty() && col1Nodes.isNotEmpty()) {
            val firstCol1 = col1Nodes.firstOrNull()?.let { nodeMap[it.id] }
            val lastCol1 = col1Nodes.lastOrNull()?.let { nodeMap[it.id] }
            val col0Top = firstCol1?.y ?: topPadding
            val col0Bottom = (lastCol1?.y ?: topPadding) + (lastCol1?.height ?: 20f)
            val renderNode = RenderNode(
                node = col0Nodes.first(),
                x = col0X,
                y = col0Top,
                width = 4.dp.toPx(),
                height = (col0Bottom - col0Top).coerceAtLeast(20f),
            )
            nodeMap[col0Nodes.first().id] = renderNode
        }

        // 4. Draw Flow Bands (Cubic Bezier Ribbons)
        val sourceOffsets = mutableMapOf<String, Float>()
        val targetOffsets = mutableMapOf<String, Float>()

        state.links.forEach { link ->
            val src = nodeMap[link.sourceId]
            val dst = nodeMap[link.targetId]

            if (src != null && dst != null) {
                val srcOffset = sourceOffsets.getOrDefault(link.sourceId, 0f)
                val dstOffset = targetOffsets.getOrDefault(link.targetId, 0f)

                val srcThick = if (src.node.amount > 0f) (link.value / src.node.amount) * src.height else 0f
                val dstThick = if (dst.node.amount > 0f) (link.value / dst.node.amount) * dst.height else 0f

                val y1Top = src.y + srcOffset
                val y1Bottom = y1Top + srcThick

                val y2Top = dst.y + dstOffset
                val y2Bottom = y2Top + dstThick

                sourceOffsets[link.sourceId] = srcOffset + srcThick
                targetOffsets[link.targetId] = dstOffset + dstThick

                val startX = src.x + src.width
                val rawEndX = dst.x
                val endX = startX + (rawEndX - startX) * t
                val controlX = (startX + endX) / 2f

                // Interactive highlight alpha
                val isLinkedToSelected = state.selectedNodeId == null ||
                    state.selectedNodeId == link.sourceId ||
                    state.selectedNodeId == link.targetId

                val ribbonAlpha = if (state.selectedNodeId == null) {
                    0.30f
                } else if (isLinkedToSelected) {
                    0.65f
                } else {
                    0.06f
                }

                val path = Path().apply {
                    moveTo(startX, y1Top)
                    cubicTo(controlX, y1Top, controlX, y2Top, endX, y2Top)
                    lineTo(endX, y2Bottom)
                    cubicTo(controlX, y2Bottom, controlX, y1Bottom, startX, y1Bottom)
                    close()
                }

                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            src.node.color.copy(alpha = ribbonAlpha),
                            dst.node.color.copy(alpha = ribbonAlpha),
                        ),
                        startX = startX,
                        endX = endX,
                    ),
                )
            }
        }

        // 5. Draw Vertical Node Bars
        renderedNodes.forEach { r ->
            val isSelected = state.selectedNodeId == r.node.id
            val isDimmed = state.selectedNodeId != null && !isSelected

            val barAlpha = if (isDimmed) 0.35f else 1.0f

            // Soft glowing aura behind active/selected node bar
            if (isSelected) {
                drawRoundRect(
                    color = r.node.color.copy(alpha = 0.45f),
                    topLeft = Offset(r.x - 3.dp.toPx(), r.y - 2.dp.toPx()),
                    size = Size(r.width + 6.dp.toPx(), r.height + 4.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
            }

            drawRoundRect(
                color = r.node.color.copy(alpha = barAlpha),
                topLeft = Offset(r.x, r.y),
                size = Size(r.width, r.height),
                cornerRadius = barCorner,
            )
        }

        // 6. Draw Typography Labels with Collision Avoidance
        val totalDenominator = if (state.totalIncome > 0f) state.totalIncome else col1Total

        // Measure Column 1 Labels (Categories)
        val col1Placements = mutableListOf<LabelPlacement>()
        val col1RenderNodes = renderedNodes.filter { it.node.column == 1 }
        col1RenderNodes.forEach { r ->
            val isDimmed = state.selectedNodeId != null && state.selectedNodeId != r.node.id
            val textAlpha = if (isDimmed) 0.35f else 1.0f

            val valStr = if (state.isPercentageMode) {
                String.format(Locale.US, "%.1f%%", (r.node.amount / totalDenominator) * 100f)
            } else {
                formatValue(r.node.amount, state.currencySymbol)
            }

            val shortLabel = if (r.node.label.length > 15) r.node.label.take(13) + "…" else r.node.label
            val textLayout = textMeasurer.measure(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = colors.textPrimary.copy(alpha = textAlpha),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    ) {
                        append(shortLabel)
                    }
                    append("\n")
                    withStyle(
                        SpanStyle(
                            color = colors.textSecondary.copy(alpha = textAlpha),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ) {
                        append(valStr)
                    }
                },
            )

            val labelX = r.x - 7.dp.toPx() - textLayout.size.width
            col1Placements.add(
                LabelPlacement(
                    node = r.node,
                    textLayout = textLayout,
                    x = labelX,
                    idealCenterY = r.centerY,
                    height = textLayout.size.height.toFloat(),
                ),
            )
        }

        // Relax Column 1 Labels so they never overlap
        relaxLabelPositions(
            placements = col1Placements,
            topBound = topPadding,
            bottomBound = h - bottomPadding,
            minSeparationPx = 4.dp.toPx(),
        )

        col1Placements.forEach { p ->
            drawText(p.textLayout, topLeft = Offset(p.x, p.currentY))
        }

        // Measure Column 2 Labels (Destinations)
        val col2Placements = mutableListOf<LabelPlacement>()
        val col2RenderNodes = renderedNodes.filter { it.node.column == 2 }
        col2RenderNodes.forEach { r ->
            val isDimmed = state.selectedNodeId != null && state.selectedNodeId != r.node.id
            val textAlpha = if (isDimmed) 0.35f else 1.0f

            val valStr = if (state.isPercentageMode) {
                String.format(Locale.US, "%.1f%%", (r.node.amount / totalDenominator) * 100f)
            } else {
                formatValue(r.node.amount, state.currencySymbol)
            }

            val shortLabel = if (r.node.label.length > 16) r.node.label.take(14) + "…" else r.node.label
            val textLayout = textMeasurer.measure(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = colors.textPrimary.copy(alpha = textAlpha),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    ) {
                        append(shortLabel)
                    }
                    append(" ")
                    withStyle(
                        SpanStyle(
                            color = colors.textSecondary.copy(alpha = textAlpha),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ) {
                        append(valStr)
                    }
                },
            )

            val labelX = r.x + r.width + 7.dp.toPx()
            col2Placements.add(
                LabelPlacement(
                    node = r.node,
                    textLayout = textLayout,
                    x = labelX,
                    idealCenterY = r.centerY,
                    height = textLayout.size.height.toFloat(),
                ),
            )
        }

        // Relax Column 2 Labels so they never overlap
        relaxLabelPositions(
            placements = col2Placements,
            topBound = topPadding,
            bottomBound = h - bottomPadding,
            minSeparationPx = 3.dp.toPx(),
        )

        col2Placements.forEach { p ->
            drawText(p.textLayout, topLeft = Offset(p.x, p.currentY))
        }
    }
}

private fun formatValue(amount: Float, symbol: String): String {
    return if (amount >= 1000f) {
        String.format(Locale.US, "%s%,.0f", symbol, amount)
    } else if (amount % 1f == 0f) {
        String.format(Locale.US, "%s%.0f", symbol, amount)
    } else {
        String.format(Locale.US, "%s%.1f", symbol, amount)
    }
}
