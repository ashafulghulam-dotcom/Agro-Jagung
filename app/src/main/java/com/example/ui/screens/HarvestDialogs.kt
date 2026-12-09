package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CollectorPartner
import com.example.data.model.CornPlot
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.QualityGrade
import com.example.ui.components.DatePickerButtonField
import com.example.ui.theme.MonoKpiMedium
import com.example.util.formatRupiah
import com.example.util.formatWeight
import kotlin.math.roundToLong

@Composable
internal fun AddOrEditPlotDialog(
    initialPlot: CornPlot? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, GrowthStage, Long, Double, String, String) -> Unit
) {
    val isEdit = initialPlot != null
    var name by remember { mutableStateOf(initialPlot?.name.orEmpty()) }
    var variety by remember { mutableStateOf(initialPlot?.variety ?: "NK 212") }
    var areaText by remember { mutableStateOf(initialPlot?.areaHectares?.toString() ?: "1.0") }
    var hstText by remember { mutableStateOf(initialPlot?.daysAfterPlanting?.toString() ?: "30") }
    var estYieldText by remember { mutableStateOf(initialPlot?.estimatedYieldKg?.toLong()?.toString() ?: "7500") }
    var location by remember { mutableStateOf(initialPlot?.locationName.orEmpty()) }
    var notes by remember { mutableStateOf(initialPlot?.notes.orEmpty()) }
    var selectedStage by remember {
        mutableStateOf(
            initialPlot?.let { GrowthStage.fromRaw(it.growthStage) } ?: GrowthStage.VEGETATIF
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Detail Blok Lahan" else "Tambah Blok Lahan Hulu") },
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
            }) { Text(if (isEdit) "Perbarui" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun UpdatePlotStageDialog(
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
internal fun AddOrEditHarvestDialog(
    initialHarvest: HarvestRecord? = null,
    plots: List<CornPlot>,
    collectors: List<CollectorPartner>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, QualityGrade, Long, String, HarvestStatus, Long, String, Boolean) -> Unit
) {
    val isEdit = initialHarvest != null
    var plotName by remember { mutableStateOf(initialHarvest?.plotName ?: plots.firstOrNull()?.name.orEmpty()) }
    var variety by remember { mutableStateOf(initialHarvest?.variety ?: plots.firstOrNull()?.variety ?: "NK 212") }
    var weightText by remember { mutableStateOf(initialHarvest?.weightKg?.toString().orEmpty()) }
    var moistureText by remember { mutableStateOf(initialHarvest?.moisturePercent?.toString() ?: "15.0") }
    var priceText by remember {
        mutableStateOf(
            initialHarvest?.pricePerKg?.toString()
                ?: collectors.firstOrNull()?.offeredPricePerKg?.toString()
                ?: "5600"
        )
    }
    var buyerName by remember { mutableStateOf(initialHarvest?.buyerName ?: collectors.firstOrNull()?.name.orEmpty()) }
    var notes by remember { mutableStateOf(initialHarvest?.notes.orEmpty()) }
    var grade by remember {
        mutableStateOf(initialHarvest?.let { QualityGrade.fromRaw(it.qualityGrade) } ?: QualityGrade.GRADE_A)
    }
    var status by remember {
        mutableStateOf(initialHarvest?.let { HarvestStatus.fromRaw(it.status) } ?: HarvestStatus.TERCATAT)
    }
    var harvestDateMillis by remember {
        mutableLongStateOf(
            initialHarvest?.harvestDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }
    var autoRecordIncome by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewRevenue = ((weightText.replace(",", ".").toDoubleOrNull() ?: 0.0) *
        (priceText.toLongOrNull() ?: 0L)).roundToLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Catatan Panen" else "Catat Hasil Panen Jagung") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerButtonField(
                    label = "Tanggal Panen",
                    selectedMillis = harvestDateMillis,
                    onDateSelected = { harvestDateMillis = it }
                )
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
                    else -> onSave(
                        plotName, variety, weight, moisture, grade, price,
                        buyerName, status, harvestDateMillis, notes, autoRecordIncome
                    )
                }
            }) { Text(if (isEdit) "Perbarui" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun UpdateHarvestStatusDialog(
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
