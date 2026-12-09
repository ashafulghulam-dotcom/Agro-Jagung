package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AgronomyCareEngine
import com.example.data.model.AgronomyCareTip
import com.example.data.model.AlertCategory
import com.example.data.model.AlertPriority
import com.example.data.model.CollectorPartner
import com.example.data.model.CollectorStatus
import com.example.data.model.CornPlot
import com.example.data.model.CornRegion
import com.example.data.model.FinanceTransaction
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.IndonesianCornRegions
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.MarketPricePoint
import com.example.data.model.QualityGrade
import com.example.data.model.SmartAlertRecord
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.FarmRepository
import com.example.data.remote.SyncedCollection
import com.example.data.remote.WeatherRepository
import com.example.util.NetworkMonitor
import com.example.util.currentMonthKey
import com.example.util.formatRupiah
import com.example.util.shiftMonthKey
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DerivedSmartAlert(
    val id: String,
    val title: String,
    val message: String,
    val category: AlertCategory,
    val priority: AlertPriority,
    val isAutomatic: Boolean,
    val acknowledged: Boolean = false
)

data class MonthlySummary(
    val monthKey: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val netProfit: Long,
    val expenseByCategory: Map<TransactionCategory, Long>,
    val transactions: List<FinanceTransaction>
)

data class WeatherUiState(
    val isLoading: Boolean = false,
    val selectedRegion: CornRegion = IndonesianCornRegions.first(),
    val snapshot: WeatherSnapshot? = null,
    val errorMessage: String? = null
)

