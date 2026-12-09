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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.QualityGrade
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroStatusChip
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
    onAddPlot: (String, String, Double, GrowthStage, Long, Double, String, String) -> Unit,
    onAdvancePlotStage: (CornPlot, GrowthStage, Long) -> Unit,
    onDeletePlot: (String) -> Unit,
    onAddHarvest: (String, String, Double, Double, QualityGrade, Long, String, HarvestStatus, String, Boolean) -> Unit,
    onUpdateHarvestStatus: (HarvestRecord, HarvestStatus, String, Long, Boolean) -> Unit,
    onDeleteHarvest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Panen, 1 = Lahan Hulu
    var showAddHarvestDialog by remember { mutableStateOf(false) }
    var showAddPlotDialog by remember { mutableStateOf(false) }
    var editingHarvest by remember { mutableStateOf<HarvestRecord?>(null) }
    var editingPlot by remember { mutableStateOf<CornPlot?>(null) }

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
                onAddClick = { showAddHarvestDialog = true },
                onUpdateStatusClick = { editingHarvest = it },
                onDeleteClick = onDeleteHarvest
            )
        } else {
            PlotsListContent(
                plots = plots,
                onAddClick = { showAddPlotDialog = true },
                onAdvanceStageClick = { editingPlot = it },
                onDeleteClick = onDeletePlot
            )
        }
    }

    if (showAddHarvestDialog) {
        AddHarvestDialog(
            plots = plots,
            collectors = collectors,
            onDismiss = { showAddHarvestDialog = false },
            onSave = { plotName, variety, weight, moisture, grade, price, buyer, status, notes, autoIncome ->
                onAddHarvest(plotName, variety, weight, moisture, grade, price, buyer, status, notes, autoIncome)
                showAddHarvestDialog = false
            }
        )
    }

    if (showAddPlotDialog) {
        AddPlotDialog(
            onDismiss = { showAddPlotDialog = false },
            onSave = { name, variety, area, stage, hst, estYield, loc, notes ->
                onAddPlot(name, variety, area, stage, hst, estYield, loc, notes)
                showAddPlotDialog = false
            }
        )
    }

    editingHarvest?.let { target ->
        UpdateHarvestStatusDialog(
            harvest = target,
            collectors = collectors,
            onDismiss = { editingHarvest = null },
            onConfirm = { newStatus, buyer, price, recordIncome ->
                onUpdateHarvestStatus(target, newStatus, buyer, price, recordIncome)
                editingHarvest = null
            }
        )
    }

    editingPlot?.let { target ->
        UpdatePlotStageDialog(
            plot = target,
            onDismiss = { editingPlot = null },
            onConfirm = { stage, hst ->
                onAdvancePlotStage(target, stage, hst)
                editingPlot = null
            }
        )
    }
}

