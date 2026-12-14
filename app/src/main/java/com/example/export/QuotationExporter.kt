package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.SavedCalculation
import com.example.domain.CurrencyFormatter
import java.io.File
import java.io.FileOutputStream

object QuotationExporter {

    fun generatePdfQuotation(context: Context, calc: SavedCalculation): Result<File> {
        return try {
            val dir = File(context.cacheDir, "quotations").apply { mkdirs() }
            val safeName = calc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "Quote" }
            val file = File(dir, "GoldMate_${safeName}_${System.currentTimeMillis()}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Matte Black Header Banner
            val headerPaint = Paint().apply { color = Color.parseColor("#111114") }
            canvas.drawRect(0f, 0f, 595f, 130f, headerPaint)

            val goldPaint = Paint().apply {
                color = Color.parseColor("#D4AF37")
                textSize = 26f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val whiteSubPaint = Paint().apply {
                color = Color.parseColor("#E6E2D8")
                textSize = 12f
                isAntiAlias = true
            }
            canvas.drawText("GOLDMATE", 40f, 56f, goldPaint)
            canvas.drawText("Smart Jewellery Cost Quotation  |  Calculate Smarter. Buy with Confidence.", 40f, 82f, whiteSubPaint)
            canvas.drawText("Generated: ${CurrencyFormatter.formatTimestamp(System.currentTimeMillis())}", 40f, 106f, whiteSubPaint)

            val titlePaint = Paint().apply {
                color = Color.parseColor("#161513")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val labelPaint = Paint().apply {
                color = Color.parseColor("#55524B")
                textSize = 13f
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = Color.parseColor("#161513")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E0D7C5")
                strokeWidth = 1f
            }

            var y = 175f
            canvas.drawText(calc.title.ifBlank { "${calc.purity} ${calc.metalType} Jewellery" }, 40f, y, titlePaint)
            y += 24f
            if (!calc.shopName.isNullOrBlank()) {
                canvas.drawText("Showroom / Shop: ${calc.shopName}", 40f, y, labelPaint)
                y += 22f
            }
            canvas.drawText("Metal: ${calc.metalType} (${calc.purity})   |   Net Weight: ${CurrencyFormatter.formatGrams(calc.weightGrams)}", 40f, y, labelPaint)
            y += 24f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 28f

            val rows = listOf(
                "Rate per gram" to CurrencyFormatter.formatInr(calc.ratePerGram),
                "Base Metal Value (${CurrencyFormatter.formatGrams(calc.weightGrams)})" to CurrencyFormatter.formatInr(calc.metalValue),
                "Making Charges (${if (calc.makingChargeType == "PERCENTAGE") "${calc.makingChargeInput}%" else "Fixed"})" to CurrencyFormatter.formatInr(calc.makingChargeAmount),
                "Wastage (${calc.wastagePercentage}%)" to CurrencyFormatter.formatInr(calc.wastageAmount),
                "Stone / Gem Charges" to CurrencyFormatter.formatInr(calc.stoneCharges),
                "Subtotal (Before GST)" to CurrencyFormatter.formatInr(calc.subtotal),
                "GST (${calc.gstPercentage}%)" to CurrencyFormatter.formatInr(calc.gstAmount)
            )

            rows.forEach { (label, value) ->
                canvas.drawText(label, 40f, y, labelPaint)
                canvas.drawText(value, 555f, y, valuePaint)
                y += 28f
                canvas.drawLine(40f, y - 12f, 555f, y - 12f, linePaint)
            }

            y += 14f
            val totalBoxPaint = Paint().apply { color = Color.parseColor("#F5EBD0") }
            canvas.drawRect(36f, y - 26f, 559f, y + 18f, totalBoxPaint)
            val totalLabelPaint = Paint().apply {
                color = Color.parseColor("#161513")
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val totalValPaint = Paint().apply {
                color = Color.parseColor("#8C6610")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            canvas.drawText("FINAL JEWELLERY PRICE", 48f, y + 2f, totalLabelPaint)
            canvas.drawText(CurrencyFormatter.formatInr(calc.finalPrice), 548f, y + 2f, totalValPaint)

            y += 58f
            val disclaimerPaint = Paint().apply {
                color = Color.parseColor("#757168")
                textSize = 10f
                isAntiAlias = true
            }
            canvas.drawText("Disclaimer: Estimate generated via GoldMate. Verify BIS HUID hallmark, net weight, and invoice terms in showroom.", 40f, y, disclaimerPaint)

            document.finishPage(page)
            FileOutputStream(file).use { out -> document.writeTo(out) }
            document.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdfQuotation(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "GoldMate Jewellery Quotation")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF Quotation"))
    }

    fun buildWhatsAppMessage(calc: SavedCalculation): String {
        val makingTag = if (calc.makingChargeType == "PERCENTAGE") "${calc.makingChargeInput}%" else "Fixed"
        return buildString {
            appendLine("*GoldMate Jewellery Quotation*")
            appendLine("Item: ${calc.title.ifBlank { "${calc.purity} ${calc.metalType}" }}")
            if (!calc.shopName.isNullOrBlank()) appendLine("Shop: ${calc.shopName}")
            appendLine("Purity: ${calc.purity} | Weight: ${CurrencyFormatter.formatGrams(calc.weightGrams)}")
            appendLine("Rate/g: ${CurrencyFormatter.formatInr(calc.ratePerGram)}")
            appendLine("-------------------------")
            appendLine("Metal Value: ${CurrencyFormatter.formatInr(calc.metalValue)}")
            appendLine("Making ($makingTag): ${CurrencyFormatter.formatInr(calc.makingChargeAmount)}")
            appendLine("Wastage (${calc.wastagePercentage}%): ${CurrencyFormatter.formatInr(calc.wastageAmount)}")
            if (calc.stoneCharges > 0.0) {
                appendLine("Stone Charges: ${CurrencyFormatter.formatInr(calc.stoneCharges)}")
            }
            appendLine("Subtotal: ${CurrencyFormatter.formatInr(calc.subtotal)}")
            appendLine("GST (${calc.gstPercentage}%): ${CurrencyFormatter.formatInr(calc.gstAmount)}")
            appendLine("*Final Price: ${CurrencyFormatter.formatInr(calc.finalPrice)}*")
            appendLine("Calculated with GoldMate")
        }
    }

    fun shareViaWhatsApp(context: Context, calc: SavedCalculation) {
        val message = buildWhatsAppMessage(calc)
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Share Quotation"))
        }
    }
}