class AgroJagungViewModel(
    private val repository: FarmRepository,
    private val weatherRepository: WeatherRepository,
    networkMonitor: NetworkMonitor,
    private val currentUserId: String
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = true
        )

    val plotsState: StateFlow<UiState<SyncedCollection<CornPlot>>> =
        repository.observePlots(currentUserId).toSafeUiState("plots") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val harvestsState: StateFlow<UiState<SyncedCollection<HarvestRecord>>> =
        repository.observeHarvests(currentUserId).toSafeUiState("harvests") { list ->
            list.sortedByDescending { it.harvestDateMillis }
        }

    val collectorsState: StateFlow<UiState<SyncedCollection<CollectorPartner>>> =
        repository.observeCollectors(currentUserId).toSafeUiState("collectors") { list ->
            list.sortedByDescending { it.offeredPricePerKg }
        }

    val marketPricesState: StateFlow<UiState<SyncedCollection<MarketPricePoint>>> =
        repository.observeMarketPrices(currentUserId).toSafeUiState("market_prices") { list ->
            list.sortedBy { it.recordedAtMillis }
        }

    val transactionsState: StateFlow<UiState<SyncedCollection<FinanceTransaction>>> =
        repository.observeTransactions(currentUserId).toSafeUiState("transactions") { list ->
            list.sortedByDescending { it.transactionDateMillis }
        }

    val inventoryState: StateFlow<UiState<SyncedCollection<InventoryItem>>> =
        repository.observeInventory(currentUserId).toSafeUiState("inventory") { list ->
            list.sortedBy { it.quantity - it.minStockThreshold }
        }

    val alertsState: StateFlow<UiState<SyncedCollection<SmartAlertRecord>>> =
        repository.observeAlerts(currentUserId).toSafeUiState("alerts") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val hasPendingSyncWrites: StateFlow<Boolean> = combine(
        plotsState,
        harvestsState,
        collectorsState,
        transactionsState,
        inventoryState
    ) { plots, harvests, collectors, tx, inv ->
        listOf(plots, harvests, collectors, tx, inv).any { state ->
            state is UiState.Success && state.data.hasPendingWrites
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = false
    )

    private val _selectedMonthKey = MutableStateFlow(currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    val monthlySummary: StateFlow<MonthlySummary> = combine(
        transactionsState,
        selectedMonthKey
    ) { txState, monthKey ->
        val allTx = (txState as? UiState.Success)?.data?.items.orEmpty()
        val monthTx = allTx.filter { it.monthKey == monthKey }
        val income = monthTx.filter { it.type == TransactionType.PEMASUKAN.name }.sumOf { it.amount }
        val expense = monthTx.filter { it.type == TransactionType.PENGELUARAN.name }.sumOf { it.amount }
        val byCategory = monthTx
            .filter { it.type == TransactionType.PENGELUARAN.name }
            .groupBy { TransactionCategory.fromRaw(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        MonthlySummary(
            monthKey = monthKey,
            totalIncome = income,
            totalExpense = expense,
            netProfit = income - expense,
            expenseByCategory = byCategory,
            transactions = monthTx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = MonthlySummary(currentMonthKey(), 0L, 0L, 0L, emptyMap(), emptyList())
    )

    private val _weatherState = MutableStateFlow(WeatherUiState(isLoading = true))
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _selectedCareStage = MutableStateFlow(GrowthStage.VEGETATIF)
    val selectedCareStage: StateFlow<GrowthStage> = _selectedCareStage.asStateFlow()

    val careRecommendations: StateFlow<List<AgronomyCareTip>> = combine(
        weatherState,
        selectedCareStage
    ) { weather, stage ->
        val snap = weather.snapshot ?: return@combine emptyList()
        AgronomyCareEngine.generateRecommendations(snap, stage)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    // Combine automatic real-time alerts (low fertilizer stock, rain hazards, ready-to-harvest plots, price trends)
    // with saved Firestore reminders
    val smartAlertsFeed: StateFlow<List<DerivedSmartAlert>> = combine(
        inventoryState,
        plotsState,
        marketPricesState,
        weatherState,
        alertsState
    ) { invState, plotState, priceState, weather, savedAlertsState ->
        val autoAlerts = mutableListOf<DerivedSmartAlert>()

        val invItems = (invState as? UiState.Success)?.data?.items.orEmpty()
        invItems.filter { it.quantity <= it.minStockThreshold }.forEach { item ->
            autoAlerts.add(
                DerivedSmartAlert(
                    id = "auto_stock_${item.id}",
                    title = "Stok ${item.name} Menipis",
                    message = "Sisa ${item.quantity} ${item.unit} (batas minimum ${item.minStockThreshold} ${item.unit}). Segera rencanakan pembelian ulang.",
                    category = AlertCategory.PUPUK,
                    priority = AlertPriority.TINGGI,
                    isAutomatic = true
                )
            )
        }

        val plots = (plotState as? UiState.Success)?.data?.items.orEmpty()
        plots.filter { it.growthStage == GrowthStage.SIAP_PANEN.name }.forEach { plot ->
            autoAlerts.add(
                DerivedSmartAlert(
                    id = "auto_harvest_${plot.id}",
                    title = "${plot.name} Siap Panen",
                    message = "Varietas ${plot.variety} (${plot.daysAfterPlanting} HST). Koordinasikan jadwal pengepul & lantai jemur.",
                    category = AlertCategory.PANEN,
                    priority = AlertPriority.TINGGI,
                    isAutomatic = true
                )
            )
        }

        val prices = (priceState as? UiState.Success)?.data?.items.orEmpty()
        if (prices.size >= 2) {
            val prev = prices[prices.size - 2].dryKernelPrice
            val latest = prices.last().dryKernelPrice
            if (prev > 0 && latest != prev) {
                val delta = latest - prev
                val pct = (delta * 100.0) / prev
                if (kotlin.math.abs(pct) >= 2.0) {
                    val direction = if (delta > 0) "Naik" else "Turun"
                    autoAlerts.add(
                        DerivedSmartAlert(
                            id = "auto_price_trend",
                            title = "Harga Pipilan Kering $direction ${String.format("%.1f", kotlin.math.abs(pct))}%",
                            message = "Harga terbaru ${formatRupiah(latest)}/kg dari sebelumnya ${formatRupiah(prev)}/kg (${prices.last().marketSource}).",
                            category = AlertCategory.HARGA,
                            priority = if (delta > 0) AlertPriority.SEDANG else AlertPriority.TINGGI,
                            isAutomatic = true
                        )
                    )
                }
            }
        }

        val snap = weather.snapshot
        if (snap != null) {
            if (snap.precipitationMm >= 5.0 || snap.windSpeedKmh >= 18.0) {
                autoAlerts.add(
                    DerivedSmartAlert(
                        id = "auto_weather_alert",
                        title = "Peringatan Cuaca ${snap.regionName}: ${snap.conditionLabel}",
                        message = "Hujan ${String.format("%.1f", snap.precipitationMm)} mm • Angin ${String.format("%.1f", snap.windSpeedKmh)} km/j. Tunda penyemprotan & cek drainase lahan.",
                        category = AlertCategory.CUACA,
                        priority = AlertPriority.TINGGI,
                        isAutomatic = true
                    )
                )
            }
        }

        val userAlerts = (savedAlertsState as? UiState.Success)?.data?.items.orEmpty().map { rec ->
            DerivedSmartAlert(
                id = rec.id,
                title = rec.title,
                message = rec.message,
                category = AlertCategory.fromRaw(rec.category),
                priority = AlertPriority.fromRaw(rec.priority),
                isAutomatic = false,
                acknowledged = rec.acknowledged
            )
        }

        autoAlerts + userAlerts
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        loadInitialWeather()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun shiftSelectedMonth(delta: Int) {
        _selectedMonthKey.value = shiftMonthKey(_selectedMonthKey.value, delta)
    }

    fun selectCareStage(stage: GrowthStage) {
        _selectedCareStage.value = stage
    }

    private fun loadInitialWeather() {
        viewModelScope.launch {
            val savedRegion = weatherRepository.getSavedRegion()
            val cached = weatherRepository.loadCachedWeather()
            _weatherState.value = WeatherUiState(
                isLoading = cached == null,
                selectedRegion = savedRegion,
                snapshot = cached
            )
            refreshWeatherForRegion(savedRegion)
        }
    }

    fun refreshWeatherForRegion(region: CornRegion) {
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(
                isLoading = true,
                selectedRegion = region,
                errorMessage = null
            )
            val result = weatherRepository.fetchWeather(
                regionName = "${region.name}, ${region.province}",
                latitude = region.latitude,
                longitude = region.longitude,
                regionId = region.id
            )
            result.fold(
                onSuccess = { snap ->
                    _weatherState.value = _weatherState.value.copy(
                        isLoading = false,
                        snapshot = snap,
                        errorMessage = null
                    )
                },
                onFailure = { err ->
                    _weatherState.value = _weatherState.value.copy(
                        isLoading = false,
                        errorMessage = "Mode offline: belum ada data cuaca tersimpan (${err.localizedMessage ?: "cek koneksi"})."
                    )
                }
            )
        }
    }

    fun refreshWeatherByCoordinates(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(isLoading = true, errorMessage = null)
            val result = weatherRepository.fetchWeather(
                regionName = "Lokasi Lahan GPS (${String.format("%.2f", latitude)}, ${String.format("%.2f", longitude)})",
                latitude = latitude,
                longitude = longitude
            )
            result.fold(
                onSuccess = { snap ->
                    _weatherState.value = _weatherState.value.copy(
                        isLoading = false,
                        snapshot = snap,
                        errorMessage = null
                    )
                    _snackbarMessage.value = "Cuaca GPS berhasil diperbarui."
                },
                onFailure = {
                    _weatherState.value = _weatherState.value.copy(
                        isLoading = false,
                        errorMessage = "Gagal memuat cuaca GPS. Menampilkan cache offline jika tersedia."
                    )
                }
            )
        }
    }

    // --- MUTATIONS ---

    fun addPlot(
        name: String,
        variety: String,
        areaHectares: Double,
        growthStage: GrowthStage,
        daysAfterPlanting: Long,
        estimatedYieldKg: Double,
        locationName: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addPlot(
                currentUserId, name, variety, areaHectares, growthStage,
                daysAfterPlanting, estimatedYieldKg, locationName, notes
            )
            notifyMutationResult(res, "Lahan $name berhasil dicatat.")
        }
    }

    fun advancePlotStage(plot: CornPlot, nextStage: GrowthStage, newHst: Long) {
        viewModelScope.launch {
            val res = repository.updatePlotStage(currentUserId, plot.id, nextStage, newHst)
            notifyMutationResult(res, "Fase ${plot.name} diperbarui ke ${nextStage.label}.")
        }
    }

    fun deletePlot(plotId: String) {
        viewModelScope.launch {
            val res = repository.deletePlot(currentUserId, plotId)
            notifyMutationResult(res, "Data lahan dihapus.")
        }
    }

    fun addHarvest(
        plotName: String,
        variety: String,
        weightKg: Double,
        moisturePercent: Double,
        qualityGrade: QualityGrade,
        pricePerKg: Long,
        buyerName: String,
        status: HarvestStatus,
        notes: String,
        autoRecordIncome: Boolean
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val res = repository.addHarvest(
                currentUserId, plotName, variety, weightKg, moisturePercent,
                qualityGrade, pricePerKg, buyerName, status, now, notes
            )
            if (res.isSuccess && autoRecordIncome && status == HarvestStatus.TERJUAL && pricePerKg > 0L) {
                val revenue = (weightKg * pricePerKg).toLong().coerceAtLeast(1L)
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Penjualan Panen $plotName ($variety)",
                    type = TransactionType.PEMASUKAN,
                    category = TransactionCategory.PENJUALAN_PANEN,
                    amount = revenue,
                    monthKey = currentMonthKey(),
                    transactionDateMillis = now,
                    notes = "Otomatis dari catatan panen • Pembeli: ${buyerName.ifBlank { "-" }}"
                )
            }
            notifyMutationResult(res, "Catatan panen $plotName tersimpan.")
        }
    }

    fun updateHarvestStatus(
        harvest: HarvestRecord,
        newStatus: HarvestStatus,
        buyerName: String,
        pricePerKg: Long,
        recordIncomeIfSold: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateHarvestSaleStatus(
                currentUserId, harvest, newStatus, buyerName, pricePerKg
            )
            if (res.isSuccess && recordIncomeIfSold && newStatus == HarvestStatus.TERJUAL && pricePerKg > 0L) {
                val revenue = (harvest.weightKg * pricePerKg).toLong().coerceAtLeast(1L)
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Penjualan Panen ${harvest.plotName}",
                    type = TransactionType.PEMASUKAN,
                    category = TransactionCategory.PENJUALAN_PANEN,
                    amount = revenue,
                    monthKey = currentMonthKey(),
                    transactionDateMillis = System.currentTimeMillis(),
                    notes = "Pembeli: ${buyerName.ifBlank { "-" }} • ${harvest.weightKg} kg @ ${formatRupiah(pricePerKg)}"
                )
            }
            notifyMutationResult(res, "Status panen diperbarui ke ${newStatus.label}.")
        }
    }

    fun deleteHarvest(harvestId: String) {
        viewModelScope.launch {
            val res = repository.deleteHarvest(currentUserId, harvestId)
            notifyMutationResult(res, "Catatan panen dihapus.")
        }
    }

    fun addCollector(
        name: String,
        marketLocation: String,
        phone: String,
        offeredPricePerKg: Long,
        pickupSchedule: String,
        minQuotaKg: Long,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addCollector(
                currentUserId, name, marketLocation, phone, offeredPricePerKg,
                pickupSchedule, minQuotaKg, CollectorStatus.AKTIF, notes
            )
            notifyMutationResult(res, "Pengepul $name ditambahkan ke daftar mitra.")
        }
    }

    fun syncCollectorQuote(
        collector: CollectorPartner,
        newPricePerKg: Long,
        newSchedule: String,
        newStatus: CollectorStatus,
        alsoLogMarketPrice: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.syncCollectorQuote(
                currentUserId, collector.id, newPricePerKg, newSchedule, newStatus
            )
            if (res.isSuccess && alsoLogMarketPrice && newPricePerKg > 0L) {
                val now = System.currentTimeMillis()
                repository.addMarketPrice(
                    userId = currentUserId,
                    dateLabel = com.example.util.formatShortDayMonth(now),
                    recordedAtMillis = now,
                    dryKernelPrice = newPricePerKg,
                    wetKernelPrice = (newPricePerKg * 0.78).toLong(),
                    marketSource = collector.name
                )
            }
            notifyMutationResult(res, "Penawaran & jadwal ${collector.name} tersinkron.")
        }
    }

    fun deleteCollector(collectorId: String) {
        viewModelScope.launch {
            val res = repository.deleteCollector(currentUserId, collectorId)
            notifyMutationResult(res, "Mitra pengepul dihapus.")
        }
    }

    fun addMarketPrice(
        dateLabel: String,
        dryKernelPrice: Long,
        wetKernelPrice: Long,
        marketSource: String
    ) {
        viewModelScope.launch {
            val res = repository.addMarketPrice(
                currentUserId, dateLabel, System.currentTimeMillis(),
                dryKernelPrice, wetKernelPrice, marketSource
            )
            notifyMutationResult(res, "Tren harga komoditas berhasil dicatat.")
        }
    }

    fun deleteMarketPrice(priceId: String) {
        viewModelScope.launch {
            val res = repository.deleteMarketPrice(currentUserId, priceId)
            notifyMutationResult(res, "Data harga dihapus.")
        }
    }

    fun addTransaction(
        title: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Long,
        monthKey: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addTransaction(
                currentUserId, title, type, category, amount, monthKey,
                System.currentTimeMillis(), notes
            )
            notifyMutationResult(res, "Transaksi $title tercatat.")
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(currentUserId, transactionId)
            notifyMutationResult(res, "Transaksi dihapus.")
        }
    }

    fun addInventoryItem(
        name: String,
        category: InventoryCategory,
        quantity: Double,
        unit: String,
        minStockThreshold: Double,
        unitPrice: Long,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addInventoryItem(
                currentUserId, name, category, quantity, unit,
                minStockThreshold, unitPrice, notes
            )
            notifyMutationResult(res, "Inventaris $name berhasil ditambahkan.")
        }
    }

    fun adjustInventory(item: InventoryItem, delta: Double) {
        viewModelScope.launch {
            val nextQty = (item.quantity + delta).coerceAtLeast(0.0)
            val res = repository.adjustInventoryQuantity(currentUserId, item.id, nextQty)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui stok."
            }
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteInventoryItem(currentUserId, itemId)
            notifyMutationResult(res, "Item inventaris dihapus.")
        }
    }

    fun addSmartAlert(
        title: String,
        message: String,
        category: AlertCategory,
        priority: AlertPriority
    ) {
        viewModelScope.launch {
            val res = repository.addSmartAlert(currentUserId, title, message, category, priority)
            notifyMutationResult(res, "Pengingat pintar ditambahkan.")
        }
    }

    fun toggleAlertAcknowledged(alertId: String, currentAck: Boolean) {
        viewModelScope.launch {
            repository.acknowledgeAlert(currentUserId, alertId, !currentAck)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            val res = repository.deleteAlert(currentUserId, alertId)
            notifyMutationResult(res, "Pengingat dihapus.")
        }
    }

    private fun notifyMutationResult(res: Result<Unit>, successText: String) {
        res.fold(
            onSuccess = {
                val suffix = if (!isOnline.value) " (Disimpan offline, akan sinkron otomatis)" else ""
                _snackbarMessage.value = "$successText$suffix"
            },
            onFailure = { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan perubahan."
            }
        )
    }

    private fun <T> Flow<SyncedCollection<T>>.toSafeUiState(
        label: String,
        sort: (List<T>) -> List<T>
    ): StateFlow<UiState<SyncedCollection<T>>> = this
        .map<SyncedCollection<T>, UiState<SyncedCollection<T>>> { synced ->
            UiState.Success(synced.copy(items = sort(synced.items)))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data $label"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private companion object {
        const val TAG = "AgroJagungVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
