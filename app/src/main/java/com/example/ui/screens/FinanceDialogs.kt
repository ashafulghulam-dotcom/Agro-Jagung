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
import com.example.data.model.CornPlot
import com.example.data.model.FinanceTransaction
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.components.DatePickerButtonField
import com.example.util.formatDecimal
import com.example.util.formatMonthKeyIndonesian
import com.example.util.formatRupiah
import com.example.util.monthKeyFromMillis
import kotlin.math.roundToLong

@Composable
internal fun AddOrEditTransactionDialog(
    initialTx: FinanceTransaction? = null,
    plots: List<CornPlot>,
    onDismiss: () -> Unit,
    onSave: (String, TransactionType, TransactionCategory, Long, Long, String, String) -> Unit
) {
    val isEdit = initialTx != null
    var title by remember { mutableStateOf(initialTx?.title.orEmpty()) }
    var type by remember {
        mutableStateOf(initialTx?.let { TransactionType.fromRaw(it.type) } ?: TransactionType.PENGELUARAN)
    }
    var category by remember {
        mutableStateOf(initialTx?.let { TransactionCategory.fromRaw(it.category) } ?: TransactionCategory.PUPUK)
    }
    var amountText by remember { mutableStateOf(initialTx?.amount?.toString().orEmpty()) }
    var dateMillis by remember {
        mutableLongStateOf(
            initialTx?.transactionDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }
    var linkedPlotName by remember { mutableStateOf(initialTx?.plotName.orEmpty()) }
    var notes by remember { mutableStateOf(initialTx?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Transaksi Keuangan" else "Catat Transaksi Keuangan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                if (t == TransactionType.PEMASUKAN) {
                                    category = TransactionCategory.PENJUALAN_PANEN
                                } else if (category == TransactionCategory.PENJUALAN_PANEN) {
                                    category = TransactionCategory.PUPUK
                                }
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
                DatePickerButtonField(
                    label = "Tanggal Transaksi",
                    selectedMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Uraian Transaksi") },
                    placeholder = { Text("Beli Pupuk Urea 4 sak / Jual Pipilan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TransactionCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                if (plots.isNotEmpty()) {
                    Text("Kaitkan ke Blok Lahan (untuk HPP & ROI):", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = linkedPlotName.isBlank(),
                                onClick = { linkedPlotName = "" },
                                label = { Text("Umum") }
                            )
                        }
                        items(plots) { plot ->
                            FilterChip(
                                selected = linkedPlotName == plot.name,
                                onClick = { linkedPlotName = plot.name },
                                label = { Text(plot.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Masuk ke laporan bulan: ${formatMonthKeyIndonesian(monthKeyFromMillis(dateMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toLongOrNull()
                when {
                    title.isBlank() -> error = "Uraian transaksi wajib diisi."
                    amt == null || amt <= 0L -> error = "Nominal harus > Rp 0."
                    else -> onSave(title, type, category, amt, dateMillis, linkedPlotName, notes)
                }
            }) { Text(if (isEdit) "Perbarui" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun AddOrEditInventoryDialog(
    initialItem: InventoryItem? = null,
    plots: List<CornPlot>,
    onDismiss: () -> Unit,
    onSave: (String, InventoryCategory, Double, String, Double, Long, String, Boolean, String) -> Unit
) {
    val isEdit = initialItem != null
    var name by remember { mutableStateOf(initialItem?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(initialItem?.let { InventoryCategory.fromRaw(it.category) } ?: InventoryCategory.PUPUK)
    }
    var qtyText by remember { mutableStateOf(initialItem?.quantity?.toString().orEmpty()) }
    var unit by remember { mutableStateOf(initialItem?.unit ?: "kg") }
    var minText by remember { mutableStateOf(initialItem?.minStockThreshold?.toString() ?: "25") }
    var priceText by remember { mutableStateOf(initialItem?.unitPrice?.toString() ?: "3500") }
    var notes by remember { mutableStateOf(initialItem?.notes.orEmpty()) }
    var recordExpense by remember { mutableStateOf(!isEdit) }
    var linkedPlotName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val estimatedCost = ((qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0) *
        (priceText.toLongOrNull() ?: 0L)).roundToLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Detail Inventaris" else "Tambah Inventaris Pupuk & Saprodi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InventoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Barang") },
                    placeholder = { Text("Pupuk Urea / NPK Phonska / Benih NK212") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text(if (isEdit) "Jumlah Stok" else "Stok Awal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Satuan") },
                        placeholder = { Text("kg/sak/L") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        label = { Text("Batas Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Harga/Satuan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isEdit && estimatedCost > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recordExpense, onCheckedChange = { recordExpense = it })
                        Text(
                            "Catat otomatis sebagai Pengeluaran (${formatRupiah(estimatedCost)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (recordExpense && plots.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = linkedPlotName.isBlank(),
                                    onClick = { linkedPlotName = "" },
                                    label = { Text("Lahan Umum") }
                                )
                            }
                            items(plots) { p ->
                                FilterChip(
                                    selected = linkedPlotName == p.name,
                                    onClick = { linkedPlotName = p.name },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Dosis / Pemasok") },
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
                val qty = qtyText.replace(",", ".").toDoubleOrNull()
                val min = minText.replace(",", ".").toDoubleOrNull() ?: 0.0
                val price = priceText.toLongOrNull() ?: 0L
                when {
                    name.isBlank() -> error = "Nama barang wajib diisi."
                    qty == null || qty < 0.0 -> error = "Stok tidak valid."
                    unit.isBlank() -> error = "Satuan wajib diisi."
                    else -> onSave(name, category, qty, unit, min, price, notes, recordExpense, linkedPlotName)
                }
            }) { Text(if (isEdit) "Perbarui" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun BulkStockAdjustDialog(
    item: InventoryItem,
    plots: List<CornPlot>,
    onDismiss: () -> Unit,
    onConfirm: (Double, Boolean, String) -> Unit
) {
    var isAddMode by remember { mutableStateOf(false) } // false = Pemakaian (-), true = Beli/Tambah (+)
    var amountText by remember { mutableStateOf("25") }
    var recordExpense by remember { mutableStateOf(true) }
    var linkedPlotName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val presets = listOf(5.0, 10.0, 25.0, 50.0)
    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val signedDelta = if (isAddMode) parsedAmount else -parsedAmount
    val previewStock = (item.quantity + signedDelta).coerceAtLeast(0.0)
    val restockCost = (parsedAmount * item.unitPrice).roundToLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mutasi Stok: ${item.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Stok saat ini: ${formatDecimal(item.quantity, 1)} ${item.unit}  →  Setelah mutasi: ${formatDecimal(previewStock, 1)} ${item.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isAddMode,
                        onClick = { isAddMode = false },
                        label = { Text("Pemakaian (-)") }
                    )
                    FilterChip(
                        selected = isAddMode,
                        onClick = { isAddMode = true },
                        label = { Text("Restok / Beli (+)") }
                    )
                }
                Text("Pilihan Cepat (${item.unit}):", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        FilterChip(
                            selected = parsedAmount == preset,
                            onClick = { amountText = preset.toLong().toString() },
                            label = { Text("${if (isAddMode) "+" else "-"}${preset.toLong()} ${item.unit}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Jumlah (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isAddMode && item.unitPrice > 0L && parsedAmount > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recordExpense, onCheckedChange = { recordExpense = it })
                        Text(
                            "Catat otomatis pengeluaran kas (${formatRupiah(restockCost)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (recordExpense && plots.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = linkedPlotName.isBlank(),
                                    onClick = { linkedPlotName = "" },
                                    label = { Text("Lahan Umum") }
                                )
                            }
                            items(plots) { p ->
                                FilterChip(
                                    selected = linkedPlotName == p.name,
                                    onClick = { linkedPlotName = p.name },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (parsedAmount <= 0.0) {
                    error = "Masukkan jumlah lebih dari 0."
                } else {
                    onConfirm(signedDelta, isAddMode && recordExpense, linkedPlotName)
                }
            }) { Text("Terapkan Mutasi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
