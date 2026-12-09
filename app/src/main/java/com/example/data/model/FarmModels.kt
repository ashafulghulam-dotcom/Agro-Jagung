package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GrowthStage(val label: String, val hstRange: String) {
    PERSIAPAN("Persiapan Lahan", "Pra-tanam"),
    TANAM("Fase Tanam", "0-14 HST"),
    VEGETATIF("Vegetatif", "15-45 HST"),
    BERBUNGA("Berbunga", "46-65 HST"),
    PENGISIAN_BIJI("Pengisian Biji", "66-90 HST"),
    SIAP_PANEN("Siap Panen", "91-105 HST"),
    PANEN("Selesai Panen", ">105 HST");

    companion object {
        fun fromRaw(raw: String): GrowthStage =
            entries.firstOrNull { it.name == raw } ?: VEGETATIF
    }
}

enum class QualityGrade(val label: String, val moistureHint: String) {
    GRADE_A("Grade A (Super)", "KA 14-15%"),
    GRADE_B("Grade B (Standar)", "KA 16-18%"),
    GRADE_C("Grade C (Basah)", "KA >18%");

    companion object {
        fun fromRaw(raw: String): QualityGrade =
            entries.firstOrNull { it.name == raw } ?: GRADE_A
    }
}

enum class HarvestStatus(val label: String) {
    TERCATAT("Tercatat"),
    DIJEMUR("Proses Jemur"),
    SIAP_JUAL("Siap Jual"),
    TERJUAL("Terjual");

    companion object {
        fun fromRaw(raw: String): HarvestStatus =
            entries.firstOrNull { it.name == raw } ?: TERCATAT
    }
}

enum class CollectorStatus(val label: String) {
    AKTIF("Mitra Aktif"),
    TERJADWAL("Dijadwalkan"),
    SELESAI("Selesai Angkut");

    companion object {
        fun fromRaw(raw: String): CollectorStatus =
            entries.firstOrNull { it.name == raw } ?: AKTIF
    }
}

enum class TransactionType(val label: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: PENGELUARAN
    }
}

enum class TransactionCategory(val label: String, val defaultType: TransactionType) {
    PENJUALAN_PANEN("Penjualan Panen", TransactionType.PEMASUKAN),
    PUPUK("Pupuk", TransactionType.PENGELUARAN),
    BENIH("Benih Jagung", TransactionType.PENGELUARAN),
    PESTISIDA("Pestisida & Herbisida", TransactionType.PENGELUARAN),
    TENAGA_KERJA("Tenaga Kerja", TransactionType.PENGELUARAN),
    TRANSPORTASI("Angkutan & Logistik", TransactionType.PENGELUARAN),
    LAINNYA("Lainnya", TransactionType.PENGELUARAN);

    companion object {
        fun fromRaw(raw: String): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: LAINNYA
    }
}

enum class InventoryCategory(val label: String) {
    PUPUK("Pupuk"),
    BENIH("Benih"),
    PESTISIDA("Pestisida"),
    ALAT("Alat Tani");

    companion object {
        fun fromRaw(raw: String): InventoryCategory =
            entries.firstOrNull { it.name == raw } ?: PUPUK
    }
}

enum class AlertCategory(val label: String) {
    CUACA("Cuaca"),
    HARGA("Harga Pasar"),
    PENGEPUL("Pengepul"),
    PUPUK("Stok Pupuk"),
    PANEN("Panen");

    companion object {
        fun fromRaw(raw: String): AlertCategory =
            entries.firstOrNull { it.name == raw } ?: PANEN
    }
}

enum class AlertPriority(val label: String) {
    TINGGI("Prioritas Tinggi"),
    SEDANG("Perhatian"),
    RENDAH("Informasi");

    companion object {
        fun fromRaw(raw: String): AlertPriority =
            entries.firstOrNull { it.name == raw } ?: SEDANG
    }
}

@Keep
@IgnoreExtraProperties
data class CornPlot(
    @DocumentId val id: String = "",
    val name: String = "",
    val variety: String = "",
    val areaHectares: Double = 0.0,
    val growthStage: String = GrowthStage.VEGETATIF.name,
    val daysAfterPlanting: Long = 0L,
    val estimatedYieldKg: Double = 0.0,
    val locationName: String = "",
    val notes: String = "",
    val completedTasks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HarvestRecord(
    @DocumentId val id: String = "",
    val plotName: String = "",
    val variety: String = "",
    val weightKg: Double = 0.0,
    val moisturePercent: Double = 15.0,
    val qualityGrade: String = QualityGrade.GRADE_A.name,
    val pricePerKg: Long = 0L,
    val totalRevenue: Long = 0L,
    val buyerName: String = "",
    val status: String = HarvestStatus.TERCATAT.name,
    val harvestDateMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollectorPartner(
    @DocumentId val id: String = "",
    val name: String = "",
    val marketLocation: String = "",
    val phone: String = "",
    val offeredPricePerKg: Long = 0L,
    val pickupSchedule: String = "",
    val minQuotaKg: Long = 0L,
    val lastSyncMillis: Long = 0L,
    val status: String = CollectorStatus.AKTIF.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketPricePoint(
    @DocumentId val id: String = "",
    val dateLabel: String = "",
    val recordedAtMillis: Long = 0L,
    val dryKernelPrice: Long = 0L,
    val wetKernelPrice: Long = 0L,
    val marketSource: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = TransactionType.PENGELUARAN.name,
    val category: String = TransactionCategory.PUPUK.name,
    val amount: Long = 0L,
    val monthKey: String = "",
    val transactionDateMillis: Long = 0L,
    val plotName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = InventoryCategory.PUPUK.name,
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val minStockThreshold: Double = 10.0,
    val unitPrice: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartAlertRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = AlertCategory.PANEN.name,
    val priority: String = AlertPriority.SEDANG.name,
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
