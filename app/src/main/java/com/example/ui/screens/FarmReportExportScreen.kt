package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.HarvestRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MarketPricePoint
import com.example.data.model.PlotProfitability
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.util.ReportExporter
import com.example.util.formatDecimal
import com.example.util.formatMonthKeyIndonesian
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import com.example.util.formatWeight
import com.example.viewmodel.MonthlySummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmReportExportScreen(
    farmerName: String,
    plots: List<CornPlot>,
    harvests: List<HarvestRecord>,
    collectors: List<CollectorPartner>,
    marketPrices: List<MarketPricePoint>,
    inventory: List<InventoryItem>,
    monthlySummary: MonthlySummary,
    plotProfitability: List<PlotProfitability>,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val totalAreaHa = plots.sumOf { it.areaHectares }
    val totalHarvestKg = harvests.sumOf { it.weightKg }
    val avgMoisture = if (harvests.isNotEmpty()) harvests.map { it.moisturePercent }.average() else 0.0
    val latestDryPrice = marketPrices.lastOrNull()?.dryKernelPrice ?: 0L
    val lowStockCount = inventory.count { it.quantity <= it.minStockThreshold }
    val monthLabel = formatMonthKeyIndonesian(monthlySummary.monthKey)

    val shareableReportText = remember(
        farmerName, plots, harvests, collectors, marketPrices, inventory, monthlySummary, plotProfitability
    ) {
        buildString {
            appendLine("=== LAPORAN USAHA TANI AGROJAGUNG ===")
            appendLine("Petani: $farmerName")
            appendLine("Tanggal Cetak: ${formatShortDate(System.currentTimeMillis())}")
            appendLine("Periode Keuangan: $monthLabel")
            appendLine()
            appendLine("[1] HULU - LAHAN & TANAM")
            appendLine("- Jumlah Blok Lahan: ${plots.size}")
            appendLine("- Total Luas Tanam: ${formatDecimal(totalAreaHa, 2)} ha")
            appendLine()
            appendLine("[2] TENGAH - MANAJEMEN PANEN")
            appendLine("- Total Catatan Panen: ${harvests.size}")
            appendLine("- Akumulasi Bobot: ${formatWeight(totalHarvestKg)}")
            appendLine("- Rata-rata Kadar Air: ${formatDecimal(avgMoisture, 1)}%")
            appendLine()
            appendLine("[3] HILIR - PASAR & PENGEPUL")
            appendLine("- Harga Pipilan Kering Terkini: ${if (latestDryPrice > 0) "${formatRupiah(latestDryPrice)}/kg" else "Belum tercatat"}")
            appendLine("- Mitra Pengepul Aktif: ${collectors.size}")
            appendLine()
            appendLine("[4] KEUANGAN BULANAN ($monthLabel)")
            appendLine("- Pemasukan: ${formatRupiah(monthlySummary.totalIncome)}")
            appendLine("- Pengeluaran: ${formatRupiah(monthlySummary.totalExpense)}")
            appendLine("- Laba Bersih: ${formatRupiah(monthlySummary.netProfit)}")
            if (plotProfitability.isNotEmpty()) {
                appendLine()
                appendLine("[5] PROFITABILITAS & HPP PER BLOK")
                plotProfitability.take(5).forEach { p ->
                    val hppStr = if (p.hppPerKg > 0) "${formatRupiah(p.hppPerKg)}/kg" else "-"
                    appendLine("- ${p.plot.name}: Yield ${formatDecimal(p.yieldTonPerHa, 1)} t/ha | HPP $hppStr | Laba ${formatRupiah(p.netProfit)}")
                }
            }
            appendLine()
            appendLine("[6] INVENTARIS PUPUK & SAPRODI")
            appendLine("- Total Item Gudang: ${inventory.size}")
            appendLine("- Item Stok Menipis: $lowStockCount")
            appendLine()
            appendLine("Dibuat dengan AgroJagung • Copyright © Muhammad Ashaful Ghulam")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ekspor & Laporan Eksekutif") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("export_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Primary PDF & CSV Professional Export Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                val pdfFile = ReportExporter.generatePdfFile(
                                    context = context,
                                    farmerName = farmerName,
                                    plots = plots,
                                    harvests = harvests,
                                    collectors = collectors,
                                    marketPrices = marketPrices,
                                    inventory = inventory,
                                    monthlySummary = monthlySummary,
                                    plotProfitability = plotProfitability
                                )
                                val ok = ReportExporter.shareExportedFile(
                                    context = context,
                                    file = pdfFile,
                                    mimeType = "application/pdf",
                                    chooserTitle = "Bagikan Laporan PDF AgroJagung"
                                )
                                if (ok) onFeedback("Dokumen PDF siap dibagikan (${pdfFile.name}).")
                                else onFeedback("Tidak ada aplikasi untuk membuka/membagikan PDF.")
                            }.onFailure { err ->
                                onFeedback("Gagal membuat PDF: ${err.localizedMessage ?: "error"}")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor PDF")
                    }

                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                val csvFile = ReportExporter.generateCsvFile(
                                    context = context,
                                    farmerName = farmerName,
                                    plots = plots,
                                    harvests = harvests,
                                    inventory = inventory,
                                    monthlySummary = monthlySummary,
                                    plotProfitability = plotProfitability
                                )
                                val ok = ReportExporter.shareExportedFile(
                                    context = context,
                                    file = csvFile,
                                    mimeType = "text/csv",
                                    chooserTitle = "Bagikan Laporan Excel/CSV AgroJagung"
                                )
                                if (ok) onFeedback("File CSV Excel siap dibagikan (${csvFile.name}).")
                                else onFeedback("Tidak ada aplikasi untuk membagikan CSV.")
                            }.onFailure { err ->
                                onFeedback("Gagal membuat CSV: ${err.localizedMessage ?: "error"}")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor CSV")
                    }
                }
            }

            // Text Share & Copy Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Usaha Tani AgroJagung - $monthLabel")
                                putExtra(Intent.EXTRA_TEXT, shareableReportText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan Teks"))
                            }.onFailure {
                                onFeedback("Tidak ditemukan aplikasi untuk membagikan laporan.")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_report_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan Teks")
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Laporan AgroJagung", shareableReportText))
                            onFeedback("Ringkasan laporan berhasil disalin ke clipboard.")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("copy_report_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin")
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Pratinjau Laporan $monthLabel", style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        ReportMetricLine("Blok Lahan Hulu", "${plots.size} blok (${formatDecimal(totalAreaHa, 2)} ha)")
                        ReportMetricLine("Total Hasil Panen", formatWeight(totalHarvestKg))
                        ReportMetricLine("Rata-rata Kadar Air", "${formatDecimal(avgMoisture, 1)}%")
                        ReportMetricLine("Mitra Pengepul", "${collectors.size} pengepul")
                        ReportMetricLine("Harga Pipilan Kering", if (latestDryPrice > 0) "${formatRupiah(latestDryPrice)}/kg" else "-")
                        HorizontalDivider()
                        ReportMetricLine("Pemasukan $monthLabel", formatRupiah(monthlySummary.totalIncome))
                        ReportMetricLine("Pengeluaran $monthLabel", formatRupiah(monthlySummary.totalExpense))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Laba Bersih", style = MaterialTheme.typography.titleSmall)
                            Text(
                                formatRupiah(monthlySummary.netProfit),
                                style = MonoKpiMedium,
                                color = ProfitEmerald
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = shareableReportText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportMetricLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}
