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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CollectorPartner
import com.example.data.model.CollectorStatus
import com.example.data.model.CornPlot
import com.example.data.model.HarvestRecord
import com.example.data.model.HarvestStatus
import com.example.data.model.MarketPricePoint
import com.example.data.model.WhatsAppOfferFormatter
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroErrorBanner
import com.example.ui.components.AgroLoadingState
import com.example.ui.components.AgroSearchField
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.CommodityPriceTrendChart
import com.example.ui.components.ConfirmDeleteDialog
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
import com.example.util.formatWeight

@Composable
fun MarketAndCollectorsScreen(
    farmerName: String,
    plots: List<CornPlot>,
    harvests: List<HarvestRecord>,
    marketPrices: List<MarketPricePoint>,
    collectors: List<CollectorPartner>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onFeedback: (String) -> Unit,
    onAddMarketPrice: (String, Long, Long, Long, String) -> Unit,
    onDeleteMarketPrice: (String) -> Unit,
    onAddCollector: (String, String, String, Long, String, Long, String) -> Unit,
    onUpdateCollectorDetails: (String, String, String, String, Long, String, Long, CollectorStatus, String) -> Unit,
    onSyncCollectorQuote: (CollectorPartner, Long, String, CollectorStatus, Boolean) -> Unit,
    onDeleteCollector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddPriceDialog by remember { mutableStateOf(false) }
    var showAddCollectorDialog by remember { mutableStateOf(false) }
    var editingCollector by remember { mutableStateOf<CollectorPartner?>(null) }
    var syncingCollector by remember { mutableStateOf<CollectorPartner?>(null) }
    var deletingPrice by remember { mutableStateOf<MarketPricePoint?>(null) }
    var deletingCollector by remember { mutableStateOf<CollectorPartner?>(null) }
    var collectorSearch by remember { mutableStateOf("") }

    val readyHarvests = remember(harvests) {
        harvests.filter {
            it.status == HarvestStatus.SIAP_JUAL.name || it.status == HarvestStatus.DIJEMUR.name
        }
    }

    val filteredCollectors = remember(collectors, collectorSearch) {
        val q = collectorSearch.trim().lowercase()
        if (q.isEmpty()) collectors else collectors.filter {
            it.name.lowercase().contains(q) ||
                it.marketLocation.lowercase().contains(q) ||
                it.pickupSchedule.lowercase().contains(q)
        }
    }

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
        if (errorMessage != null) {
            item { AgroErrorBanner(message = errorMessage, onRetry = onRetry) }
        }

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

        // Interactive Commodity Price Trend Chart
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
            items(marketPrices.reversed().take(6), key = { it.id }) { pt ->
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
                        IconButton(onClick = { deletingPrice = pt }) {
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
                subtitle = "Penawaran harga berkala, jadwal jemput & WhatsApp",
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

        if (collectors.isNotEmpty()) {
            item {
                AgroSearchField(
                    query = collectorSearch,
                    onQueryChange = { collectorSearch = it },
                    placeholder = "Cari nama pengepul, pasar, atau jadwal...",
                    testTagName = "search_collectors_field"
                )
            }
        }

        if (isLoading && collectors.isEmpty()) {
            item { AgroLoadingState("Memuat data pasar & pengepul...") }
        } else if (collectors.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.LocalShipping,
                    title = "Belum Ada Mitra Pengepul",
                    description = "Daftarkan pengepul, koperasi, atau pembeli pasar induk untuk membandingkan harga tawar, mengirim penawaran WhatsApp, dan menjadwalkan penjemputan.",
                    ctaLabel = "Tambah Mitra Pengepul",
                    onCtaClick = { showAddCollectorDialog = true }
                )
            }
        } else if (filteredCollectors.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.LocalShipping,
                    title = "Pengepul Tidak Ditemukan",
                    description = "Ubah kata kunci pencarian Anda untuk melihat seluruh mitra pengepul.",
                    ctaLabel = "Tampilkan Semua",
                    onCtaClick = { collectorSearch = "" }
                )
            }
        } else {
            items(filteredCollectors, key = { it.id }) { collector ->
                val status = CollectorStatus.fromRaw(collector.status)
                val normalizedWa = WhatsAppOfferFormatter.normalizeIndonesianPhone(collector.phone)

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
                                Spacer(Modifier.width(4.dp))
                                Text("Sinkron")
                            }

                            OutlinedButton(
                                onClick = {
                                    val msg = WhatsAppOfferFormatter.buildOfferMessage(
                                        farmerName = farmerName,
                                        collector = collector,
                                        readyHarvests = readyHarvests,
                                        plots = plots
                                    )
                                    val opened = if (normalizedWa != null) {
                                        val waUri = Uri.parse("https://wa.me/$normalizedWa?text=${Uri.encode(msg)}")
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                                            true
                                        }.getOrDefault(false)
                                    } else false

                                    if (!opened) {
                                        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(fallbackIntent, "Kirim Penawaran ke ${collector.name}"))
                                        }.onFailure {
                                            onFeedback("Tidak ada aplikasi pesan yang tersedia.")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("whatsapp_offer_${collector.id}")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_whatsapp_collector),
                                    modifier = Modifier.size(16.dp),
                                    tint = ProfitEmerald
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Tawar WA")
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (collector.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${collector.phone}"))
                                            runCatching { context.startActivity(dialIntent) }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Call,
                                            contentDescription = stringResource(R.string.cd_call_collector),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { editingCollector = collector }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit mitra pengepul",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { deletingCollector = collector }) {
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
            onSave = { label, recordedAt, dry, wet, source ->
                onAddMarketPrice(label, recordedAt, dry, wet, source)
                showAddPriceDialog = false
            }
        )
    }

    if (showAddCollectorDialog) {
        AddOrEditCollectorDialog(
            onDismiss = { showAddCollectorDialog = false },
            onSave = { name, loc, phone, price, schedule, quota, _, notes ->
                onAddCollector(name, loc, phone, price, schedule, quota, notes)
                showAddCollectorDialog = false
            }
        )
    }

    editingCollector?.let { partner ->
        AddOrEditCollectorDialog(
            initialCollector = partner,
            onDismiss = { editingCollector = null },
            onSave = { name, loc, phone, price, schedule, quota, status, notes ->
                onUpdateCollectorDetails(partner.id, name, loc, phone, price, schedule, quota, status, notes)
                editingCollector = null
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

    deletingPrice?.let { pt ->
        ConfirmDeleteDialog(
            title = "Hapus Data Harga?",
            message = "Riwayat harga ${pt.marketSource} (${pt.dateLabel}) akan dihapus dari grafik tren komoditas.",
            onConfirm = {
                onDeleteMarketPrice(pt.id)
                deletingPrice = null
            },
            onDismiss = { deletingPrice = null }
        )
    }

    deletingCollector?.let { partner ->
        ConfirmDeleteDialog(
            title = "Hapus Mitra Pengepul?",
            message = "Data mitra ${partner.name} (${partner.marketLocation}) akan dihapus permanen.",
            onConfirm = {
                onDeleteCollector(partner.id)
                deletingCollector = null
            },
            onDismiss = { deletingCollector = null }
        )
    }
}
