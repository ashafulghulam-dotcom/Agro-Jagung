package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AlertCategory
import com.example.data.model.AlertPriority
import com.example.data.model.CollectorPartner
import com.example.data.model.CollectorStatus
import com.example.data.model.CornPlot
import com.example.data.model.FinanceTransaction
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.MarketPricePoint
import com.example.data.model.QualityGrade
import com.example.data.model.SmartAlertRecord
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

data class SyncedCollection<T>(
    val items: List<T> = emptyList(),
    val hasPendingWrites: Boolean = false,
    val fromCache: Boolean = false
)

class FarmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Sesi pengguna berubah; operasi dibatalkan." }
        }
        return uid
    }

    private fun <T> observeSubcollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<SyncedCollection<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    SyncedCollection(
                        items = list,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        fromCache = snapshot.metadata.isFromCache
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlots(userId: String): Flow<SyncedCollection<CornPlot>> =
        observeSubcollection(userId, "plots", CornPlot::class.java)

    fun observeHarvests(userId: String): Flow<SyncedCollection<HarvestRecord>> =
        observeSubcollection(userId, "harvests", HarvestRecord::class.java)

    fun observeCollectors(userId: String): Flow<SyncedCollection<CollectorPartner>> =
        observeSubcollection(userId, "collectors", CollectorPartner::class.java)

    fun observeMarketPrices(userId: String): Flow<SyncedCollection<MarketPricePoint>> =
        observeSubcollection(userId, "market_prices", MarketPricePoint::class.java)

    fun observeTransactions(userId: String): Flow<SyncedCollection<FinanceTransaction>> =
        observeSubcollection(userId, "transactions", FinanceTransaction::class.java)

    fun observeInventory(userId: String): Flow<SyncedCollection<InventoryItem>> =
        observeSubcollection(userId, "inventory", InventoryItem::class.java)

    fun observeAlerts(userId: String): Flow<SyncedCollection<SmartAlertRecord>> =
        observeSubcollection(userId, "alerts", SmartAlertRecord::class.java)

    // --- 1. CORN PLOTS (HULU) ---

    suspend fun addPlot(
        userId: String,
        name: String,
        variety: String,
        areaHectares: Double,
        growthStage: GrowthStage,
        daysAfterPlanting: Long,
        estimatedYieldKg: Double,
        locationName: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/plots"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanVariety = variety.trim()
            val cleanLocation = locationName.trim()
            val cleanNotes = notes.trim()
            require(cleanName.length in 1..80) { "Nama lahan harus 1-80 karakter." }
            require(cleanVariety.length in 1..60) { "Varietas harus 1-60 karakter." }
            require(areaHectares > 0.0 && areaHectares <= 10000.0) { "Luas lahan harus > 0 ha." }
            require(daysAfterPlanting in 0L..365L) { "HST harus antara 0-365 hari." }
            require(estimatedYieldKg in 0.0..10_000_000.0) { "Estimasi hasil tidak valid." }
            require(cleanLocation.length in 1..80) { "Lokasi lahan wajib diisi." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("plots").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "variety" to cleanVariety,
                "areaHectares" to areaHectares,
                "growthStage" to growthStage.name,
                "daysAfterPlanting" to daysAfterPlanting,
                "estimatedYieldKg" to estimatedYieldKg,
                "locationName" to cleanLocation,
                "notes" to cleanNotes,
                "completedTasks" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlotStage(
        userId: String,
        plotId: String,
        growthStage: GrowthStage,
        daysAfterPlanting: Long
    ): Result<Unit> {
        var docPath = "users/$userId/plots/$plotId"
        return try {
            val uid = requireUserId(userId)
            require(plotId.isNotBlank()) { "ID lahan tidak valid." }
            require(daysAfterPlanting in 0L..365L) { "HST harus 0-365 hari." }
            val docRef = db.collection("users").document(uid).collection("plots").document(plotId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "growthStage" to growthStage.name,
                    "daysAfterPlanting" to daysAfterPlanting,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlotDetails(
        userId: String,
        plotId: String,
        name: String,
        variety: String,
        areaHectares: Double,
        growthStage: GrowthStage,
        daysAfterPlanting: Long,
        estimatedYieldKg: Double,
        locationName: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/plots/$plotId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanVariety = variety.trim()
            val cleanLocation = locationName.trim()
            val cleanNotes = notes.trim()
            require(plotId.isNotBlank()) { "ID lahan tidak valid." }
            require(cleanName.length in 1..80) { "Nama lahan harus 1-80 karakter." }
            require(cleanVariety.length in 1..60) { "Varietas harus 1-60 karakter." }
            require(areaHectares > 0.0 && areaHectares <= 10000.0) { "Luas lahan harus > 0 ha." }
            require(daysAfterPlanting in 0L..365L) { "HST harus 0-365 hari." }
            require(estimatedYieldKg in 0.0..10_000_000.0) { "Estimasi hasil tidak valid." }
            require(cleanLocation.length in 1..80) { "Lokasi lahan wajib diisi." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("plots").document(plotId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "variety" to cleanVariety,
                    "areaHectares" to areaHectares,
                    "growthStage" to growthStage.name,
                    "daysAfterPlanting" to daysAfterPlanting,
                    "estimatedYieldKg" to estimatedYieldKg,
                    "locationName" to cleanLocation,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlotCompletedTasks(
        userId: String,
        plotId: String,
        completedTasks: List<String>
    ): Result<Unit> {
        var docPath = "users/$userId/plots/$plotId"
        return try {
            val uid = requireUserId(userId)
            require(plotId.isNotBlank()) { "ID lahan tidak valid." }
            val sanitized = completedTasks.distinct().take(30)
            val docRef = db.collection("users").document(uid).collection("plots").document(plotId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completedTasks" to sanitized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlot(userId: String, plotId: String): Result<Unit> {
        var docPath = "users/$userId/plots/$plotId"
        return try {
            val uid = requireUserId(userId)
            require(plotId.isNotBlank()) { "ID lahan tidak valid." }
            val docRef = db.collection("users").document(uid).collection("plots").document(plotId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 2. HARVEST RECORDS (PANEN) ---

    suspend fun addHarvest(
        userId: String,
        plotName: String,
        variety: String,
        weightKg: Double,
        moisturePercent: Double,
        qualityGrade: QualityGrade,
        pricePerKg: Long,
        buyerName: String,
        status: HarvestStatus,
        harvestDateMillis: Long,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/harvests"
        return try {
            val uid = requireUserId(userId)
            val cleanPlot = plotName.trim()
            val cleanVariety = variety.trim()
            val cleanBuyer = buyerName.trim()
            val cleanNotes = notes.trim()
            require(cleanPlot.length in 1..80) { "Nama lahan panen wajib diisi." }
            require(cleanVariety.length in 1..60) { "Varietas wajib diisi." }
            require(weightKg > 0.0 && weightKg <= 10_000_000.0) { "Bobot panen harus > 0 kg." }
            require(moisturePercent in 5.0..45.0) { "Kadar air harus antara 5% - 45%." }
            require(pricePerKg in 0L..1_000_000L) { "Harga per kg tidak valid." }
            require(cleanBuyer.length <= 80) { "Nama pengepul maksimal 80 karakter." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }
            val totalRevenue = (weightKg * pricePerKg).roundToLong().coerceIn(0L, 100_000_000_000L)

            val docRef = db.collection("users").document(uid).collection("harvests").document()
            docPath = docRef.path
            val payload = mapOf(
                "plotName" to cleanPlot,
                "variety" to cleanVariety,
                "weightKg" to weightKg,
                "moisturePercent" to moisturePercent,
                "qualityGrade" to qualityGrade.name,
                "pricePerKg" to pricePerKg,
                "totalRevenue" to totalRevenue,
                "buyerName" to cleanBuyer,
                "status" to status.name,
                "harvestDateMillis" to harvestDateMillis.coerceAtLeast(0L),
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHarvestDetails(
        userId: String,
        harvest: HarvestRecord,
        plotName: String,
        variety: String,
        weightKg: Double,
        moisturePercent: Double,
        qualityGrade: QualityGrade,
        pricePerKg: Long,
        buyerName: String,
        status: HarvestStatus,
        harvestDateMillis: Long,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/harvests/${harvest.id}"
        return try {
            val uid = requireUserId(userId)
            require(harvest.id.isNotBlank()) { "ID panen tidak valid." }
            require(harvest.status != HarvestStatus.TERJUAL.name) {
                "Panen berstatus Terjual sudah terkunci dan tidak dapat diubah."
            }
            val cleanPlot = plotName.trim()
            val cleanVariety = variety.trim()
            val cleanBuyer = buyerName.trim()
            val cleanNotes = notes.trim()
            require(cleanPlot.length in 1..80) { "Nama lahan panen wajib diisi." }
            require(cleanVariety.length in 1..60) { "Varietas wajib diisi." }
            require(weightKg > 0.0 && weightKg <= 10_000_000.0) { "Bobot panen harus > 0 kg." }
            require(moisturePercent in 5.0..45.0) { "Kadar air harus antara 5% - 45%." }
            require(pricePerKg in 0L..1_000_000L) { "Harga per kg tidak valid." }
            require(cleanBuyer.length <= 80) { "Nama pengepul maksimal 80 karakter." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }
            val totalRevenue = (weightKg * pricePerKg).roundToLong().coerceIn(0L, 100_000_000_000L)

            val docRef = db.collection("users").document(uid).collection("harvests").document(harvest.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "plotName" to cleanPlot,
                    "variety" to cleanVariety,
                    "weightKg" to weightKg,
                    "moisturePercent" to moisturePercent,
                    "qualityGrade" to qualityGrade.name,
                    "pricePerKg" to pricePerKg,
                    "totalRevenue" to totalRevenue,
                    "buyerName" to cleanBuyer,
                    "status" to status.name,
                    "harvestDateMillis" to harvestDateMillis.coerceAtLeast(0L),
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHarvestSaleStatus(
        userId: String,
        harvest: HarvestRecord,
        newStatus: HarvestStatus,
        buyerName: String,
        pricePerKg: Long
    ): Result<Unit> {
        var docPath = "users/$userId/harvests/${harvest.id}"
        return try {
            val uid = requireUserId(userId)
            require(harvest.id.isNotBlank()) { "ID panen tidak valid." }
            require(harvest.status != HarvestStatus.TERJUAL.name) {
                "Panen berstatus Terjual sudah terkunci dan tidak dapat diubah."
            }
            val cleanBuyer = buyerName.trim()
            require(cleanBuyer.length <= 80) { "Nama pengepul maksimal 80 karakter." }
            require(pricePerKg in 0L..1_000_000L) { "Harga per kg tidak valid." }
            val totalRevenue = (harvest.weightKg * pricePerKg).roundToLong().coerceIn(0L, 100_000_000_000L)

            val docRef = db.collection("users").document(uid).collection("harvests").document(harvest.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "buyerName" to cleanBuyer,
                    "pricePerKg" to pricePerKg,
                    "totalRevenue" to totalRevenue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHarvest(userId: String, harvestId: String): Result<Unit> {
        var docPath = "users/$userId/harvests/$harvestId"
        return try {
            val uid = requireUserId(userId)
            require(harvestId.isNotBlank()) { "ID panen tidak valid." }
            val docRef = db.collection("users").document(uid).collection("harvests").document(harvestId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 3. COLLECTOR PARTNERS (INTEGRASI PENGEPUL PASAR BERKALA) ---

    suspend fun addCollector(
        userId: String,
        name: String,
        marketLocation: String,
        phone: String,
        offeredPricePerKg: Long,
        pickupSchedule: String,
        minQuotaKg: Long,
        status: CollectorStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/collectors"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanLocation = marketLocation.trim()
            val cleanPhone = phone.trim()
            val cleanSchedule = pickupSchedule.trim()
            val cleanNotes = notes.trim()
            require(cleanName.length in 1..80) { "Nama pengepul wajib diisi." }
            require(cleanLocation.length in 1..80) { "Lokasi pasar/gudang wajib diisi." }
            require(cleanPhone.length <= 30) { "Nomor telepon maksimal 30 karakter." }
            require(offeredPricePerKg in 0L..1_000_000L) { "Harga penawaran tidak valid." }
            require(cleanSchedule.length in 1..60) { "Jadwal penjemputan wajib diisi." }
            require(minQuotaKg in 0L..10_000_000L) { "Kuota minimal tidak valid." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("collectors").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "marketLocation" to cleanLocation,
                "phone" to cleanPhone,
                "offeredPricePerKg" to offeredPricePerKg,
                "pickupSchedule" to cleanSchedule,
                "minQuotaKg" to minQuotaKg,
                "lastSyncMillis" to System.currentTimeMillis(),
                "status" to status.name,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCollectorDetails(
        userId: String,
        collectorId: String,
        name: String,
        marketLocation: String,
        phone: String,
        offeredPricePerKg: Long,
        pickupSchedule: String,
        minQuotaKg: Long,
        status: CollectorStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/collectors/$collectorId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanLocation = marketLocation.trim()
            val cleanPhone = phone.trim()
            val cleanSchedule = pickupSchedule.trim()
            val cleanNotes = notes.trim()
            require(collectorId.isNotBlank()) { "ID pengepul tidak valid." }
            require(cleanName.length in 1..80) { "Nama pengepul wajib diisi." }
            require(cleanLocation.length in 1..80) { "Lokasi pasar/gudang wajib diisi." }
            require(cleanPhone.length <= 30) { "Nomor telepon maksimal 30 karakter." }
            require(offeredPricePerKg in 0L..1_000_000L) { "Harga penawaran tidak valid." }
            require(cleanSchedule.length in 1..60) { "Jadwal penjemputan wajib diisi." }
            require(minQuotaKg in 0L..10_000_000L) { "Kuota minimal tidak valid." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("collectors").document(collectorId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "marketLocation" to cleanLocation,
                    "phone" to cleanPhone,
                    "offeredPricePerKg" to offeredPricePerKg,
                    "pickupSchedule" to cleanSchedule,
                    "minQuotaKg" to minQuotaKg,
                    "lastSyncMillis" to System.currentTimeMillis(),
                    "status" to status.name,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncCollectorQuote(
        userId: String,
        collectorId: String,
        offeredPricePerKg: Long,
        pickupSchedule: String,
        status: CollectorStatus
    ): Result<Unit> {
        var docPath = "users/$userId/collectors/$collectorId"
        return try {
            val uid = requireUserId(userId)
            require(collectorId.isNotBlank()) { "ID pengepul tidak valid." }
            val cleanSchedule = pickupSchedule.trim()
            require(offeredPricePerKg in 0L..1_000_000L) { "Harga penawaran tidak valid." }
            require(cleanSchedule.length in 1..60) { "Jadwal wajib diisi." }

            val docRef = db.collection("users").document(uid).collection("collectors").document(collectorId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "offeredPricePerKg" to offeredPricePerKg,
                    "pickupSchedule" to cleanSchedule,
                    "lastSyncMillis" to System.currentTimeMillis(),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCollector(userId: String, collectorId: String): Result<Unit> {
        var docPath = "users/$userId/collectors/$collectorId"
        return try {
            val uid = requireUserId(userId)
            require(collectorId.isNotBlank()) { "ID pengepul tidak valid." }
            val docRef = db.collection("users").document(uid).collection("collectors").document(collectorId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 4. MARKET PRICE TRENDS (ANALISIS PASAR) ---

    suspend fun addMarketPrice(
        userId: String,
        dateLabel: String,
        recordedAtMillis: Long,
        dryKernelPrice: Long,
        wetKernelPrice: Long,
        marketSource: String
    ): Result<Unit> {
        var docPath = "users/$userId/market_prices"
        return try {
            val uid = requireUserId(userId)
            val cleanLabel = dateLabel.trim()
            val cleanSource = marketSource.trim()
            require(cleanLabel.length in 1..30) { "Label tanggal wajib diisi." }
            require(dryKernelPrice in 0L..1_000_000L) { "Harga pipilan kering tidak valid." }
            require(wetKernelPrice in 0L..1_000_000L) { "Harga pipilan basah tidak valid." }
            require(cleanSource.length in 1..80) { "Sumber pasar wajib diisi." }

            val docRef = db.collection("users").document(uid).collection("market_prices").document()
            docPath = docRef.path
            val payload = mapOf(
                "dateLabel" to cleanLabel,
                "recordedAtMillis" to recordedAtMillis.coerceAtLeast(0L),
                "dryKernelPrice" to dryKernelPrice,
                "wetKernelPrice" to wetKernelPrice,
                "marketSource" to cleanSource,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMarketPrice(userId: String, priceId: String): Result<Unit> {
        var docPath = "users/$userId/market_prices/$priceId"
        return try {
            val uid = requireUserId(userId)
            require(priceId.isNotBlank()) { "ID harga tidak valid." }
            val docRef = db.collection("users").document(uid).collection("market_prices").document(priceId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 5. FINANCIAL TRANSACTIONS (LAPORAN KEUANGAN BULANAN) ---

    suspend fun addTransaction(
        userId: String,
        title: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Long,
        monthKey: String,
        transactionDateMillis: Long,
        notes: String,
        plotName: String = ""
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanNotes = notes.trim()
            val cleanPlotName = plotName.trim()
            require(cleanTitle.length in 1..100) { "Judul transaksi wajib diisi." }
            require(amount in 1L..100_000_000_000L) { "Nominal transaksi harus > Rp 0." }
            require(monthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Format bulan harus YYYY-MM." }
            require(cleanPlotName.length <= 80) { "Nama lahan maksimal 80 karakter." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("transactions").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "type" to type.name,
                "category" to category.name,
                "amount" to amount,
                "monthKey" to monthKey,
                "transactionDateMillis" to transactionDateMillis.coerceAtLeast(0L),
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPlotName.isNotEmpty()) {
                payload["plotName"] = cleanPlotName
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        transactionId: String,
        title: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Long,
        monthKey: String,
        transactionDateMillis: Long,
        notes: String,
        plotName: String = ""
    ): Result<Unit> {
        var docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanNotes = notes.trim()
            val cleanPlotName = plotName.trim()
            require(transactionId.isNotBlank()) { "ID transaksi tidak valid." }
            require(cleanTitle.length in 1..100) { "Judul transaksi wajib diisi." }
            require(amount in 1L..100_000_000_000L) { "Nominal transaksi harus > Rp 0." }
            require(monthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Format bulan harus YYYY-MM." }
            require(cleanPlotName.length <= 80) { "Nama lahan maksimal 80 karakter." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "type" to type.name,
                    "category" to category.name,
                    "amount" to amount,
                    "monthKey" to monthKey,
                    "transactionDateMillis" to transactionDateMillis.coerceAtLeast(0L),
                    "plotName" to cleanPlotName,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        var docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "ID transaksi tidak valid." }
            val docRef = db.collection("users").document(uid).collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 6. FERTILIZER & SUPPLY INVENTORY ---

    suspend fun addInventoryItem(
        userId: String,
        name: String,
        category: InventoryCategory,
        quantity: Double,
        unit: String,
        minStockThreshold: Double,
        unitPrice: Long,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/inventory"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanUnit = unit.trim()
            val cleanNotes = notes.trim()
            require(cleanName.length in 1..80) { "Nama barang inventaris wajib diisi." }
            require(quantity in 0.0..1_000_000.0) { "Jumlah stok tidak valid." }
            require(cleanUnit.length in 1..20) { "Satuan wajib diisi." }
            require(minStockThreshold in 0.0..1_000_000.0) { "Batas stok minimal tidak valid." }
            require(unitPrice in 0L..100_000_000L) { "Harga satuan tidak valid." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("inventory").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "category" to category.name,
                "quantity" to quantity,
                "unit" to cleanUnit,
                "minStockThreshold" to minStockThreshold,
                "unitPrice" to unitPrice,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryItem(
        userId: String,
        itemId: String,
        name: String,
        category: InventoryCategory,
        quantity: Double,
        unit: String,
        minStockThreshold: Double,
        unitPrice: Long,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/inventory/$itemId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanUnit = unit.trim()
            val cleanNotes = notes.trim()
            require(itemId.isNotBlank()) { "ID inventaris tidak valid." }
            require(cleanName.length in 1..80) { "Nama barang inventaris wajib diisi." }
            require(quantity in 0.0..1_000_000.0) { "Jumlah stok tidak valid." }
            require(cleanUnit.length in 1..20) { "Satuan wajib diisi." }
            require(minStockThreshold in 0.0..1_000_000.0) { "Batas stok minimal tidak valid." }
            require(unitPrice in 0L..100_000_000L) { "Harga satuan tidak valid." }
            require(cleanNotes.length <= 300) { "Catatan maksimal 300 karakter." }

            val docRef = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "category" to category.name,
                    "quantity" to quantity,
                    "unit" to cleanUnit,
                    "minStockThreshold" to minStockThreshold,
                    "unitPrice" to unitPrice,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustInventoryQuantity(
        userId: String,
        itemId: String,
        newQuantity: Double
    ): Result<Unit> {
        var docPath = "users/$userId/inventory/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "ID inventaris tidak valid." }
            val boundedQty = newQuantity.coerceIn(0.0, 1_000_000.0)
            val docRef = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "quantity" to boundedQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(userId: String, itemId: String): Result<Unit> {
        var docPath = "users/$userId/inventory/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "ID inventaris tidak valid." }
            val docRef = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 7. SMART ALERTS ---

    suspend fun addSmartAlert(
        userId: String,
        title: String,
        message: String,
        category: AlertCategory,
        priority: AlertPriority
    ): Result<Unit> {
        var docPath = "users/$userId/alerts"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            require(cleanTitle.length in 1..100) { "Judul pengingat wajib diisi." }
            require(cleanMessage.length in 1..300) { "Isi pengingat wajib diisi." }

            val docRef = db.collection("users").document(uid).collection("alerts").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "message" to cleanMessage,
                "category" to category.name,
                "priority" to priority.name,
                "acknowledged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeAlert(
        userId: String,
        alertId: String,
        acknowledged: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/alerts/$alertId"
        return try {
            val uid = requireUserId(userId)
            require(alertId.isNotBlank()) { "ID notifikasi tidak valid." }
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "acknowledged" to acknowledged,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(userId: String, alertId: String): Result<Unit> {
        var docPath = "users/$userId/alerts/$alertId"
        return try {
            val uid = requireUserId(userId)
            require(alertId.isNotBlank()) { "ID notifikasi tidak valid." }
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun createConfiguredFirestore(databaseId: String): FirebaseFirestore {
            val db = FirebaseFirestore.getInstance(databaseId)
            try {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            } catch (_: IllegalStateException) {
                // Firestore already initialized with settings in this process
            }
            return db
        }
    }
}
