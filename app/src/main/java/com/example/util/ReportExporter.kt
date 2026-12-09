package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.HarvestRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MarketPricePoint
import com.example.data.model.PlotProfitability
import com.example.data.model.TransactionCategory
import com.example.viewmodel.MonthlySummary
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else cleaned
    }

    fun generateCsvFile(
        context: Context,
        farmerName: String,
        plots: List<CornPlot>,
        harvests: List<HarvestRecord>,
        inventory: List<InventoryItem>,
        monthlySummary: MonthlySummary,
        plotProfitability: List<PlotProfitability>
    ): File {
        val safeMonth = monthlySummary.monthKey.replace("[^0-9\\-]".toRegex(), "")
        val file = File(exportDir(context), "Laporan_AgroJagung_${safeMonth}.csv")
        val csv = buildString {
            // UTF-8 BOM for Microsoft Excel compatibility
            append('\uFEFF')
            appendLine("LAPORAN USAHA TANI AGROJAGUNG")
            appendLine("Petani,${csvEscape(farmerName)}")
            appendLine("Periode,${csvEscape(formatMonthKeyIndonesian(monthlySummary.monthKey))}")
            appendLine("Tanggal Cetak,${csvEscape(formatShortDate(System.currentTimeMillis()))}")
            appendLine()

            appendLine("RINGKASAN KEUANGAN BULANAN")
            appendLine("Pemasukan,${monthlySummary.totalIncome}")
            appendLine("Pengeluaran,${monthlySummary.totalExpense}")
            appendLine("Laba Bersih,${monthlySummary.netProfit}")
            appendLine()

            appendLine("BUKU KAS (${formatMonthKeyIndonesian(monthlySummary.monthKey)})")
            appendLine("Tanggal,Uraian,Tipe,Kategori,Blok Lahan,Nominal (Rp),Catatan")
            monthlySummary.transactions.forEach { tx ->
                val cat = TransactionCategory.fromRaw(tx.category).label
                appendLine(
                    listOf(
                        formatShortDate(tx.transactionDateMillis),
                        tx.title,
                        tx.type,
                        cat,
                        tx.plotName.ifBlank { "-" },
                        tx.amount.toString(),
                        tx.notes
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            appendLine()

            appendLine("ANALISIS PROFITABILITAS & HPP PER BLOK LAHAN")
            appendLine("Blok Lahan,Varietas,Luas (ha),Panen (kg),Yield (ton/ha),Pendapatan (Rp),Biaya (Rp),Laba (Rp),HPP/kg (Rp),ROI (%)")
            plotProfitability.forEach { p ->
                appendLine(
                    listOf(
                        p.plot.name,
                        p.plot.variety,
                        formatDecimal(p.plot.areaHectares, 2),
                        formatDecimal(p.totalHarvestKg, 1),
                        formatDecimal(p.yieldTonPerHa, 2),
                        p.totalRevenue.toString(),
                        p.totalCost.toString(),
                        p.netProfit.toString(),
                        p.hppPerKg.toString(),
                        p.roiPercent?.let { formatDecimal(it, 1) } ?: "-"
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            appendLine()

            appendLine("CATATAN PANEN")
            appendLine("Tanggal,Blok Lahan,Varietas,Bobot (kg),Kadar Air (%),Mutu,Harga/kg,Total (Rp),Pengepul,Status")
            harvests.forEach { h ->
                appendLine(
                    listOf(
                        formatShortDate(h.harvestDateMillis),
                        h.plotName,
                        h.variety,
                        formatDecimal(h.weightKg, 1),
                        formatDecimal(h.moisturePercent, 1),
                        h.qualityGrade,
                        h.pricePerKg.toString(),
                        h.totalRevenue.toString(),
                        h.buyerName.ifBlank { "-" },
                        h.status
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            appendLine()

            appendLine("INVENTARIS PUPUK & SAPRODI")
            appendLine("Nama Barang,Kategori,Stok,Satuan,Batas Minimal,Harga Satuan (Rp)")
            inventory.forEach { inv ->
                appendLine(
                    listOf(
                        inv.name,
                        inv.category,
                        formatDecimal(inv.quantity, 1),
                        inv.unit,
                        formatDecimal(inv.minStockThreshold, 1),
                        inv.unitPrice.toString()
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            appendLine()
            appendLine("Copyright © Muhammad Ashaful Ghulam")
        }
        file.writeText(csv, Charsets.UTF_8)
        return file
    }

    fun generatePdfFile(
        context: Context,
        farmerName: String,
        plots: List<CornPlot>,
        harvests: List<HarvestRecord>,
        collectors: List<CollectorPartner>,
        marketPrices: List<MarketPricePoint>,
        inventory: List<InventoryItem>,
        monthlySummary: MonthlySummary,
        plotProfitability: List<PlotProfitability>
    ): File {
        val safeMonth = monthlySummary.monthKey.replace("[^0-9\\-]".toRegex(), "")
        val file = File(exportDir(context), "Laporan_AgroJagung_${safeMonth}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val greenDark = Color.parseColor("#1B5E38")
        val greenSoft = Color.parseColor("#EAF5EE")
        val goldAccent = Color.parseColor("#B87B00")
        val inkDark = Color.parseColor("#1D2922")
        val inkMuted = Color.parseColor("#54635A")
        val borderGray = Color.parseColor("#D6E0DA")

        val headerBgPaint = Paint().apply { color = greenDark }
        val cardBgPaint = Paint().apply { color = greenSoft }
        val linePaint = Paint().apply {
            color = borderGray
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7F3E0")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = greenDark
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 9.5f
        }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccent
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Top Executive Banner
        canvas.drawRect(0f, 0f, 595f, 92f, headerBgPaint)
        canvas.drawText("LAPORAN EKSEKUTIF AGROJAGUNG", 36f, 40f, titlePaint)
        val monthLabel = formatMonthKeyIndonesian(monthlySummary.monthKey)
        canvas.drawText(
            "Petani: $farmerName  •  Periode: $monthLabel  •  Cetak: ${formatShortDate(System.currentTimeMillis())}",
            36f,
            64f,
            subHeaderPaint
        )

        var y = 116f

        // Financial Summary Box
        val summaryRect = RectF(36f, y, 559f, y + 74f)
        canvas.drawRoundRect(summaryRect, 12f, 12f, cardBgPaint)
        canvas.drawText("RINGKASAN KEUANGAN ($monthLabel)", 52f, y + 22f, sectionPaint)
        canvas.drawText("Pemasukan: ${formatRupiah(monthlySummary.totalIncome)}", 52f, y + 44f, bodyBoldPaint)
        canvas.drawText("Pengeluaran: ${formatRupiah(monthlySummary.totalExpense)}", 230f, y + 44f, bodyBoldPaint)
        canvas.drawText("Laba Bersih: ${formatRupiah(monthlySummary.netProfit)}", 52f, y + 62f, goldPaint)
        y += 96f

        // Operational Hulu-Hilir Metrics
        val totalHa = plots.sumOf { it.areaHectares }
        val totalKg = harvests.sumOf { it.weightKg }
        val avgMoisture = if (harvests.isNotEmpty()) harvests.map { it.moisturePercent }.average() else 0.0
        val latestDryPrice = marketPrices.lastOrNull()?.dryKernelPrice ?: 0L
        val lowStock = inventory.count { it.quantity <= it.minStockThreshold }

        canvas.drawText("1. RINGKASAN OPERASIONAL HULU KE HILIR", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText("• Blok Lahan Aktif: ${plots.size} blok (${formatDecimal(totalHa, 2)} ha)", 44f, y, bodyPaint)
        canvas.drawText("• Mitra Pengepul: ${collectors.size} mitra", 315f, y, bodyPaint)
        y += 16f
        canvas.drawText("• Total Panen: ${formatWeight(totalKg)} (${harvests.size} catatan)", 44f, y, bodyPaint)
        canvas.drawText("• Harga Kering Terkini: ${if (latestDryPrice > 0) "${formatRupiah(latestDryPrice)}/kg" else "-"}", 315f, y, bodyPaint)
        y += 16f
        canvas.drawText("• Rata-rata Kadar Air: ${formatDecimal(avgMoisture, 1)}%", 44f, y, bodyPaint)
        canvas.drawText("• Stok Gudang: ${inventory.size} item ($lowStock menipis)", 315f, y, bodyPaint)
        y += 20f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        // Profitability & HPP per Plot
        canvas.drawText("2. ANALISIS PROFITABILITAS & HPP PER BLOK LAHAN", 36f, y, sectionPaint)
        y += 18f
        if (plotProfitability.isEmpty()) {
            canvas.drawText("Belum ada data blok lahan tercatat.", 44f, y, mutedPaint)
            y += 18f
        } else {
            canvas.drawText("Blok Lahan", 44f, y, bodyBoldPaint)
            canvas.drawText("Yield", 185f, y, bodyBoldPaint)
            canvas.drawText("HPP/kg", 265f, y, bodyBoldPaint)
            canvas.drawText("Laba Bersih", 365f, y, bodyBoldPaint)
            canvas.drawText("ROI", 495f, y, bodyBoldPaint)
            y += 14f
            plotProfitability.take(6).forEach { p ->
                canvas.drawText("${p.plot.name.take(22)} (${formatDecimal(p.plot.areaHectares, 1)} ha)", 44f, y, bodyPaint)
                canvas.drawText("${formatDecimal(p.yieldTonPerHa, 1)} t/ha", 185f, y, bodyPaint)
                canvas.drawText(if (p.hppPerKg > 0) formatRupiah(p.hppPerKg) else "-", 265f, y, bodyPaint)
                canvas.drawText(formatRupiah(p.netProfit), 365f, y, bodyPaint)
                canvas.drawText(p.roiPercent?.let { "${formatDecimal(it, 0)}%" } ?: "-", 495f, y, bodyPaint)
                y += 15f
            }
        }
        y += 10f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        // Recent Transactions Table
        canvas.drawText("3. TRANSAKSI KEUANGAN TERBARU ($monthLabel)", 36f, y, sectionPaint)
        y += 18f
        if (monthlySummary.transactions.isEmpty()) {
            canvas.drawText("Belum ada transaksi pada bulan ini.", 44f, y, mutedPaint)
            y += 16f
        } else {
            monthlySummary.transactions.take(10).forEach { tx ->
                if (y > 760f) return@forEach
                val sign = if (tx.type == "PEMASUKAN") "+" else "-"
                val plotSuffix = if (tx.plotName.isNotBlank()) " [${tx.plotName}]" else ""
                canvas.drawText(
                    "${formatShortDate(tx.transactionDateMillis)}  ${tx.title.take(32)}$plotSuffix",
                    44f,
                    y,
                    bodyPaint
                )
                canvas.drawText("$sign${formatRupiah(tx.amount)}", 435f, y, bodyBoldPaint)
                y += 15f
            }
        }

        // Footer
        canvas.drawLine(36f, 792f, 559f, 792f, linePaint)
        canvas.drawText(
            "Dokumen dihasilkan secara digital oleh AgroJagung • Copyright © Muhammad Ashaful Ghulam",
            36f,
            812f,
            mutedPaint
        )

        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    fun shareExportedFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        }.getOrDefault(false)
    }
}
