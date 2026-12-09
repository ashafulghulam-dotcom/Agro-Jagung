package com.example

import com.example.data.model.AgronomyCalculatorEngine
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.FinanceTransaction
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.MilestoneStatus
import com.example.data.model.PlantingCalendarEngine
import com.example.data.model.PlotProfitabilityEngine
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WhatsAppOfferFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgronomyAnalyticsTest {

    @Test
    fun moistureShrinkage_followsSniDryMatterConservation() {
        // 1000 kg at 28% moisture dried to 14% moisture => 1000 * 72 / 86 = 837.2093 kg
        val result = AgronomyCalculatorEngine.calculateMoistureShrinkage(
            wetWeightKg = 1000.0,
            initialMoisturePct = 28.0,
            targetMoisturePct = 14.0,
            dryPricePerKg = 5500L
        )
        assertEquals(837.21, result.dryWeightKg, 0.05)
        assertEquals(162.79, result.waterLossKg, 0.05)
        assertEquals(16.28, result.shrinkPercent, 0.05)
        assertEquals(4_604_651L, result.estimatedRevenue)
    }

    @Test
    fun fertilizerDosage_scalesLinearlyWithHectares() {
        val result = AgronomyCalculatorEngine.calculateFertilizerDosage(areaHectares = 2.5)
        assertEquals(45.0, result.seedKg, 0.01)
        assertEquals(750.0, result.ureaKg, 0.01)
        assertEquals(750.0, result.npkKg, 0.01)
        assertEquals(2500.0, result.organicKg, 0.01)
        assertEquals(20_000.0, result.estimatedYieldKg, 0.01)
    }

    @Test
    fun plantingCalendar_classifiesCompletedOverdueDueAndUpcoming() {
        val plot = CornPlot(
            id = "plot-1",
            name = "Blok A1",
            variety = "Bisi 18",
            areaHectares = 1.5,
            daysAfterPlanting = 28L,
            completedTasks = listOf("pra_tanam", "pupuk_dasar")
        )
        val schedule = PlantingCalendarEngine.buildScheduleForPlot(plot)
        val byKey = schedule.associateBy { it.milestone.key }

        assertEquals(MilestoneStatus.COMPLETED, byKey["pra_tanam"]?.status)
        assertEquals(MilestoneStatus.COMPLETED, byKey["pupuk_dasar"]?.status)
        assertEquals(MilestoneStatus.OVERDUE, byKey["penyiangan_1"]?.status) // 15-20 HST
        assertEquals(MilestoneStatus.DUE_NOW, byKey["pupuk_susulan"]?.status) // 25-32 HST
        assertEquals(MilestoneStatus.UPCOMING, byKey["pantau_hama"]?.status) // 40-50 HST
        assertEquals(12L, byKey["pantau_hama"]?.daysUntilStart)

        // Actionable tasks = OVERDUE (1) + DUE_NOW (1) = 2
        assertEquals(2, PlantingCalendarEngine.countActionableTasks(listOf(plot)))
        assertEquals(72L, PlantingCalendarEngine.estimatedDaysToHarvest(plot))
    }

    @Test
    fun plotProfitability_computesYieldHppNetProfitAndRoiWithoutDoubleCounting() {
        val plotA = CornPlot(
            id = "pA",
            name = "Blok Utara",
            variety = "NK Perkasa",
            areaHectares = 2.0
        )
        val plotB = CornPlot(
            id = "pB",
            name = "Blok Selatan",
            variety = "Pioneer P32",
            areaHectares = 1.0
        )

        val harvests = listOf(
            HarvestRecord(
                id = "h1",
                plotName = "Blok Utara",
                variety = "NK Perkasa",
                weightKg = 10_000.0,
                pricePerKg = 5_000L,
                totalRevenue = 50_000_000L,
                status = HarvestStatus.TERJUAL.name
            )
        )

        val transactions = listOf(
            // Auto-recorded income from the same harvest sale (should NOT double count)
            FinanceTransaction(
                id = "t1",
                title = "Penjualan Panen Blok Utara",
                type = TransactionType.PEMASUKAN.name,
                category = TransactionCategory.PENJUALAN_PANEN.name,
                amount = 50_000_000L,
                plotName = "Blok Utara"
            ),
            // Fertilizer + seed cost linked to Blok Utara
            FinanceTransaction(
                id = "t2",
                title = "Pembelian Urea & NPK",
                type = TransactionType.PENGELUARAN.name,
                category = TransactionCategory.PUPUK.name,
                amount = 15_000_000L,
                plotName = "Blok Utara"
            ),
            FinanceTransaction(
                id = "t3",
                title = "Upah Tanam & Panen",
                type = TransactionType.PENGELUARAN.name,
                category = TransactionCategory.TENAGA_KERJA.name,
                amount = 5_000_000L,
                plotName = "Blok Utara"
            )
        )

        val results = PlotProfitabilityEngine.analyze(listOf(plotA, plotB), harvests, transactions)
        assertEquals(2, results.size)

        val resA = results.first { it.plot.id == "pA" }
        assertEquals(10_000.0, resA.totalHarvestKg, 0.01)
        assertEquals(5.0, resA.yieldTonPerHa, 0.01)
        assertEquals(50_000_000L, resA.totalRevenue)
        assertEquals(20_000_000L, resA.totalCost)
        assertEquals(30_000_000L, resA.netProfit)
        assertEquals(2_000L, resA.hppPerKg)
        assertNotNull(resA.roiPercent)
        assertEquals(150.0, resA.roiPercent!!, 0.01)

        val resB = results.first { it.plot.id == "pB" }
        assertEquals(0L, resB.totalCost)
        assertEquals(0L, resB.hppPerKg)
        assertNull(resB.roiPercent)
    }

    @Test
    fun whatsAppOfferFormatter_normalizesIndonesianPhonesAndBuildsMessage() {
        assertEquals("6281234567890", WhatsAppOfferFormatter.normalizeIndonesianPhone("0812-3456-7890"))
        assertEquals("6281234567890", WhatsAppOfferFormatter.normalizeIndonesianPhone("+62 812 3456 7890"))
        assertEquals("6281234567890", WhatsAppOfferFormatter.normalizeIndonesianPhone("81234567890"))
        assertNull(WhatsAppOfferFormatter.normalizeIndonesianPhone("1234"))

        val collector = CollectorPartner(
            id = "c1",
            name = "UD Jagung Makmur",
            marketLocation = "Tuban",
            phone = "081234567890",
            offeredPricePerKg = 5400L,
            pickupSchedule = "Senin & Kamis"
        )
        val readyHarvest = HarvestRecord(
            id = "h1",
            plotName = "Blok A",
            variety = "Bisi 18",
            weightKg = 2500.0,
            moisturePercent = 14.5,
            status = HarvestStatus.SIAP_JUAL.name
        )
        val msg = WhatsAppOfferFormatter.buildOfferMessage(
            farmerName = "Pak Budi",
            collector = collector,
            readyHarvests = listOf(readyHarvest),
            plots = listOf(CornPlot(name = "Blok A", variety = "Bisi 18", locationName = "Tuban Timur"))
        )
        assertTrue(msg.contains("UD Jagung Makmur"))
        assertTrue(msg.contains("Pak Budi"))
        assertTrue(msg.contains("Bisi 18"))
        assertTrue(msg.contains("14,5%") || msg.contains("14.5%"))
    }
}
