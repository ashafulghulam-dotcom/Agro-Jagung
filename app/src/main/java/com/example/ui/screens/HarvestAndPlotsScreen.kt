package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.PlantingCalendarEngine
import com.example.data.model.QualityGrade
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroErrorBanner
import com.example.ui.components.AgroLoadingState
import com.example.ui.components.AgroSearchField
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import com.example.util.formatWeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarvestAndPlotsScreen(
    plots: List<CornPlot>,
    harvests: List<HarvestRecord>,
    collectors: List<CollectorPartner>,
    isLoadingPlots: Boolean,
    isLoadingHarvests: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenCalendarAndRoi: () -> Unit,
    onAddPlot: (String, String, Double, GrowthStage, Long, Double, String, String) -> Unit,
    onUpdatePlotDetails: (String, String, String, Double, GrowthStage, Long, Double, String, String) -> Unit,
    onAdvancePlotStage: (CornPlot, GrowthStage, Long) -> Unit,
    onDeletePlot: (String) -> Unit,
    onAddHarvest: (String, String, Double, Double, QualityGrade, Long, String, HarvestStatus, Long, String, Boolean) -> Unit,
    onUpdateHarvestDetails: (HarvestRecord, String, String, Double, Double, QualityGrade, Long, String, HarvestStatus, Long, String, Boolean) -> Unit,
    onUpdateHarvestStatus: (HarvestRecord, HarvestStatus, String, Long, Boolean) -> Unit,
    onDeleteHarvest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Panen, 1 = Lahan Hulu
    var showAddHarvestDialog by remember { mutableStateOf(false) }
    var showAddPlotDialog by remember { mutableStateOf(false) }
    var statusUpdatingHarvest by remember { mutableStateOf<HarvestRecord?>(null) }
    var fullEditingHarvest by remember { mutableStateOf<HarvestRecord?>(null) }
    var stageUpdatingPlot by remember { mutableStateOf<CornPlot?>(null) }
    var fullEditingPlot by remember { mutableStateOf<CornPlot?>(null) }
    var deletingHarvest by remember { mutableStateOf<HarvestRecord?>(null) }
    var deletingPlot by remember { mutableStateOf<CornPlot?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("subtab_harvests")
            ) {
                Text("Manajemen Panen (${harvests.size})")
            }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("subtab_plots")
            ) {
                Text("Lahan Hulu (${plots.size})")
            }
        }

        if (selectedSubTab == 0) {
            HarvestListContent(
                harvests = harvests,
                isLoading = isLoadingHarvests,
                errorMessage = errorMessage,
                onRetry = onRetry,
                onAddClick = { showAddHarvestDialog = true },
                onUpdateStatusClick = { statusUpdatingHarvest = it },
                onEditClick = { fullEditingHarvest = it },
                onDeleteClick = { deletingHarvest = it }
            )
        } else {
            PlotsListContent(
                plots = plots,
                isLoading = isLoadingPlots,
                errorMessage = errorMessage,
                onRetry = onRetry,
                onOpenCalendarAndRoi = onOpenCalendarAndRoi,
                onAddClick = { showAddPlotDialog = true },
                onAdvanceStageClick = { stageUpdatingPlot = it },
                onEditClick = { fullEditingPlot = it },
                onDeleteClick = { deletingPlot = it }
            )
        }
    }

    if (showAddHarvestDialog) {
        AddOrEditHarvestDialog(
            plots = plots,
            collectors = collectors,
            onDismiss = { showAddHarvestDialog = false },
            onSave = { plotName, variety, weight, moisture, grade, price, buyer, status, dateMs, notes, autoIncome ->
                onAddHarvest(plotName, variety, weight, moisture, grade, price, buyer, status, dateMs, notes, autoIncome)
                showAddHarvestDialog = false
            }
        )
    }

    fullEditingHarvest?.let { target ->
        AddOrEditHarvestDialog(
            initialHarvest = target,
            plots = plots,
            collectors = collectors,
            onDismiss = { fullEditingHarvest = null },
            onSave = { plotName, variety, weight, moisture, grade, price, buyer, status, dateMs, notes, autoIncome ->
                onUpdateHarvestDetails(
                    target, plotName, variety, weight, moisture, grade, price,
                    buyer, status, dateMs, notes, autoIncome
                )
                fullEditingHarvest = null
            }
        )
    }

    if (showAddPlotDialog) {
        AddOrEditPlotDialog(
            onDismiss = { showAddPlotDialog = false },
            onSave = { name, variety, area, stage, hst, estYield, loc, notes ->
                onAddPlot(name, variety, area, stage, hst, estYield, loc, notes)
                showAddPlotDialog = false
            }
        )
    }

    fullEditingPlot?.let { target ->
        AddOrEditPlotDialog(
            initialPlot = target,
            onDismiss = { fullEditingPlot = null },
            onSave = { name, variety, area, stage, hst, estYield, loc, notes ->
                onUpdatePlotDetails(target.id, name, variety, area, stage, hst, estYield, loc, notes)
                fullEditingPlot = null
            }
        )
    }

    statusUpdatingHarvest?.let { target ->
        UpdateHarvestStatusDialog(
            harvest = target,
            collectors = collectors,
            onDismiss = { statusUpdatingHarvest = null },
            onConfirm = { newStatus, buyer, price, recordIncome ->
                onUpdateHarvestStatus(target, newStatus, buyer, price, recordIncome)
                statusUpdatingHarvest = null
            }
        )
    }

    stageUpdatingPlot?.let { target ->
        UpdatePlotStageDialog(
            plot = target,
            onDismiss = { stageUpdatingPlot = null },
            onConfirm = { stage, hst ->
                onAdvancePlotStage(target, stage, hst)
                stageUpdatingPlot = null
            }
        )
    }

    deletingHarvest?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Catatan Panen?",
            message = "Catatan panen ${target.plotName} (${formatWeight(target.weightKg)}) akan dihapus permanen dari cloud.",
            onConfirm = {
                onDeleteHarvest(target.id)
                deletingHarvest = null
            },
            onDismiss = { deletingHarvest = null }
        )
    }

    deletingPlot?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Blok Lahan?",
            message = "Blok lahan ${target.name} (${target.variety}) beserta checklist kalender tanamnya akan dihapus permanen.",
            onConfirm = {
                onDeletePlot(target.id)
                deletingPlot = null
            },
            onDismiss = { deletingPlot = null }
        )
    }
}

