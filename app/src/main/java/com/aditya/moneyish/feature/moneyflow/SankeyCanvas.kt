package com.aditya.moneyish.feature.moneyflow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Custom Jetpack Compose Sankey Canvas rendering:
 * - Fluid Cubic Bezier gradient ribbons connecting nodes
 * - Sized vertical rounded node bars in category jewel tones
 * - Responsive text layout via TextMeasurer (0 composable overhead)
 * - Interactive tap selection to highlight individual flow paths
 */
@Composable
fun SankeyCanvas(
    state: MoneyFlowState,
    onNodeSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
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
            .height(390.dp)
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
        val availableHeight = h - topPadding - bottomPadding

        val barWidth = 6.dp.toPx()
        val barCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        // Column X coordinates matching reference design
        val col0X = 0f
        val col1X = w * 0.34f
        val col2X = w * 0.63f

        // Partition nodes by column
        val col0Nodes = state.nodes.filter { it.column == 0 }
        val col1Nodes = state.nodes.filter { it.column == 1 }
        val col2Nodes = state.nodes.filter { it.column == 2 }

        val nodeMap = mutableMapOf<String, RenderNode>()
        renderedNodes.clear()

        // 1. Calculate Column 1 Node Positions (Category Groups)
        val col1Total = col1Nodes.sumOf { it.amount.toDouble() }.toFloat().coerceAtLeast(1f)
        val col1Gap = 10.dp.toPx()
        val col1TotalGaps = (col1Nodes.size - 1).coerceAtLeast(0) * col1Gap
        val col1UsableH = (availableHeight - col1TotalGaps).coerceAtLeast(30f)

        var currY1 = topPadding
        col1Nodes.forEach { node ->
            val nodeH = ((node.amount / col1Total) * col1UsableH).coerceAtLeast(6.dp.toPx())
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

        // 2. Calculate Column 2 Node Positions (Individual Expenses)
        val col2Total = col2Nodes.sumOf { it.amount.toDouble() }.toFloat().coerceAtLeast(1f)
        val col2Gap = 6.dp.toPx()
        val col2TotalGaps = (col2Nodes.size - 1).coerceAtLeast(0) * col2Gap
        val col2UsableH = (availableHeight - col2TotalGaps).coerceAtLeast(30f)

        var currY2 = topPadding
        col2Nodes.forEach { node ->
            val nodeH = ((node.amount / col2Total) * col2UsableH).coerceAtLeast(4.dp.toPx())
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
                width = 2.dp.toPx(),
                height = (col0Bottom - col0Top).coerceAtLeast(20f),
            )
            nodeMap[col0Nodes.first().id] = renderNode
        }

        // 4. Draw Flow Bands (Cubic Bezier Ribbons)
        // Keep track of source and target cumulative Y offsets to prevent overlap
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

                val startX = if (src.node.column == 0) col0X else (src.x + src.width)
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

        // 6. Draw Typography Labels using TextMeasurer
        val totalDenominator = if (state.totalIncome > 0f) state.totalIncome else col1Total

        renderedNodes.forEach { r ->
            val isDimmed = state.selectedNodeId != null && state.selectedNodeId != r.node.id
            val textAlpha = if (isDimmed) 0.35f else 1.0f

            if (r.node.column == 1) {
                // Column 1: Stacked text to the LEFT of the bar (Right-aligned)
                val valStr = if (state.isPercentageMode) {
                    String.format(Locale.US, "%.1f%%", (r.node.amount / totalDenominator) * 100f)
                } else {
                    formatValue(r.node.amount, state.currencySymbol)
                }

                val textLayout = textMeasurer.measure(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFFEDEDF2).copy(alpha = textAlpha),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ) {
                            append(r.node.label)
                        }
                        append("\n")
                        withStyle(
                            SpanStyle(
                                color = Color(0xFF9E9EA8).copy(alpha = textAlpha),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                        ) {
                            append(valStr)
                        }
                    },
                )

                val labelX = r.x - 7.dp.toPx() - textLayout.size.width
                val labelY = (r.centerY - (textLayout.size.height / 2f)).coerceIn(
                    topPadding,
                    h - bottomPadding - textLayout.size.height,
                )

                drawText(textLayout, topLeft = Offset(labelX, labelY))
            } else if (r.node.column == 2) {
                // Column 2: Inline text to the RIGHT of the bar (Left-aligned)
                val valStr = if (state.isPercentageMode) {
                    String.format(Locale.US, "%.1f%%", (r.node.amount / totalDenominator) * 100f)
                } else {
                    formatValue(r.node.amount, state.currencySymbol)
                }

                val textLayout = textMeasurer.measure(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFFEDEDF2).copy(alpha = textAlpha),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ) {
                            append(r.node.label)
                        }
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = Color(0xFF9E9EA8).copy(alpha = textAlpha),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                        ) {
                            append(valStr)
                        }
                    },
                )

                val labelX = r.x + r.width + 7.dp.toPx()
                val labelY = (r.centerY - (textLayout.size.height / 2f)).coerceIn(
                    topPadding,
                    h - bottomPadding - textLayout.size.height,
                )

                drawText(textLayout, topLeft = Offset(labelX, labelY))
            }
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

