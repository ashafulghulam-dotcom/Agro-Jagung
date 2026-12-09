package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CornPlot
import com.example.data.model.FinanceTransaction
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.PlotProfitabilityEngine
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.util.ReportExporter
import com.example.viewmodel.MonthlySummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app metadata strings match AgroJagung identity and copyright`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AgroJagung", context.getString(R.string.app_name))
        assertEquals("Copyright © Muhammad Ashaful Ghulam", context.getString(R.string.copyright_notice))
        assertTrue(context.getString(R.string.menu_calendar_roi).isNotBlank())
    }

    @Test
    fun `report exporter generates valid UTF-8 BOM CSV file with all farm sections`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val plot = CornPlot(
            id = "plot-1",
            name = "Blok Utama",
            variety = "Bisi 18",
            areaHectares = 1.5,
            locationName = "Lamongan"
        )
        val harvest = HarvestRecord(
            id = "h-1",
            plotName = "Blok Utama",
            variety = "Bisi 18",
            weightKg = 6000.0,
            moisturePercent = 14.2,
            pricePerKg = 5200L,
            totalRevenue = 31_200_000L,
            status = HarvestStatus.TERJUAL.name,
            harvestDateMillis = 1_770_000_000_000L
        )
        val tx = FinanceTransaction(
            id = "tx-1",
            title = "Beli Pupuk NPK",
            type = TransactionType.PENGELUARAN.name,
            category = TransactionCategory.PUPUK.name,
            amount = 4_500_000L,
            monthKey = "2026-03",
            transactionDateMillis = 1_770_000_000_000L,
            plotName = "Blok Utama"
        )
        val inv = InventoryItem(
            id = "inv-1",
            name = "Urea Subsidi",
            category = InventoryCategory.PUPUK.name,
            quantity = 120.0,
            unit = "kg",
            minStockThreshold = 50.0,
            unitPrice = 2500L
        )
        val summary = MonthlySummary(
            monthKey = "2026-03",
            totalIncome = 31_200_000L,
            totalExpense = 4_500_000L,
            netProfit = 26_700_000L,
            expenseByCategory = mapOf(TransactionCategory.PUPUK to 4_500_000L),
            transactions = listOf(tx)
        )
        val profitability = PlotProfitabilityEngine.analyze(listOf(plot), listOf(harvest), listOf(tx))

        val csvFile = ReportExporter.generateCsvFile(
            context = context,
            farmerName = "Petani Uji",
            plots = listOf(plot),
            harvests = listOf(harvest),
            inventory = listOf(inv),
            monthlySummary = summary,
            plotProfitability = profitability
        )
        assertTrue(csvFile.exists())
        val csvContent = csvFile.readText(Charsets.UTF_8)
        assertTrue("CSV must start with UTF-8 BOM for Excel", csvContent.startsWith("\uFEFF"))
        assertTrue(csvContent.contains("LAPORAN USAHA TANI AGROJAGUNG"))
        assertTrue(csvContent.contains("ANALISIS PROFITABILITAS & HPP PER BLOK LAHAN"))
        assertTrue(csvContent.contains("Blok Utama"))
        assertTrue(csvContent.contains("Beli Pupuk NPK"))
        assertTrue(csvContent.contains("Urea Subsidi"))
        assertTrue(csvContent.contains("Copyright © Muhammad Ashaful Ghulam"))
    }
}
