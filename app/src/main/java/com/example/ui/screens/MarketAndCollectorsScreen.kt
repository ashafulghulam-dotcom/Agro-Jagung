package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CollectorPartner
import com.example.data.model.CollectorStatus
import com.example.data.model.MarketPricePoint
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.CommodityPriceTrendChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.ForestLeafPrimary
import com.example.ui.theme.MonoKpiLarge
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import com.example.util.formatShortDayMonth
import com.example.util.formatWeight

@Composable
fun MarketAndCollectorsScreen(
    marketPrices: List<MarketPricePoint>,
    collectors: List<CollectorPartner>,
    onAddMarketPrice: (String, Long, Long, String) -> Unit,
    onDeleteMarketPrice: (String) -> Unit,
    onAddCollector: (String, String, String, Long, String, Long, String) -> Unit,
    onSyncCollectorQuote: (CollectorPartner, Long, String, CollectorStatus, Boolean) -> Unit,
    onDeleteCollector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddPriceDialog by remember { mutableStateOf(false) }
    var showAddCollectorDialog by remember { mutableStateOf(false) }
    var syncingCollector by remember { mutableStateOf<CollectorPartner?>(null) }

    val latest = marketPrices.lastOrNull()
    val previous = if (marketPrices.size >= 2) marketPrices[marketPrices.size - 2] else null
    val deltaDry = if (latest != null && previous != null && previous.dryKernelPrice > 0) {
        ((latest.dryKernelPrice - previous.dryKernelPrice) * 100.0) / previous.dryKernelPrice
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Price Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Pipilan Kering (KA 15%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (latest != null) formatRupiah(latest.dryKernelPrice) else "Rp -",
                            style = MonoKpiLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (deltaDry != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (deltaDry >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = if (deltaDry >= 0) ProfitEmerald else ExpenseTerracotta,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${if (deltaDry >= 0) "+" else ""}${formatDecimal(deltaDry, 1)}% dr sebelumnya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (deltaDry >= 0) ProfitEmerald else ExpenseTerracotta
                                )
                            }
                        } else {
                            Text(
                                text = latest?.marketSource ?: "Catat harga pasar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Pipilan Basah (KA 25%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (latest != null) formatRupiah(latest.wetKernelPrice) else "Rp -",
                            style = MonoKpiLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = latest?.dateLabel ?: "Belum ada data",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        // Commodity Price Trend Chart
        item {
            CommodityPriceTrendChart(points = marketPrices)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = { showAddPriceDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_market_price_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Catat Harga Pasar")
                }
            }
        }

        // Recent Price Log Strip
        if (marketPrices.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Riwayat Harga Komoditas",
                    subtitle = "Sumber pasar & pengepul tercatat"
                )
            }
            items(marketPrices.reversed().take(5), key = { it.id }) { pt ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pt.marketSource, style = MaterialTheme.typography.titleSmall)
                            Text(pt.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Kering: ${formatRupiah(pt.dryKernelPrice)}", style = MaterialTheme.typography.labelMedium, color = CornGoldSecondary)
                            Text("Basah: ${formatRupiah(pt.wetKernelPrice)}", style = MaterialTheme.typography.labelSmall, color = ForestLeafPrimary)
                        }
                        IconButton(onClick = { onDeleteMarketPrice(pt.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus harga", tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        // Periodic Market Collector Partners
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Integrasi Pengepul Pasar",
                subtitle = "Penawaran harga berkala & jadwal penjemputan",
                action = {
                    FilledTonalButton(
                        onClick = { showAddCollectorDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_collector_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pengepul")
                    }
                }
            )
        }

        if (collectors.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.LocalShipping,
                    title = "Belum Ada Mitra Pengepul",
                    description = "Daftarkan pengepul, koperasi, atau pembeli pasar induk untuk membandingkan harga tawar dan menjadwalkan penjemputan berkala.",
                    ctaLabel = "Tambah Mitra Pengepul",
                    onCtaClick = { showAddCollectorDialog = true }
                )
            }
        } else {
            items(collectors, key = { it.id }) { collector ->
                val status = CollectorStatus.fromRaw(collector.status)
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
                                Text(collector.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    collector.marketLocation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AgroStatusChip(
                                label = status.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Penawaran Terkini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${formatRupiah(collector.offeredPricePerKg)}/kg", style = MonoKpiMedium, color = ProfitEmerald)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Jadwal Berkala", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(collector.pickupSchedule, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Kuota min: ${formatWeight(collector.minQuotaKg.toDouble())} • Sinkron terakhir: ${formatShortDate(collector.lastSyncMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { syncingCollector = collector },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sinkron Berkala")
                            }

                            if (collector.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${collector.phone}")
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Call,
                                        contentDescription = stringResource(R.string.cd_call_collector),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hubungi")
                                }
                            }

                            IconButton(onClick = { onDeleteCollector(collector.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus pengepul", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddPriceDialog) {
        AddMarketPriceDialog(
            onDismiss = { showAddPriceDialog = false },
            onSave = { label, dry, wet, source ->
                onAddMarketPrice(label, dry, wet, source)
                showAddPriceDialog = false
            }
        )
    }

    if (showAddCollectorDialog) {
        AddCollectorDialog(
            onDismiss = { showAddCollectorDialog = false },
            onSave = { name, loc, phone, price, schedule, quota, notes ->
                onAddCollector(name, loc, phone, price, schedule, quota, notes)
                showAddCollectorDialog = false
            }
        )
    }

    syncingCollector?.let { partner ->
        SyncCollectorDialog(
            collector = partner,
            onDismiss = { syncingCollector = null },
            onConfirm = { newPrice, newSchedule, newStatus, alsoLogPrice ->
                onSyncCollectorQuote(partner, newPrice, newSchedule, newStatus, alsoLogPrice)
                syncingCollector = null
            }
        )
    }
}

@Composable
private fun AddMarketPriceDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, String) -> Unit
) {
    var dateLabel by remember { mutableStateOf(formatShortDayMonth(System.currentTimeMillis())) }
    var dryPriceText by remember { mutableStateOf("") }
    var wetPriceText by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Pasar Induk / Pengepul Lokal") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Harga Komoditas Jagung") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Tanggal (Label Grafik)") },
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
                    else -> onSave(dateLabel, dry, wet, source)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun AddCollectorDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, Long, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("5700") }
    var schedule by remember { mutableStateOf("Setiap Senin & Kamis") }
    var quotaText by remember { mutableStateOf("1000") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Mitra Pengepul Pasar") },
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
                    label = { Text("Nomor Telepon / WA") },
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
                    else -> onSave(name, location, phone, price, schedule, quota, notes)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SyncCollectorDialog(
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