@Composable
private fun HarvestListContent(
    harvests: List<HarvestRecord>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onAddClick: () -> Unit,
    onUpdateStatusClick: (HarvestRecord) -> Unit,
    onEditClick: (HarvestRecord) -> Unit,
    onDeleteClick: (HarvestRecord) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<HarvestStatus?>(null) }

    val filtered = remember(harvests, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        harvests.filter { item ->
            val matchesStatus = statusFilter == null || item.status == statusFilter!!.name
            val matchesQuery = q.isEmpty() ||
                item.plotName.lowercase().contains(q) ||
                item.variety.lowercase().contains(q) ||
                item.buyerName.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val totalKg = harvests.sumOf { it.weightKg }
    val avgMoisture = if (harvests.isNotEmpty()) harvests.map { it.moisturePercent }.average() else 0.0
    val totalSales = harvests.filter { it.status == HarvestStatus.TERJUAL.name }.sumOf { it.totalRevenue }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMessage != null) {
            item {
                AgroErrorBanner(message = errorMessage, onRetry = onRetry)
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Hasil", style = MaterialTheme.typography.labelSmall)
                        Text(formatWeight(totalKg), style = MonoKpiMedium)
                    }
                    Column {
                        Text("Rata Kadar Air", style = MaterialTheme.typography.labelSmall)
                        Text("${formatDecimal(avgMoisture, 1)}%", style = MonoKpiMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Terjual", style = MaterialTheme.typography.labelSmall)
                        Text(formatRupiah(totalSales), style = MonoKpiMedium, color = ProfitEmerald)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Catatan Panen",
                subtitle = "Pantau bobot, kadar air 14-15%, & serah terima pengepul",
                action = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_harvest_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Catat")
                    }
                }
            )
        }

        if (harvests.isNotEmpty()) {
            item {
                AgroSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari blok lahan, varietas, atau pengepul...",
                    testTagName = "search_harvests_field"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("Semua (${harvests.size})") }
                        )
                    }
                    items(HarvestStatus.entries) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }
        }

        if (isLoading && harvests.isEmpty()) {
            item { AgroLoadingState("Memuat catatan panen...") }
        } else if (harvests.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Agriculture,
                    title = "Belum Ada Catatan Panen",
                    description = "Catat hasil panen pipilan jagung lengkap dengan kadar air, grade mutu, tanggal panen, dan harga pengepul secara digital.",
                    ctaLabel = "Catat Panen Pertama",
                    onCtaClick = onAddClick
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Agriculture,
                    title = "Tidak Ada Hasil Cocok",
                    description = "Coba ubah kata kunci pencarian atau filter status panen Anda.",
                    ctaLabel = "Reset Filter",
                    onCtaClick = {
                        searchQuery = ""
                        statusFilter = null
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val status = HarvestStatus.fromRaw(item.status)
                val grade = QualityGrade.fromRaw(item.qualityGrade)
                val locked = status == HarvestStatus.TERJUAL

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.plotName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.variety} • ${formatShortDate(item.harvestDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AgroStatusChip(
                                label = status.label,
                                containerColor = when (status) {
                                    HarvestStatus.TERJUAL -> ProfitEmerald.copy(alpha = 0.16f)
                                    HarvestStatus.SIAP_JUAL -> CornGoldSecondary.copy(alpha = 0.2f)
                                    HarvestStatus.DIJEMUR -> WarningAmber.copy(alpha = 0.18f)
                                    HarvestStatus.TERCATAT -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = when (status) {
                                    HarvestStatus.TERJUAL -> ProfitEmerald
                                    HarvestStatus.SIAP_JUAL -> CornGoldSecondary
                                    HarvestStatus.DIJEMUR -> WarningAmber
                                    HarvestStatus.TERCATAT -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Bobot Panen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatWeight(item.weightKg), style = MonoKpiMedium)
                            }
                            Column {
                                Text("Kadar Air & Mutu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${formatDecimal(item.moisturePercent, 1)}% • ${grade.name.replace("_", " ")}", style = MaterialTheme.typography.labelLarge)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Nilai Panen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(item.totalRevenue), style = MonoKpiMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (item.buyerName.isNotBlank() || item.pricePerKg > 0L) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Pengepul: ${item.buyerName.ifBlank { "Belum dipilih" }} • ${formatRupiah(item.pricePerKg)}/kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (locked) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = ProfitEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Transaksi Terjual Terkunci",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ProfitEmerald
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = { onUpdateStatusClick(item) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Status / Jual")
                                    }
                                    IconButton(onClick = { onEditClick(item) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit detail panen",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = { onDeleteClick(item) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Hapus catatan panen",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PlotsListContent(
    plots: List<CornPlot>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenCalendarAndRoi: () -> Unit,
    onAddClick: () -> Unit,
    onAdvanceStageClick: (CornPlot) -> Unit,
    onEditClick: (CornPlot) -> Unit,
    onDeleteClick: (CornPlot) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(plots, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) plots else plots.filter {
            it.name.lowercase().contains(q) ||
                it.variety.lowercase().contains(q) ||
                it.locationName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMessage != null) {
            item {
                AgroErrorBanner(message = errorMessage, onRetry = onRetry)
            }
        }

        item {
            SectionHeader(
                title = "Blok Lahan Jagung (Hulu)",
                subtitle = "Kelola varietas, luas tanam, kalender HST, dan ROI",
                action = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_plot_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lahan")
                    }
                }
            )
        }

        if (plots.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onOpenCalendarAndRoi,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_calendar_roi_shortcut")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buka Kalender Tanam HST & Analisis HPP/ROI")
                }
            }
            item {
                AgroSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari blok lahan, varietas, atau lokasi...",
                    testTagName = "search_plots_field"
                )
            }
        }

        if (isLoading && plots.isEmpty()) {
            item { AgroLoadingState("Memuat data blok lahan...") }
        } else if (plots.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Grass,
                    title = "Belum Ada Blok Lahan",
                    description = "Tambahkan blok lahan jagung Anda untuk memantau fase tumbuh, kalender pemupukan HST, dan estimasi hasil panen.",
                    ctaLabel = "Tambah Lahan Baru",
                    onCtaClick = onAddClick
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Grass,
                    title = "Lahan Tidak Ditemukan",
                    description = "Tidak ada blok lahan yang sesuai dengan kata kunci pencarian Anda.",
                    ctaLabel = "Tampilkan Semua",
                    onCtaClick = { searchQuery = "" }
                )
            }
        } else {
            items(filtered, key = { it.id }) { plot ->
                val stage = GrowthStage.fromRaw(plot.growthStage)
                val progress = (plot.daysAfterPlanting.toFloat() / 105f).coerceIn(0f, 1f)
                val daysToHarvest = PlantingCalendarEngine.estimatedDaysToHarvest(plot)
                val doneMilestones = plot.completedTasks.size

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plot.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${plot.variety} • ${formatDecimal(plot.areaHectares, 2)} ha • ${plot.locationName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AgroStatusChip(
                                label = stage.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Umur: ${plot.daysAfterPlanting} HST • Est. Panen ${daysToHarvest} hr lagi",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "Target: ${formatWeight(plot.estimatedYieldKg)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Checklist Budidaya: $doneMilestones/${PlantingCalendarEngine.standardCornMilestones.size} tahap selesai",
                            style = MaterialTheme.typography.labelSmall,
                            color = ProfitEmerald
                        )
                        if (plot.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(plot.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = { onAdvanceStageClick(plot) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Fase / HST")
                                }
                                IconButton(onClick = { onEditClick(plot) }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit detail lahan",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteClick(plot) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus lahan", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
