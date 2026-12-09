package com.example.data.model

import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatWeight
import kotlin.math.roundToLong

// --- 1. AGRONOMY CALCULATORS ---

data class MoistureShrinkageResult(
    val dryWeightKg: Double,
    val waterLossKg: Double,
    val shrinkPercent: Double,
    val estimatedRevenue: Long
)

data class FertilizerDosageResult(
    val seedKg: Double,
    val ureaKg: Double,
    val npkKg: Double,
    val organicKg: Double,
    val estimatedYieldKg: Double
)

object AgronomyCalculatorEngine {
    /**
     * Standard SNI grain drying shrinkage formula:
     * W_dry = W_wet * (100 - M_initial) / (100 - M_target)
     */
    fun calculateMoistureShrinkage(
        wetWeightKg: Double,
        initialMoisturePct: Double,
        targetMoisturePct: Double,
        dryPricePerKg: Long
    ): MoistureShrinkageResult {
        val safeWet = wetWeightKg.coerceAtLeast(0.0)
        val safeInit = initialMoisturePct.coerceIn(5.0, 50.0)
        val safeTarget = targetMoisturePct.coerceIn(5.0, 45.0)
        val safePrice = dryPricePerKg.coerceAtLeast(0L)

        val dryWeight = if (safeTarget < 100.0) {
            (safeWet * (100.0 - safeInit) / (100.0 - safeTarget)).coerceAtLeast(0.0)
        } else 0.0
        val waterLoss = (safeWet - dryWeight).coerceAtLeast(0.0)
        val shrinkPct = if (safeWet > 0.0) (waterLoss / safeWet) * 100.0 else 0.0
        val revenue = (dryWeight * safePrice).roundToLong().coerceAtLeast(0L)
        return MoistureShrinkageResult(
            dryWeightKg = dryWeight,
            waterLossKg = waterLoss,
            shrinkPercent = shrinkPct,
            estimatedRevenue = revenue
        )
    }

    /**
     * Indonesian Balitsereal hybrid maize recommendation per hectare (70 x 20 cm):
     * Benih 18 kg/ha, Urea 300 kg/ha, NPK Phonska 300 kg/ha, Organik 1000 kg/ha, target 8 ton/ha.
     */
    fun calculateFertilizerDosage(areaHectares: Double): FertilizerDosageResult {
        val safeArea = areaHectares.coerceIn(0.0, 10_000.0)
        return FertilizerDosageResult(
            seedKg = safeArea * 18.0,
            ureaKg = safeArea * 300.0,
            npkKg = safeArea * 300.0,
            organicKg = safeArea * 1000.0,
            estimatedYieldKg = safeArea * 8000.0
        )
    }
}

// --- 2. PLANTING CALENDAR ENGINE (KALENDER TANAM HST OTOMATIS) ---

enum class MilestoneStatus(val label: String) {
    COMPLETED("Selesai"),
    OVERDUE("Terlewat"),
    DUE_NOW("Jadwal Aktif"),
    UPCOMING("Mendatang")
}

data class PlantingMilestone(
    val key: String,
    val hstStart: Long,
    val hstEnd: Long,
    val title: String,
    val actionDetail: String,
    val categoryLabel: String
)

data class PlotMilestoneItem(
    val milestone: PlantingMilestone,
    val status: MilestoneStatus,
    val daysUntilStart: Long
)

