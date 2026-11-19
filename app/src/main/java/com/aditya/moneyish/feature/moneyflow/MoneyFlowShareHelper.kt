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

        // Draw Stylized Sankey Flow Ribbons inside the chart area
        drawSankeyArt(canvas, state, chartCardRect)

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
            canvas.drawText(cat.label, 145f, currentY + 44f, catNamePaint)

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

    private fun drawSankeyArt(canvas: Canvas, state: MoneyFlowState, bounds: RectF) {
        val catNodes = state.nodes.filter { it.column == 1 }
        val destNodes = state.nodes.filter { it.column == 2 }

        val total = if (state.totalExpense > 0f) state.totalExpense else 1f
        val innerW = bounds.width() - 80f
        val innerH = bounds.height() - 80f
        val leftX = bounds.left + 50f
        val midX = bounds.left + 50f + innerW * 0.42f
        val rightX = bounds.left + 50f + innerW

        val topY = bounds.top + 40f
        val bottomY = topY + innerH

        // Column 0 -> Column 1: Smooth Inflow Ribbons
        var midCurrentY = topY
        catNodes.forEach { cat ->
            val fraction = (cat.amount / total).coerceIn(0.08f, 1f)
            val bandH = innerH * fraction

            val path = Path().apply {
                moveTo(leftX, topY + innerH * 0.5f)
                cubicTo(
                    leftX + (midX - leftX) * 0.5f, topY + innerH * 0.5f,
                    midX - (midX - leftX) * 0.5f, midCurrentY + bandH * 0.5f,
                    midX, midCurrentY + bandH * 0.5f,
                )
                lineTo(midX, midCurrentY + bandH)
                cubicTo(
                    midX - (midX - leftX) * 0.5f, midCurrentY + bandH,
                    leftX + (midX - leftX) * 0.5f, topY + innerH * 0.5f + 16f,
                    leftX, topY + innerH * 0.5f + 16f,
                )
                close()
            }

            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                val baseColor = android.graphics.Color.argb(
                    90,
                    (cat.color.red * 255).toInt(),
                    (cat.color.green * 255).toInt(),
                    (cat.color.blue * 255).toInt(),
                )
                color = baseColor
                style = Paint.Style.FILL
            }
            canvas.drawPath(path, ribbonPaint)

            // Column 1 Vertical Node Bar
            val nodeBarRect = RectF(midX, midCurrentY + 4f, midX + 8f, midCurrentY + bandH - 4f)
            val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    255,
                    (cat.color.red * 255).toInt(),
                    (cat.color.green * 255).toInt(),
                    (cat.color.blue * 255).toInt(),
                )
            }
            canvas.drawRoundRect(nodeBarRect, 4f, 4f, nodePaint)

            // Mid node label
            val nodeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            if (bandH > 30f) {
                canvas.drawText(cat.label, midX - 10f - nodeLabelPaint.measureText(cat.label), midCurrentY + bandH * 0.5f + 6f, nodeLabelPaint)
            }

            midCurrentY += bandH
        }

        // Column 1 -> Column 2: Branching Ribbons to Destinations
        var destCurrentY = topY
        destNodes.take(6).forEach { dest ->
            val fraction = (dest.amount / total).coerceIn(0.04f, 1f)
            val bandH = innerH * fraction

            val path = Path().apply {
                moveTo(midX + 8f, destCurrentY + bandH * 0.3f)
                cubicTo(
                    midX + 8f + (rightX - midX) * 0.5f, destCurrentY + bandH * 0.3f,
                    rightX - (rightX - midX) * 0.5f, destCurrentY + bandH * 0.5f,
                    rightX, destCurrentY + bandH * 0.5f,
                )
                lineTo(rightX, destCurrentY + bandH)
                cubicTo(
                    rightX - (rightX - midX) * 0.5f, destCurrentY + bandH,
                    midX + 8f + (rightX - midX) * 0.5f, destCurrentY + bandH * 0.7f,
                    midX + 8f, destCurrentY + bandH * 0.7f,
                )
                close()
            }

            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                val baseColor = android.graphics.Color.argb(
                    70,
                    (dest.color.red * 255).toInt(),
                    (dest.color.green * 255).toInt(),
                    (dest.color.blue * 255).toInt(),
                )
                color = baseColor
                style = Paint.Style.FILL
            }
            canvas.drawPath(path, ribbonPaint)

            // Right Dest label
            val destLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 19f
                textAlign = Paint.Align.RIGHT
            }
            val shortLabel = if (dest.label.length > 15) dest.label.take(13) + "…" else dest.label
            canvas.drawText(shortLabel, rightX - 10f, destCurrentY + bandH * 0.5f + 6f, destLabelPaint)

            destCurrentY += bandH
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

