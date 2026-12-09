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
import com.example.data.model.CollectorStatus
import com.example.ui.components.DatePickerButtonField
import com.example.util.formatShortDayMonth

@Composable
internal fun AddMarketPriceDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, Long, String) -> Unit
) {
    var recordedAtMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dateLabel by remember { mutableStateOf(formatShortDayMonth(System.currentTimeMillis())) }
    var dryPriceText by remember { mutableStateOf("") }
    var wetPriceText by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Pasar Induk / Pengepul Lokal") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Harga Komoditas Jagung") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerButtonField(
                    label = "Tanggal Observasi",
                    selectedMillis = recordedAtMillis,
                    onDateSelected = { millis ->
                        recordedAtMillis = millis
                        dateLabel = formatShortDayMonth(millis)
                    }
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Label Grafik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dryPriceText,
                    onValueChange = { dryPriceText = it },
                    label = { Text("Pipilan Kering KA 15% (Rp/kg)") },
                    placeholder = { Text("5750") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wetPriceText,
                    onValueChange = { wetPriceText = it },
                    label = { Text("Pipilan Basah KA 25% (Rp/kg)") },
                    placeholder = { Text("4400") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Sumber Pasar / Pengepul") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val dry = dryPriceText.toLongOrNull()
                val wet = wetPriceText.toLongOrNull()
                when {
                    dateLabel.isBlank() -> error = "Label tanggal wajib diisi."
                    dry == null || dry <= 0L -> error = "Harga pipilan kering harus > 0."
                    wet == null || wet < 0L -> error = "Harga pipilan basah tidak valid."
                    source.isBlank() -> error = "Sumber pasar wajib diisi."
                    else -> onSave(dateLabel, recordedAtMillis, dry, wet, source)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun AddOrEditCollectorDialog(
    initialCollector: CollectorPartner? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, Long, CollectorStatus, String) -> Unit
) {
    val isEdit = initialCollector != null
    var name by remember { mutableStateOf(initialCollector?.name.orEmpty()) }
    var location by remember { mutableStateOf(initialCollector?.marketLocation.orEmpty()) }
    var phone by remember { mutableStateOf(initialCollector?.phone.orEmpty()) }
    var priceText by remember { mutableStateOf(initialCollector?.offeredPricePerKg?.toString() ?: "5700") }
    var schedule by remember { mutableStateOf(initialCollector?.pickupSchedule ?: "Setiap Senin & Kamis") }
    var quotaText by remember { mutableStateOf(initialCollector?.minQuotaKg?.toString() ?: "1000") }
    var status by remember {
        mutableStateOf(initialCollector?.let { CollectorStatus.fromRaw(it.status) } ?: CollectorStatus.AKTIF)
    }
    var notes by remember { mutableStateOf(initialCollector?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Mitra Pengepul" else "Tambah Mitra Pengepul Pasar") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Pengepul / Koperasi") },
                    placeholder = { Text("UD Sumber Tani / Pengepul Pak Budi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Lokasi Pasar / Gudang") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor Telepon / WhatsApp") },
                    placeholder = { Text("0812xxxxxxxx") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                        value = quotaText,
                        onValueChange = { quotaText = it },
                        label = { Text("Kuota Min (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Jadwal Penjemputan Berkala") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isEdit) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CollectorStatus.entries) { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Syarat Kadar Air / Pembayaran") },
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
                val price = priceText.toLongOrNull() ?: 0L
                val quota = quotaText.toLongOrNull() ?: 0L
                when {
                    name.isBlank() -> error = "Nama pengepul wajib diisi."
                    location.isBlank() -> error = "Lokasi pasar/gudang wajib diisi."
                    schedule.isBlank() -> error = "Jadwal penjemputan wajib diisi."
                    else -> onSave(name, location, phone, price, schedule, quota, status, notes)
                }
            }) { Text(if (isEdit) "Perbarui" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun SyncCollectorDialog(
    collector: CollectorPartner,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, CollectorStatus, Boolean) -> Unit
) {
    var priceText by remember { mutableStateOf(collector.offeredPricePerKg.toString()) }
    var schedule by remember { mutableStateOf(collector.pickupSchedule) }
    var status by remember { mutableStateOf(CollectorStatus.fromRaw(collector.status)) }
    var pushToMarketChart by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sinkron Berkala: ${collector.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Penawaran Harga Terbaru (Rp/kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Jadwal Angkut / Pengiriman") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CollectorStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pushToMarketChart, onCheckedChange = { pushToMarketChart = it })
                    Text("Simpan juga ke Grafik Tren Harga Pasar", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val price = priceText.toLongOrNull() ?: collector.offeredPricePerKg
                onConfirm(price, schedule.ifBlank { collector.pickupSchedule }, status, pushToMarketChart)
            }) { Text("Sinkronkan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
