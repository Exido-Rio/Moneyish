package com.aditya.moneyish.feature.moneyflow

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates a high-resolution (1080x1350) shareable visual card
 * and provides options to:
 * 1. Directly save the PNG card to the device's Pictures/Moneyish gallery.
 * 2. Open Android's system share sheet (Instagram, WhatsApp, X/Twitter, etc.)
 *    with both the generated PNG image and summary text.
 */
object MoneyFlowShareHelper {

    fun saveFlowCardToDevice(context: Context, state: MoneyFlowState): Boolean {
        return try {
            val bitmap = renderFlowCardBitmap(state)
            val resolver = context.contentResolver
            val safeMonth = state.monthTitle.replace(" ", "_").lowercase(Locale.ROOT)
            val filename = "money_flow_${safeMonth}_${System.currentTimeMillis()}.png"

            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Moneyish")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(itemUri, contentValues, null, null)
                }
                itemUri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Moneyish").apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val contentValues = ContentValues().apply {
                    @Suppress("DEPRECATION")
                    put(MediaStore.Images.Media.DATA, file.absolutePath)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                }
                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            }

            if (uri != null) {
                Toast.makeText(context, "Saved Money Flow to Pictures/Moneyish", Toast.LENGTH_SHORT).show()
                true
            } else {
                Toast.makeText(context, "Could not save image to device", Toast.LENGTH_SHORT).show()
                false
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to save: ${e.localizedMessage ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun shareFlowCard(context: Context, state: MoneyFlowState) {
        val bitmap = renderFlowCardBitmap(state)
        val imageUri = saveBitmapToCache(context, bitmap)

        val shareText = buildString {
            append("Money Flow — ${state.monthTitle}\n")
            append("Total Tracked: ${state.currencySymbol}${String.format(Locale.US, "%,.0f", state.totalExpense)}\n\n")
            val catNodes = state.nodes.filter { it.column == 1 }
            catNodes.forEach { cat ->
                val pct = if (state.totalExpense > 0f) (cat.amount / state.totalExpense) * 100f else 0f
                append("• ${cat.label}: ${state.currencySymbol}${String.format(Locale.US, "%,.0f", cat.amount)} (${String.format(Locale.US, "%.0f%%", pct)})\n")
            }
            append("\nVisualized 100% offline with Moneyish.")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            if (imageUri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_SUBJECT, "Money Flow - ${state.monthTitle}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }

        val chooser = Intent.createChooser(sendIntent, "Share Money Flow Card")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun renderFlowCardBitmap(state: MoneyFlowState): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Full Screen Petroleum Gradient Background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#092125"), Color.parseColor("#041012"), Color.parseColor("#020708")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Ambient Glow Accent at top
        val glowPaint = Paint().apply {
            shader = LinearGradient(
                width / 2f, 0f, width / 2f, 400f,
                Color.parseColor("#152DD4BF"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 400f, glowPaint)

        // 3. Header: App Brand Pill & Security Badge
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2DD4BF")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.2f
        }
        canvas.drawText("MONEYISH", 80f, 120f, brandPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("•  100% Offline & Private", 290f, 120f, badgePaint)

        // Title: Money Flow & Month
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Money Flow", 80f, 210f, titlePaint)

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8BA5A2")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(state.monthTitle, 80f, 260f, monthPaint)

        // Total Outflow Stat Card
        val totalCardRect = RectF(width - 480f, 140f, width - 80f, 270f)
        val totalBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#142E31")
        }
        val totalBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#332DD4BF")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(totalCardRect, 20f, 20f, totalBgPaint)
        canvas.drawRoundRect(totalCardRect, 20f, 20f, totalBorderPaint)

        val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8BA5A2")
            textSize = 22f
        }
        canvas.drawText("TOTAL OUTFLOW", width - 450f, 185f, totalLabelPaint)

        val totalAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val formattedTotal = "${state.currencySymbol}${String.format(Locale.US, "%,.0f", state.totalExpense)}"
        canvas.drawText(formattedTotal, width - 450f, 240f, totalAmountPaint)

        // 4. Main Chart Visual Card Area
        val chartCardRect = RectF(80f, 320f, width - 80f, 850f)
        val chartBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                80f, 320f, 80f, 850f,
                Color.parseColor("#0E2A2D"),
                Color.parseColor("#07191B"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(chartCardRect, 32f, 32f, chartBgPaint)
        canvas.drawRoundRect(chartCardRect, 32f, 32f, totalBorderPaint)

        // Draw Stylized Sankey Flow Ribbons inside the chart area, strictly clipped to bounds
        canvas.save()
        canvas.clipRect(chartCardRect)
        drawSankeyArt(canvas, state, chartCardRect)
        canvas.restore()

        // 5. Category Breakdown Legend Cards
        val catNodes = state.nodes.filter { it.column == 1 }
        val startY = 890f
        var currentY = startY

        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8BA5A2")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.15f
        }
        canvas.drawText("WHERE IT WENT", 80f, currentY, sectionTitlePaint)
        currentY += 40f

        catNodes.take(4).forEach { cat ->
            val rowRect = RectF(80f, currentY, width - 80f, currentY + 70f)
            val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0C2023")
            }
            canvas.drawRoundRect(rowRect, 16f, 16f, rowBgPaint)

            // Category color dot
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    (cat.color.alpha * 255).toInt(),
                    (cat.color.red * 255).toInt(),
                    (cat.color.green * 255).toInt(),
                    (cat.color.blue * 255).toInt(),
                )
            }
            canvas.drawCircle(115f, currentY + 35f, 12f, dotPaint)

            // Category Name
            val catNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val shortCat = if (cat.label.length > 20) cat.label.take(18) + "…" else cat.label
            canvas.drawText(shortCat, 145f, currentY + 44f, catNamePaint)

            // Category Amount & Percentage
            val pct = if (state.totalExpense > 0f) (cat.amount / state.totalExpense) * 100f else 0f
            val catAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2DD4BF")
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val amtText = "${state.currencySymbol}${String.format(Locale.US, "%,.0f", cat.amount)} (${String.format(Locale.US, "%.0f%%", pct)})"
            canvas.drawText(amtText, width - 110f, currentY + 44f, catAmountPaint)

            currentY += 82f
        }

        // 6. Watermark Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A7875")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Tracked securely offline with Moneyish • No account required", width / 2f, height - 50f, footerPaint)

        return bitmap
    }

    private data class BitmapLabel(
        val text: String,
        val idealCenterY: Float,
        val height: Float,
        var currentY: Float = 0f,
    )

    private fun relaxBitmapLabels(
        labels: List<BitmapLabel>,
        topBound: Float,
        bottomBound: Float,
        minSeparation: Float,
    ) {
        if (labels.isEmpty()) return

        for (l in labels) {
            l.currentY = l.idealCenterY - (l.height / 2f)
        }

        var topCursor = topBound
        for (l in labels) {
            if (l.currentY < topCursor) {
                l.currentY = topCursor
            }
            topCursor = l.currentY + l.height + minSeparation
        }

        var bottomCursor = bottomBound
        for (i in labels.indices.reversed()) {
            val l = labels[i]
            if (l.currentY + l.height > bottomCursor) {
                l.currentY = bottomCursor - l.height
            }
            bottomCursor = l.currentY - minSeparation
        }

        topCursor = topBound
        for (l in labels) {
            if (l.currentY < topCursor) {
                l.currentY = topCursor
            }
            if (l.currentY + l.height > bottomBound) {
                l.currentY = (bottomBound - l.height).coerceAtLeast(topBound)
            }
            topCursor = l.currentY + l.height + 2f
        }
    }

    private fun cleanPayeeLabel(rawNote: String, fallback: String = "Other"): String {
        val note = rawNote.trim()
        if (note.isEmpty()) return fallback
        var cleaned = note
        val prefixes = listOf(
            "[Possible duplicate]",
            "Amount Debited to",
            "Amount Debited",
            "Paid to",
            "Sent to",
            "UPI/",
            "UPI-",
            "Transfer to",
        )
        for (prefix in prefixes) {
            if (cleaned.startsWith(prefix, ignoreCase = true)) {
                cleaned = cleaned.substring(prefix.length).trim()
            }
        }
        cleaned = cleaned.trimStart('-', ':', '/', ' ', ',').trim()
        if (cleaned.isEmpty()) return fallback
        return if (cleaned.length > 16) cleaned.take(14).trimEnd() + "…" else cleaned
    }

    private fun drawSankeyArt(canvas: Canvas, state: MoneyFlowState, bounds: RectF) {
        val catNodes = state.nodes.filter { it.column == 1 }
        val destNodes = state.nodes.filter { it.column == 2 }.take(7)
        if (catNodes.isEmpty()) return

        val total = if (state.totalExpense > 0f) state.totalExpense else 1f

        val padX = 40f
        val padY = 36f
        val innerW = bounds.width() - (padX * 2f)
        val innerH = bounds.height() - (padY * 2f)

        val leftX = bounds.left + padX
        val midX = bounds.left + padX + (innerW * 0.44f)
        val rightX = bounds.right - padX
        val topY = bounds.top + padY
        val bottomY = bounds.bottom - padY

        // 1. Column 1: Categories node layout with fair minimum height
        val catCount = catNodes.size
        val catGap = 12f
        val totalCatGaps = (catCount - 1).coerceAtLeast(0) * catGap
        val usableCatH = innerH - totalCatGaps
        val minCatH = 22f
        val hasCatHeadroom = usableCatH >= (catCount * minCatH)
        val baseCatH = if (hasCatHeadroom) minCatH else (usableCatH / catCount).coerceAtLeast(10f)
        val remCatH = (usableCatH - (catCount * baseCatH)).coerceAtLeast(0f)

        val catRects = mutableListOf<RectF>()
        var currCatY = topY
        catNodes.forEach { cat ->
            val nodeH = baseCatH + (cat.amount / total) * remCatH
            catRects.add(RectF(midX, currCatY, midX + 8f, currCatY + nodeH))
            currCatY += nodeH + catGap
        }

        // 2. Column 2: Destinations node layout with fair minimum height
        val destCount = destNodes.size
        val destGap = 10f
        val totalDestGaps = (destCount - 1).coerceAtLeast(0) * destGap
        val usableDestH = innerH - totalDestGaps
        val minDestH = 18f
        val hasDestHeadroom = usableDestH >= (destCount * minDestH)
        val baseDestH = if (hasDestHeadroom) minDestH else (usableDestH / destCount).coerceAtLeast(8f)
        val remDestH = (usableDestH - (destCount * baseDestH)).coerceAtLeast(0f)

        val destRects = mutableListOf<RectF>()
        var currDestY = topY
        destNodes.forEach { dest ->
            val nodeH = baseDestH + (dest.amount / total) * remDestH
            destRects.add(RectF(rightX - 8f, currDestY, rightX, currDestY + nodeH))
            currDestY += nodeH + destGap
        }

        // 3. Draw Column 0 -> Column 1 Ribbons
        val leftInflowTop = catRects.first().top
        val leftInflowBottom = catRects.last().bottom
        val leftInflowH = (leftInflowBottom - leftInflowTop).coerceAtLeast(30f)

        var leftOffset = 0f
        catNodes.forEachIndexed { idx, cat ->
            val catRect = catRects[idx]
            val sliceH = (cat.amount / total) * leftInflowH
            val sliceTop = leftInflowTop + leftOffset
            val sliceBottom = sliceTop + sliceH
            leftOffset += sliceH

            val path = Path().apply {
                moveTo(leftX, sliceTop)
                cubicTo(
                    leftX + (midX - leftX) * 0.5f, sliceTop,
                    midX - (midX - leftX) * 0.5f, catRect.top,
                    midX, catRect.top,
                )
                lineTo(midX, catRect.bottom)
                cubicTo(
                    midX - (midX - leftX) * 0.5f, catRect.bottom,
                    leftX + (midX - leftX) * 0.5f, sliceBottom,
                    leftX, sliceBottom,
                )
                close()
            }

            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    85,
                    (cat.color.red * 255).toInt(),
                    (cat.color.green * 255).toInt(),
                    (cat.color.blue * 255).toInt(),
                )
                style = Paint.Style.FILL
            }
            canvas.drawPath(path, ribbonPaint)
        }

        // 4. Draw Column 1 -> Column 2 Ribbons
        val destTotal = destNodes.sumOf { it.amount.toDouble() }.toFloat().coerceAtLeast(1f)
        val catOutOffsets = FloatArray(catNodes.size) { 0f }

        destNodes.forEachIndexed { dIdx, dest ->
            val destRect = destRects[dIdx]
            val matchedCatIdx = catNodes.indexOfFirst { it.color == dest.color }.takeIf { it >= 0 } ?: 0
            val catRect = catRects[matchedCatIdx]
            val catAmount = catNodes[matchedCatIdx].amount.coerceAtLeast(1f)

            val ribbonH = (dest.amount / catAmount) * catRect.height()
            val catStartTop = catRect.top + catOutOffsets[matchedCatIdx]
            val catStartBottom = catStartTop + ribbonH
            catOutOffsets[matchedCatIdx] += ribbonH

            val path = Path().apply {
                moveTo(midX + 8f, catStartTop)
                cubicTo(
                    midX + 8f + (destRect.left - midX - 8f) * 0.5f, catStartTop,
                    destRect.left - (destRect.left - midX - 8f) * 0.5f, destRect.top,
                    destRect.left, destRect.top,
                )
                lineTo(destRect.left, destRect.bottom)
                cubicTo(
                    destRect.left - (destRect.left - midX - 8f) * 0.5f, destRect.bottom,
                    midX + 8f + (destRect.left - midX - 8f) * 0.5f, catStartBottom,
                    midX + 8f, catStartBottom,
                )
                close()
            }

            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    75,
                    (dest.color.red * 255).toInt(),
                    (dest.color.green * 255).toInt(),
                    (dest.color.blue * 255).toInt(),
                )
                style = Paint.Style.FILL
            }
            canvas.drawPath(path, ribbonPaint)
        }

        // 5. Draw Column 1 Vertical Node Bars
        catNodes.forEachIndexed { idx, cat ->
            val rect = catRects[idx]
            val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    255,
                    (cat.color.red * 255).toInt(),
                    (cat.color.green * 255).toInt(),
                    (cat.color.blue * 255).toInt(),
                )
            }
            canvas.drawRoundRect(rect, 4f, 4f, nodePaint)
        }

        // 6. Draw Column 2 Vertical Node Bars
        destNodes.forEachIndexed { idx, dest ->
            val rect = destRects[idx]
            val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    255,
                    (dest.color.red * 255).toInt(),
                    (dest.color.green * 255).toInt(),
                    (dest.color.blue * 255).toInt(),
                )
            }
            canvas.drawRoundRect(rect, 4f, 4f, nodePaint)
        }

        // 7. Draw Column 1 Typography Labels with 1D Relaxation
        val nodeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val catLabels = catNodes.mapIndexed { idx, cat ->
            val shortText = if (cat.label.length > 15) cat.label.take(13) + "…" else cat.label
            BitmapLabel(
                text = shortText,
                idealCenterY = catRects[idx].centerY(),
                height = 26f,
            )
        }
        relaxBitmapLabels(catLabels, topY, bottomY, minSeparation = 8f)
        catLabels.forEach { l ->
            canvas.drawText(l.text, midX - 12f, l.currentY + 19f, nodeLabelPaint)
        }

        // 8. Draw Column 2 Typography Labels with 1D Relaxation
        val destLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }

        val destLabels = destNodes.mapIndexed { idx, dest ->
            val shortText = cleanPayeeLabel(dest.label)
            BitmapLabel(
                text = shortText,
                idealCenterY = destRects[idx].centerY(),
                height = 24f,
            )
        }
        relaxBitmapLabels(destLabels, topY, bottomY, minSeparation = 7f)
        destLabels.forEach { l ->
            canvas.drawText(l.text, rightX - 14f, l.currentY + 17f, destLabelPaint)
        }
    }

    private fun saveBitmapToCache(context: Context, bitmap: Bitmap): android.net.Uri? {
        return runCatching {
            val cacheFolder = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(cacheFolder, "money_flow_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }
}