object PlantingCalendarEngine {
    val standardCornMilestones: List<PlantingMilestone> = listOf(
        PlantingMilestone(
            key = "pra_tanam",
            hstStart = 0L,
            hstEnd = 3L,
            title = "Olah Lahan & Pupuk Organik Dasar",
            actionDetail = "Pastikan saluran drainase lancar, tebar kompos/pupuk kandang 1 ton/ha, dan cek jarak tanam 70 × 20 cm.",
            categoryLabel = "Persiapan"
        ),
        PlantingMilestone(
            key = "pupuk_dasar",
            hstStart = 7L,
            hstEnd = 10L,
            title = "Pemupukan Dasar NPK Phonska & Urea 1",
            actionDetail = "Aplikasikan 50% dosis NPK Phonska + 35% dosis Urea tugal 5 cm dari pangkal batang saat tanah lembap.",
            categoryLabel = "Pemupukan"
        ),
        PlantingMilestone(
            key = "penyiangan_1",
            hstStart = 15L,
            hstEnd = 20L,
            title = "Penyiangan Gulma & Penyulaman",
            actionDetail = "Bersihkan gulma di sekitar larikan dan sulam benih yang tidak tumbuh agar populasi tanaman seragam.",
            categoryLabel = "Perawatan"
        ),
        PlantingMilestone(
            key = "pupuk_susulan",
            hstStart = 25L,
            hstEnd = 32L,
            title = "Pupuk Susulan Urea 2 & Pembumbunan",
            actionDetail = "Berikan sisa Urea + NPK susulan lalu bumbun pangkal batang untuk memperkuat akar penyangga terhadap angin.",
            categoryLabel = "Pemupukan"
        ),
        PlantingMilestone(
            key = "pantau_hama",
            hstStart = 40L,
            hstEnd = 50L,
            title = "Monitoring Ulat Grayak & Pengairan",
            actionDetail = "Periksa pucuk daun terhadap serangan Spodoptera frugiperda dan jaga ketersediaan air menjelang fase berbunga.",
            categoryLabel = "Proteksi"
        ),
        PlantingMilestone(
            key = "fase_berbunga",
            hstStart = 55L,
            hstEnd = 70L,
            title = "Kawal Penyerbukan & Pengisian Biji",
            actionDetail = "Fase kritis penentu bobot tongkol. Pastikan lahan tidak kekeringan dan hindari penyemprotan insektisida saat polen mekar.",
            categoryLabel = "Generatif"
        ),
        PlantingMilestone(
            key = "estimasi_panen",
            hstStart = 95L,
            hstEnd = 105L,
            title = "Cek Masak Fisiologis & Koordinasi Pengepul",
            actionDetail = "Periksa kelobot mengering dan lapisan hitam (black layer) pada biji. Hubungi mitra pengepul & siapkan lantai jemur.",
            categoryLabel = "Panen"
        )
    )

    fun buildScheduleForPlot(plot: CornPlot): List<PlotMilestoneItem> {
        val hst = plot.daysAfterPlanting
        val doneSet = plot.completedTasks.toSet()
        return standardCornMilestones.map { ms ->
            val status = when {
                ms.key in doneSet -> MilestoneStatus.COMPLETED
                hst > ms.hstEnd -> MilestoneStatus.OVERDUE
                hst in ms.hstStart..ms.hstEnd -> MilestoneStatus.DUE_NOW
                else -> MilestoneStatus.UPCOMING
            }
            PlotMilestoneItem(
                milestone = ms,
                status = status,
                daysUntilStart = (ms.hstStart - hst).coerceAtLeast(0L)
            )
        }
    }

    fun countActionableTasks(plots: List<CornPlot>): Int =
        plots.sumOf { plot ->
            buildScheduleForPlot(plot).count {
                it.status == MilestoneStatus.DUE_NOW || it.status == MilestoneStatus.OVERDUE
            }
        }

    fun estimatedDaysToHarvest(plot: CornPlot): Long =
        (100L - plot.daysAfterPlanting).coerceAtLeast(0L)
}

// --- 3. PER-PLOT PROFITABILITY, HPP & ROI ANALYTICS ---

data class PlotProfitability(
    val plot: CornPlot,
    val totalHarvestKg: Double,
    val yieldTonPerHa: Double,
    val totalRevenue: Long,
    val totalCost: Long,
    val netProfit: Long,
    val hppPerKg: Long,
    val roiPercent: Double?
)