@Composable
private fun HarvestListContent(
    harvests: List<HarvestRecord>,
    onAddClick: () -> Unit,
    onUpdateStatusClick: (HarvestRecord) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    val totalKg = harvests.sumOf { it.weightKg }
    val avgMoisture = if (harvests.isNotEmpty()) harvests.map { it.moisturePercent }.average() else 0.0
    val totalSales = harvests.filter { it.status == HarvestStatus.TERJUAL.name }.sumOf { it.totalRevenue }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        if (harvests.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Agriculture,
                    title = "Belum Ada Catatan Panen",
                    description = "Catat hasil panen pipilan jagung lengkap dengan kadar air, grade mutu, dan harga pengepul secara digital.",
                    ctaLabel = "Catat Panen Pertama",
                    onCtaClick = onAddClick
                )
            }
        } else {
            items(harvests, key = { it.id }) { item ->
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
                                FilledTonalButton(
                                    onClick = { onUpdateStatusClick(item) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Perbarui Status / Jual")
                                }
                            }

                            IconButton(onClick = { onDeleteClick(item.id) }) {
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
    onAddClick: () -> Unit,
    onAdvanceStageClick: (CornPlot) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Blok Lahan Jagung (Hulu)",
                subtitle = "Kelola varietas, luas tanam, dan progres HST",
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

        if (plots.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Grass,
                    title = "Belum Ada Blok Lahan",
                    description = "Tambahkan blok lahan jagung Anda untuk memantau fase tumbuh dan estimasi bobot panen.",
                    ctaLabel = "Tambah Lahan Baru",
                    onCtaClick = onAddClick
                )
            }
        } else {
            items(plots, key = { it.id }) { plot ->
                val stage = GrowthStage.fromRaw(plot.growthStage)
                val progress = (plot.daysAfterPlanting.toFloat() / 105f).coerceIn(0f, 1f)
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
                            Text("Umur: ${plot.daysAfterPlanting} HST (${stage.hstRange})", style = MaterialTheme.typography.labelSmall)
                            Text("Target: ${formatWeight(plot.estimatedYieldKg)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        if (plot.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(plot.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { onAdvanceStageClick(plot) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Update Fase / HST")
                            }
                            IconButton(onClick = { onDeleteClick(plot.id) }) {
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

@Composable
private fun AddPlotDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, GrowthStage, Long, Double, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("NK 212") }
    var areaText by remember { mutableStateOf("1.0") }
    var hstText by remember { mutableStateOf("30") }
    var estYieldText by remember { mutableStateOf("7500") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedStage by remember { mutableStateOf(GrowthStage.VEGETATIF) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Blok Lahan Hulu") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Blok Lahan") },
                    placeholder = { Text("Blok Utara A1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = variety,
                    onValueChange = { variety = it },
                    label = { Text("Varietas Jagung") },
                    placeholder = { Text("NK 212 / Bisi 18 / P32") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = areaText,
                        onValueChange = { areaText = it },
                        label = { Text("Luas (ha)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hstText,
                        onValueChange = { hstText = it },
                        label = { Text("Umur (HST)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = estYieldText,
                    onValueChange = { estYieldText = it },
                    label = { Text("Estimasi Panen (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Desa / Wilayah") },
                    placeholder = { Text("Kec. Purwodadi, Grobogan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Fase Pertumbuhan:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GrowthStage.entries) { stage ->
                        FilterChip(
                            selected = selectedStage == stage,
                            onClick = { selectedStage = stage },
                            label = { Text(stage.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Agronomi (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val area = areaText.replace(",", ".").toDoubleOrNull()
                val hst = hstText.toLongOrNull()
                val est = estYieldText.replace(",", ".").toDoubleOrNull() ?: 0.0
                when {
                    name.isBlank() -> error = "Nama blok lahan wajib diisi."
                    variety.isBlank() -> error = "Varietas wajib diisi."
                    area == null || area <= 0.0 -> error = "Luas lahan harus angka > 0."
                    hst == null || hst !in 0L..365L -> error = "HST harus 0-365 hari."
                    location.isBlank() -> error = "Lokasi lahan wajib diisi."
                    else -> onSave(name, variety, area, selectedStage, hst, est, location, notes)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun UpdatePlotStageDialog(
    plot: CornPlot,
    onDismiss: () -> Unit,
    onConfirm: (GrowthStage, Long) -> Unit
) {
    var stage by remember { mutableStateOf(GrowthStage.fromRaw(plot.growthStage)) }
    var hstText by remember { mutableStateOf(plot.daysAfterPlanting.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perbarui Fase ${plot.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hstText,
                    onValueChange = { hstText = it },
                    label = { Text("Hari Setelah Tanam (HST)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilih Fase:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GrowthStage.entries) { item ->
                        FilterChip(
                            selected = stage == item,
                            onClick = { stage = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val hst = hstText.toLongOrNull()?.coerceIn(0L, 365L) ?: plot.daysAfterPlanting
                onConfirm(stage, hst)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun AddHarvestDialog(
    plots: List<CornPlot>,
    collectors: List<CollectorPartner>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, QualityGrade, Long, String, HarvestStatus, String, Boolean) -> Unit
) {
    var plotName by remember { mutableStateOf(plots.firstOrNull()?.name.orEmpty()) }
    var variety by remember { mutableStateOf(plots.firstOrNull()?.variety ?: "NK 212") }
    var weightText by remember { mutableStateOf("") }
    var moistureText by remember { mutableStateOf("15.0") }
    var priceText by remember { mutableStateOf(collectors.firstOrNull()?.offeredPricePerKg?.toString() ?: "5600") }
    var buyerName by remember { mutableStateOf(collectors.firstOrNull()?.name.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf(QualityGrade.GRADE_A) }
    var status by remember { mutableStateOf(HarvestStatus.TERCATAT) }
    var autoRecordIncome by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewRevenue = ((weightText.replace(",", ".").toDoubleOrNull() ?: 0.0) *
        (priceText.toLongOrNull() ?: 0L)).toLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Hasil Panen Jagung") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (plots.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(plots) { p ->
                            FilterChip(
                                selected = plotName == p.name,
                                onClick = {
                                    plotName = p.name
                                    variety = p.variety
                                },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = plotName,
                    onValueChange = { plotName = it },
                    label = { Text("Nama Lahan / Blok") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = variety,
                    onValueChange = { variety = it },
                    label = { Text("Varietas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Bobot (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = moistureText,
                        onValueChange = { moistureText = it },
                        label = { Text("Kadar Air (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Mutu Pipilan:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QualityGrade.entries) { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = { grade = g },
                            label = { Text("${g.name.replace("_", " ")} (${g.moistureHint})") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Harga (Rp/kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyerName,
                        onValueChange = { buyerName = it },
                        label = { Text("Pengepul") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Estimasi Nilai: ${formatRupiah(previewRevenue)}", style = MonoKpiMedium, color = MaterialTheme.colorScheme.primary)
                Text("Status Pasca-Panen:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HarvestStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                if (status == HarvestStatus.TERJUAL) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoRecordIncome, onCheckedChange = { autoRecordIncome = it })
                        Text("Otomatis catat ke Pemasukan Bulanan", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val weight = weightText.replace(",", ".").toDoubleOrNull()
                val moisture = moistureText.replace(",", ".").toDoubleOrNull()
                val price = priceText.toLongOrNull() ?: 0L
                when {
                    plotName.isBlank() -> error = "Nama lahan wajib diisi."
                    variety.isBlank() -> error = "Varietas wajib diisi."
                    weight == null || weight <= 0.0 -> error = "Bobot panen harus > 0 kg."
                    moisture == null || moisture !in 5.0..45.0 -> error = "Kadar air harus antara 5% - 45%."
                    else -> onSave(plotName, variety, weight, moisture, grade, price, buyerName, status, notes, autoRecordIncome)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun UpdateHarvestStatusDialog(
    harvest: HarvestRecord,
    collectors: List<CollectorPartner>,
    onDismiss: () -> Unit,
    onConfirm: (HarvestStatus, String, Long, Boolean) -> Unit
) {
    var status by remember { mutableStateOf(HarvestStatus.fromRaw(harvest.status)) }
    var buyer by remember { mutableStateOf(harvest.buyerName) }
    var priceText by remember { mutableStateOf(harvest.pricePerKg.toString()) }
    var recordIncome by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Status Panen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${harvest.plotName} • ${formatWeight(harvest.weightKg)}", style = MaterialTheme.typography.bodyMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HarvestStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                if (collectors.isNotEmpty()) {
                    Text("Pilih Pengepul Cepat:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(collectors) { c ->
                            FilterChip(
                                selected = buyer == c.name,
                                onClick = {
                                    buyer = c.name
                                    priceText = c.offeredPricePerKg.toString()
                                },
                                label = { Text("${c.name} (${formatRupiah(c.offeredPricePerKg)})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = buyer,
                    onValueChange = { buyer = it },
                    label = { Text("Nama Pengepul / Pembeli") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Harga Deal (Rp/kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (status == HarvestStatus.TERJUAL) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recordIncome, onCheckedChange = { recordIncome = it })
                        Text("Otomatis catat pemasukan ke Keuangan Bulanan", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val price = priceText.toLongOrNull() ?: harvest.pricePerKg
                onConfirm(status, buyer, price, recordIncome)
            }) { Text("Perbarui") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
