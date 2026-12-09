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
import com.example.data.model.PlantingCalendarEngine
import com.example.data.model.PlotProfitability
import com.example.data.model.PlotProfitabilityEngine
import com.example.data.model.QualityGrade
import com.example.data.model.SmartAlertRecord
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.FarmRepository
import com.example.data.remote.SyncedCollection
import com.example.data.remote.WeatherRepository
import com.example.util.AppPreferences
import com.example.util.NetworkMonitor
import com.example.util.ReminderDigest
import com.example.util.currentMonthKey
import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatShortDayMonth
import com.example.util.monthKeyFromMillis
import com.example.util.shiftMonthKey
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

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

@OptIn(ExperimentalCoroutinesApi::class)
class AgroJagungViewModel(
    private val repository: FarmRepository,
    private val weatherRepository: WeatherRepository,
    private val appPreferences: AppPreferences,
    networkMonitor: NetworkMonitor,
    private val currentUserId: String
) : ViewModel() {

    private val streamRetryTick = MutableStateFlow(0)

    val isOnline: StateFlow<Boolean> = networkMonitor.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = true
        )

    val plotsState: StateFlow<UiState<SyncedCollection<CornPlot>>> =
        observeWithRetry("plots", { repository.observePlots(currentUserId) }) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val harvestsState: StateFlow<UiState<SyncedCollection<HarvestRecord>>> =
        observeWithRetry("harvests", { repository.observeHarvests(currentUserId) }) { list ->
            list.sortedByDescending { it.harvestDateMillis }
        }

    val collectorsState: StateFlow<UiState<SyncedCollection<CollectorPartner>>> =
        observeWithRetry("collectors", { repository.observeCollectors(currentUserId) }) { list ->
            list.sortedByDescending { it.offeredPricePerKg }
        }

    val marketPricesState: StateFlow<UiState<SyncedCollection<MarketPricePoint>>> =
        observeWithRetry("market_prices", { repository.observeMarketPrices(currentUserId) }) { list ->
            list.sortedBy { it.recordedAtMillis }
        }

    val transactionsState: StateFlow<UiState<SyncedCollection<FinanceTransaction>>> =
        observeWithRetry("transactions", { repository.observeTransactions(currentUserId) }) { list ->
            list.sortedByDescending { it.transactionDateMillis }
        }

    val inventoryState: StateFlow<UiState<SyncedCollection<InventoryItem>>> =
        observeWithRetry("inventory", { repository.observeInventory(currentUserId) }) { list ->
            list.sortedBy { it.quantity - it.minStockThreshold }
        }

    val alertsState: StateFlow<UiState<SyncedCollection<SmartAlertRecord>>> =
        observeWithRetry("alerts", { repository.observeAlerts(currentUserId) }) { list ->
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

    val plotProfitability: StateFlow<List<PlotProfitability>> = combine(
        plotsState,
        harvestsState,
        transactionsState
    ) { plotSt, harvestSt, txSt ->
        val plots = (plotSt as? UiState.Success)?.data?.items.orEmpty()
        val harvests = (harvestSt as? UiState.Success)?.data?.items.orEmpty()
        val tx = (txSt as? UiState.Success)?.data?.items.orEmpty()
        PlotProfitabilityEngine.analyze(plots, harvests, tx)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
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

    val smartAlertsFeed: StateFlow<List<DerivedSmartAlert>> = combine(
        inventoryState,
        plotsState,
        marketPricesState,
        weatherState,
        alertsState
    ) { invState, plotState, priceState, weather, savedAlertsState ->
        val autoAlerts = mutableListOf<DerivedSmartAlert>()

        val invItems = (invState as? UiState.Success)?.data?.items.orEmpty()
        val lowStockItems = invItems.filter { it.quantity <= it.minStockThreshold }
        lowStockItems.forEach { item ->
            autoAlerts.add(
                DerivedSmartAlert(
                    id = "auto_stock_${item.id}",
                    title = "Stok ${item.name} Menipis",
                    message = "Sisa ${formatDecimal(item.quantity, 1)} ${item.unit} (batas min ${formatDecimal(item.minStockThreshold, 1)} ${item.unit}). Segera rencanakan pembelian ulang.",
                    category = AlertCategory.PUPUK,
                    priority = AlertPriority.TINGGI,
                    isAutomatic = true
                )
            )
        }

        val plots = (plotState as? UiState.Success)?.data?.items.orEmpty()
        val readyPlots = plots.filter { it.growthStage == GrowthStage.SIAP_PANEN.name }
        readyPlots.forEach { plot ->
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

        val dueTasksCount = PlantingCalendarEngine.countActionableTasks(plots)
        if (dueTasksCount > 0) {
            autoAlerts.add(
                DerivedSmartAlert(
                    id = "auto_planting_calendar",
                    title = "$dueTasksCount Jadwal Kalender Tanam Aktif",
                    message = "Ada tahapan budidaya (pupuk dasar/susulan/pantau hama) yang jatuh tempo pada blok lahan Anda. Buka Kalender Tanam untuk menandai selesai.",
                    category = AlertCategory.PUPUK,
                    priority = AlertPriority.SEDANG,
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
                            title = "Harga Pipilan Kering $direction ${formatDecimal(kotlin.math.abs(pct), 1)}%",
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
        if (snap != null && (snap.precipitationMm >= 5.0 || snap.windSpeedKmh >= 18.0)) {
            autoAlerts.add(
                DerivedSmartAlert(
                    id = "auto_weather_alert",
                    title = "Peringatan Cuaca ${snap.regionName}: ${snap.conditionLabel}",
                    message = "Hujan ${formatDecimal(snap.precipitationMm, 1)} mm • Angin ${formatDecimal(snap.windSpeedKmh, 1)} km/j. Tunda penyemprotan & cek drainase lahan.",
                    category = AlertCategory.CUACA,
                    priority = AlertPriority.TINGGI,
                    isAutomatic = true
                )
            )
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

        val combined = autoAlerts + userAlerts
        // Persist lightweight summary for periodic WorkManager background checks
        viewModelScope.launch {
            appPreferences.saveReminderDigest(
                ReminderDigest(
                    lowStockCount = lowStockItems.size,
                    readyHarvestCount = readyPlots.size,
                    dueTaskCount = dueTasksCount,
                    topAlertHeadline = combined.firstOrNull { !it.acknowledged }?.title.orEmpty()
                )
            )
        }
        combined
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

    fun retryDataStreams() {
        streamRetryTick.value += 1
        _snackbarMessage.value = "Menghubungkan ulang sinkronisasi data..."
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
                regionName = "Lokasi Lahan GPS (${formatDecimal(latitude, 2)}, ${formatDecimal(longitude, 2)})",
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

    // --- MUTATIONS: PLOTS ---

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

    fun updatePlotDetails(
        plotId: String,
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
            val res = repository.updatePlotDetails(
                currentUserId, plotId, name, variety, areaHectares, growthStage,
                daysAfterPlanting, estimatedYieldKg, locationName, notes
            )
            notifyMutationResult(res, "Detail lahan $name diperbarui.")
        }
    }

    fun advancePlotStage(plot: CornPlot, nextStage: GrowthStage, newHst: Long) {
        viewModelScope.launch {
            val res = repository.updatePlotStage(currentUserId, plot.id, nextStage, newHst)
            notifyMutationResult(res, "Fase ${plot.name} diperbarui ke ${nextStage.label}.")
        }
    }

    fun togglePlotMilestone(plot: CornPlot, milestoneKey: String) {
        viewModelScope.launch {
            val updated = if (milestoneKey in plot.completedTasks) {
                plot.completedTasks.filterNot { it == milestoneKey }
            } else {
                plot.completedTasks + milestoneKey
            }
            val res = repository.updatePlotCompletedTasks(currentUserId, plot.id, updated)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui checklist."
            }
        }
    }

    fun deletePlot(plotId: String) {
        viewModelScope.launch {
            val res = repository.deletePlot(currentUserId, plotId)
            notifyMutationResult(res, "Data lahan dihapus.")
        }
    }

    // --- MUTATIONS: HARVESTS ---

    fun addHarvest(
        plotName: String,
        variety: String,
        weightKg: Double,
        moisturePercent: Double,
        qualityGrade: QualityGrade,
        pricePerKg: Long,
        buyerName: String,
        status: HarvestStatus,
        harvestDateMillis: Long,
        notes: String,
        autoRecordIncome: Boolean
    ) {
        viewModelScope.launch {
            val dateMs = if (harvestDateMillis > 0L) harvestDateMillis else System.currentTimeMillis()
            val res = repository.addHarvest(
                currentUserId, plotName, variety, weightKg, moisturePercent,
                qualityGrade, pricePerKg, buyerName, status, dateMs, notes
            )
            if (res.isSuccess && autoRecordIncome && status == HarvestStatus.TERJUAL && pricePerKg > 0L) {
                val revenue = (weightKg * pricePerKg).roundToLong().coerceAtLeast(1L)
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Penjualan Panen $plotName ($variety)",
                    type = TransactionType.PEMASUKAN,
                    category = TransactionCategory.PENJUALAN_PANEN,
                    amount = revenue,
                    monthKey = monthKeyFromMillis(dateMs),
                    transactionDateMillis = dateMs,
                    notes = "Otomatis dari catatan panen • Pembeli: ${buyerName.ifBlank { "-" }}",
                    plotName = plotName
                )
            }
            notifyMutationResult(res, "Catatan panen $plotName tersimpan.")
        }
    }

    fun updateHarvestDetails(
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
        notes: String,
        recordIncomeIfSold: Boolean
    ) {
        viewModelScope.launch {
            val dateMs = if (harvestDateMillis > 0L) harvestDateMillis else harvest.harvestDateMillis
            val res = repository.updateHarvestDetails(
                currentUserId, harvest, plotName, variety, weightKg, moisturePercent,
                qualityGrade, pricePerKg, buyerName, status, dateMs, notes
            )
            if (res.isSuccess && recordIncomeIfSold && status == HarvestStatus.TERJUAL && pricePerKg > 0L) {
                val revenue = (weightKg * pricePerKg).roundToLong().coerceAtLeast(1L)
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Penjualan Panen $plotName ($variety)",
                    type = TransactionType.PEMASUKAN,
                    category = TransactionCategory.PENJUALAN_PANEN,
                    amount = revenue,
                    monthKey = monthKeyFromMillis(dateMs),
                    transactionDateMillis = dateMs,
                    notes = "Pembeli: ${buyerName.ifBlank { "-" }} • ${formatDecimal(weightKg, 1)} kg @ ${formatRupiah(pricePerKg)}",
                    plotName = plotName
                )
            }
            notifyMutationResult(res, "Catatan panen $plotName diperbarui.")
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
                val revenue = (harvest.weightKg * pricePerKg).roundToLong().coerceAtLeast(1L)
                val now = System.currentTimeMillis()
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Penjualan Panen ${harvest.plotName}",
                    type = TransactionType.PEMASUKAN,
                    category = TransactionCategory.PENJUALAN_PANEN,
                    amount = revenue,
                    monthKey = monthKeyFromMillis(now),
                    transactionDateMillis = now,
                    notes = "Pembeli: ${buyerName.ifBlank { "-" }} • ${harvest.weightKg} kg @ ${formatRupiah(pricePerKg)}",
                    plotName = harvest.plotName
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

    // --- MUTATIONS: COLLECTORS & MARKET PRICES ---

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

    fun updateCollectorDetails(
        collectorId: String,
        name: String,
        marketLocation: String,
        phone: String,
        offeredPricePerKg: Long,
        pickupSchedule: String,
        minQuotaKg: Long,
        status: CollectorStatus,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.updateCollectorDetails(
                currentUserId, collectorId, name, marketLocation, phone,
                offeredPricePerKg, pickupSchedule, minQuotaKg, status, notes
            )
            notifyMutationResult(res, "Data mitra $name diperbarui.")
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
                    dateLabel = formatShortDayMonth(now),
                    recordedAtMillis = now,
                    dryKernelPrice = newPricePerKg,
                    wetKernelPrice = (newPricePerKg * 0.78).roundToLong(),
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
        recordedAtMillis: Long,
        dryKernelPrice: Long,
        wetKernelPrice: Long,
        marketSource: String
    ) {
        viewModelScope.launch {
            val dateMs = if (recordedAtMillis > 0L) recordedAtMillis else System.currentTimeMillis()
            val res = repository.addMarketPrice(
                currentUserId, dateLabel, dateMs,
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

    // --- MUTATIONS: FINANCE & INVENTORY ---

    fun addTransaction(
        title: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Long,
        transactionDateMillis: Long,
        plotName: String,
        notes: String
    ) {
        viewModelScope.launch {
            val dateMs = if (transactionDateMillis > 0L) transactionDateMillis else System.currentTimeMillis()
            val monthKey = monthKeyFromMillis(dateMs)
            val res = repository.addTransaction(
                currentUserId, title, type, category, amount, monthKey,
                dateMs, notes, plotName
            )
            notifyMutationResult(res, "Transaksi $title tercatat.")
        }
    }

    fun updateTransaction(
        transactionId: String,
        title: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Long,
        transactionDateMillis: Long,
        plotName: String,
        notes: String
    ) {
        viewModelScope.launch {
            val dateMs = if (transactionDateMillis > 0L) transactionDateMillis else System.currentTimeMillis()
            val monthKey = monthKeyFromMillis(dateMs)
            val res = repository.updateTransaction(
                currentUserId, transactionId, title, type, category, amount,
                monthKey, dateMs, notes, plotName
            )
            notifyMutationResult(res, "Transaksi $title diperbarui.")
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
        notes: String,
        recordPurchaseExpense: Boolean,
        linkedPlotName: String
    ) {
        viewModelScope.launch {
            val res = repository.addInventoryItem(
                currentUserId, name, category, quantity, unit,
                minStockThreshold, unitPrice, notes
            )
            if (res.isSuccess && recordPurchaseExpense && quantity > 0.0 && unitPrice > 0L) {
                val totalCost = (quantity * unitPrice).roundToLong().coerceAtLeast(1L)
                val txCategory = when (category) {
                    InventoryCategory.PUPUK -> TransactionCategory.PUPUK
                    InventoryCategory.BENIH -> TransactionCategory.BENIH
                    InventoryCategory.PESTISIDA -> TransactionCategory.PESTISIDA
                    InventoryCategory.ALAT -> TransactionCategory.LAINNYA
                }
                val now = System.currentTimeMillis()
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Pembelian $name (${formatDecimal(quantity, 1)} $unit)",
                    type = TransactionType.PENGELUARAN,
                    category = txCategory,
                    amount = totalCost,
                    monthKey = monthKeyFromMillis(now),
                    transactionDateMillis = now,
                    notes = "Otomatis dari stok gudang • ${formatRupiah(unitPrice)}/$unit",
                    plotName = linkedPlotName
                )
            }
            notifyMutationResult(res, "Inventaris $name berhasil ditambahkan.")
        }
    }

    fun updateInventoryItem(
        itemId: String,
        name: String,
        category: InventoryCategory,
        quantity: Double,
        unit: String,
        minStockThreshold: Double,
        unitPrice: Long,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.updateInventoryItem(
                currentUserId, itemId, name, category, quantity, unit,
                minStockThreshold, unitPrice, notes
            )
            notifyMutationResult(res, "Detail inventaris $name diperbarui.")
        }
    }

    fun adjustInventory(
        item: InventoryItem,
        delta: Double,
        recordRestockExpense: Boolean = false,
        linkedPlotName: String = ""
    ) {
        viewModelScope.launch {
            val nextQty = (item.quantity + delta).coerceAtLeast(0.0)
            val res = repository.adjustInventoryQuantity(currentUserId, item.id, nextQty)
            if (res.isSuccess && recordRestockExpense && delta > 0.0 && item.unitPrice > 0L) {
                val totalCost = (delta * item.unitPrice).roundToLong().coerceAtLeast(1L)
                val invCat = InventoryCategory.fromRaw(item.category)
                val txCategory = when (invCat) {
                    InventoryCategory.PUPUK -> TransactionCategory.PUPUK
                    InventoryCategory.BENIH -> TransactionCategory.BENIH
                    InventoryCategory.PESTISIDA -> TransactionCategory.PESTISIDA
                    InventoryCategory.ALAT -> TransactionCategory.LAINNYA
                }
                val now = System.currentTimeMillis()
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Tambah Stok ${item.name} (+${formatDecimal(delta, 1)} ${item.unit})",
                    type = TransactionType.PENGELUARAN,
                    category = txCategory,
                    amount = totalCost,
                    monthKey = monthKeyFromMillis(now),
                    transactionDateMillis = now,
                    notes = "Mutasi stok masuk • ${formatRupiah(item.unitPrice)}/${item.unit}",
                    plotName = linkedPlotName
                )
            }
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui stok."
            } else if (kotlin.math.abs(delta) > 1.0) {
                val sign = if (delta > 0) "+" else ""
                _snackbarMessage.value = "Stok ${item.name} diperbarui ($sign${formatDecimal(delta, 1)} ${item.unit})."
            }
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteInventoryItem(currentUserId, itemId)
            notifyMutationResult(res, "Item inventaris dihapus.")
        }
    }

    // --- MUTATIONS: ALERTS ---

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

    private fun <T> observeWithRetry(
        label: String,
        source: () -> Flow<SyncedCollection<T>>,
        sort: (List<T>) -> List<T>
    ): StateFlow<UiState<SyncedCollection<T>>> = streamRetryTick
        .flatMapLatest {
            source()
                .map<SyncedCollection<T>, UiState<SyncedCollection<T>>> { synced ->
                    UiState.Success(synced.copy(items = sort(synced.items)))
                }
                .onStart { emit(UiState.Loading) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing $label", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data $label"))
                }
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