object PlotProfitabilityEngine {
    fun analyze(
        plots: List<CornPlot>,
        harvests: List<HarvestRecord>,
        transactions: List<FinanceTransaction>
    ): List<PlotProfitability> {
        return plots.map { plot ->
            val key = plot.name.trim().lowercase()
            val plotHarvests = harvests.filter { it.plotName.trim().lowercase() == key }
            val totalHarvestKg = plotHarvests.sumOf { it.weightKg }
            val harvestRevenue = plotHarvests
                .filter { it.status == HarvestStatus.TERJUAL.name }
                .sumOf { it.totalRevenue }

            val linkedTx = transactions.filter { tx ->
                tx.plotName.trim().lowercase() == key ||
                    (tx.plotName.isBlank() && tx.title.lowercase().contains(key) && key.length >= 3)
            }
            val txIncome = linkedTx
                .filter { it.type == TransactionType.PEMASUKAN.name }
                .sumOf { it.amount }
            val totalCost = linkedTx
                .filter { it.type == TransactionType.PENGELUARAN.name }
                .sumOf { it.amount }

            // Avoid double counting revenue when harvest sale auto-created a transaction
            val totalRevenue = maxOf(harvestRevenue, txIncome)
            val netProfit = totalRevenue - totalCost
            val yieldTonPerHa = if (plot.areaHectares > 0.0) {
                (totalHarvestKg / 1000.0) / plot.areaHectares
            } else 0.0
            val hppPerKg = if (totalHarvestKg > 0.0 && totalCost > 0L) {
                (totalCost / totalHarvestKg).roundToLong()
            } else 0L
            val roiPercent = if (totalCost > 0L) {
                (netProfit.toDouble() / totalCost.toDouble()) * 100.0
            } else null

            PlotProfitability(
                plot = plot,
                totalHarvestKg = totalHarvestKg,
                yieldTonPerHa = yieldTonPerHa,
                totalRevenue = totalRevenue,
                totalCost = totalCost,
                netProfit = netProfit,
                hppPerKg = hppPerKg,
                roiPercent = roiPercent
            )
        }.sortedByDescending { it.netProfit }
    }
}

// --- 4. WHATSAPP COLLECTOR OFFER BUILDER ---

object WhatsAppOfferFormatter {
    fun normalizeIndonesianPhone(rawPhone: String): String? {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 8) return null
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62${digits.drop(1)}"
            else -> "62$digits"
        }
    }

    fun buildOfferMessage(
        farmerName: String,
        collector: CollectorPartner,
        readyHarvests: List<HarvestRecord>,
        plots: List<CornPlot>
    ): String {
        val availableStockKg = readyHarvests.sumOf { it.weightKg }
        val avgMoisture = if (readyHarvests.isNotEmpty()) {
            readyHarvests.map { it.moisturePercent }.average()
        } else 15.0
        val varieties = readyHarvests.map { it.variety }.distinct().ifEmpty {
            plots.map { it.variety }.distinct()
        }.joinToString(", ").ifBlank { "Jagung Hibrida" }
        val location = plots.firstOrNull()?.locationName?.ifBlank { collector.marketLocation }
            ?: collector.marketLocation

        return buildString {
            appendLine("Halo ${collector.name},")
            appendLine("Saya $farmerName (Petani AgroJagung) ingin menawarkan stok jagung pipilan:")
            if (availableStockKg > 0.0) {
                appendLine("- Stok Siap Jual: ${formatWeight(availableStockKg)}")
                appendLine("- Rata-rata Kadar Air: ${formatDecimal(avgMoisture, 1)}%")
            } else {
                appendLine("- Status: Persiapan panen (ingin konfirmasi harga & jadwal jemput)")
            }
            appendLine("- Varietas: $varieties")
            appendLine("- Lokasi Lahan: $location")
            appendLine("- Referensi Penawaran: ${formatRupiah(collector.offeredPricePerKg)}/kg (${collector.pickupSchedule})")
            append("Apakah bisa dijadwalkan penimbangan/penjemputan? Terima kasih.")
        }
    }
}
