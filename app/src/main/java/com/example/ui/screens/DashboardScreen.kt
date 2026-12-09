package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlertPriority
import com.example.data.model.CornPlot
import com.example.data.model.GrowthStage
import com.example.data.model.HarvestRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MarketPricePoint
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroErrorBanner
import com.example.ui.components.AgroKpiCard
import com.example.ui.components.AgroLoadingState
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.ForestLeafPrimary
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.RainSkyBlue
import com.example.ui.theme.WarningAmber
import com.example.util.formatDecimal
import com.example.util.formatMonthKeyIndonesian
import com.example.util.formatRupiah
import com.example.util.formatRupiahCompact
import com.example.util.formatWeight
import com.example.viewmodel.DerivedSmartAlert
import com.example.viewmodel.MonthlySummary
import com.example.viewmodel.WeatherUiState

@Composable
fun DashboardScreen(
    farmerName: String,
    plots: List<CornPlot>,
    harvests: List<HarvestRecord>,
    marketPrices: List<MarketPricePoint>,
    inventory: List<InventoryItem>,
    monthlySummary: MonthlySummary,
    weatherState: WeatherUiState,
    alerts: List<DerivedSmartAlert>,
    dueCalendarTasksCount: Int,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenHarvestTab: () -> Unit,
    onOpenMarketTab: () -> Unit,
    onOpenFinanceTab: () -> Unit,
    onOpenWeatherTab: () -> Unit,
    onOpenCalendarAndRoi: () -> Unit,
    onOpenAlertsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalHarvestKg = harvests.sumOf { it.weightKg }
    val totalAreaHa = plots.sumOf { it.areaHectares }
    val latestPrice = marketPrices.lastOrNull()
    val lowStockCount = inventory.count { it.quantity <= it.minStockThreshold }
    val urgentAlerts = alerts.filter { !it.acknowledged && it.priority == AlertPriority.TINGGI }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (errorMessage != null) {
            item {
                AgroErrorBanner(
                    message = errorMessage,
                    onRetry = onRetry
                )
            }
        }

        if (isLoading && plots.isEmpty() && harvests.isEmpty() && inventory.isEmpty()) {
            item {
                AgroLoadingState(message = "Menyinkronkan ringkasan lahan, panen, & keuangan...")
            }
        }
        // Editorial Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_cornfield_1796818699704),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xDD0B2E1A),
                                        Color(0xAA0F3D23),
                                        Color(0x330F3D23)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Halo, $farmerName",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFE5A8)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ringkasan Hulu ke Hilir",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${plots.size} blok lahan aktif • Total ${formatDecimal(totalAreaHa, 2)} ha",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = onOpenHarvestTab,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_quick_harvest_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Agriculture,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Catat Panen")
                            }
                            FilledTonalButton(
                                onClick = onOpenMarketTab,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_quick_market_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Cek Harga")
                            }
                        }
                    }
                }
            }
        }

        // Urgent Smart Alert Banner
        if (urgentAlerts.isNotEmpty()) {
            item {
                val top = urgentAlerts.first()
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAlertsSheet() }
                        .testTag("dashboard_urgent_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(WarningAmber.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${urgentAlerts.size} Peringatan Pintar Aktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarningAmber
                            )
                            Text(
                                text = top.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = top.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AgroKpiCard(
                        title = "Total Panen",
                        value = formatWeight(totalHarvestKg),
                        subtitle = "${harvests.size} catatan panen",
                        icon = Icons.Filled.Agriculture,
                        accentColor = ForestLeafPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenHarvestTab() }
                    )
                    AgroKpiCard(
                        title = "Laba ${formatMonthKeyIndonesian(monthlySummary.monthKey).substringBefore(" ")}",
                        value = formatRupiahCompact(monthlySummary.netProfit),
                        subtitle = "Masuk ${formatRupiahCompact(monthlySummary.totalIncome)}",
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = if (monthlySummary.netProfit >= 0) ProfitEmerald else ExpenseTerracotta,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenFinanceTab() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AgroKpiCard(
                        title = "Pipilan Kering",
                        value = if (latestPrice != null) formatRupiah(latestPrice.dryKernelPrice) else "Belum ada",
                        subtitle = latestPrice?.marketSource ?: "Catat harga pasar",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = CornGoldSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMarketTab() }
                    )
                    AgroKpiCard(
                        title = "Inventaris Pupuk",
                        value = "${inventory.size} item",
                        subtitle = if (lowStockCount > 0) "$lowStockCount stok menipis!" else "Stok aman terkendali",
                        icon = Icons.Filled.Inventory2,
                        accentColor = if (lowStockCount > 0) ExpenseTerracotta else ForestLeafPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenFinanceTab() }
                    )
                }
            }
        }

        // Live Weather Strip
        item {
            val snap = weatherState.snapshot
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenWeatherTab() }
                    .testTag("dashboard_weather_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RainSkyBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = null,
                            tint = RainSkyBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snap?.regionName ?: weatherState.selectedRegion.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (snap != null) {
                                "${snap.conditionLabel} • Kelembapan ${snap.humidityPercent}% • Angin ${formatDecimal(snap.windSpeedKmh)} km/j"
                            } else {
                                "Memuat cuaca & panduan perawatan jagung..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (snap != null) {
                        Text(
                            text = "${formatDecimal(snap.temperatureC, 0)}°C",
                            style = MonoKpiMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Kalender Tanam HST & Analisis ROI Quick Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCalendarAndRoi() }
                    .testTag("dashboard_calendar_roi_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kalender Tanam HST & ROI Lahan",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (dueCalendarTasksCount > 0) {
                                "$dueCalendarTasksCount tahapan budidaya aktif/jatuh tempo • Cek HPP/kg & ROI"
                            } else {
                                "Jadwal pupuk otomatis 0-105 HST, yield ton/ha, & laba per blok"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (dueCalendarTasksCount > 0) {
                        AgroStatusChip(
                            label = "$dueCalendarTasksCount tugas",
                            containerColor = WarningAmber.copy(alpha = 0.2f),
                            contentColor = WarningAmber
                        )
                    }
                }
            }
        }

        // Active Plots (Hulu) Section
        item {
            SectionHeader(
                title = "Status Lahan Hulu",
                subtitle = "Pemantauan fase tanam jagung real-time",
                action = {
                    FilledTonalButton(
                        onClick = onOpenHarvestTab,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Kelola")
                    }
                }
            )
        }

        if (plots.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Grass,
                    title = "Belum Ada Blok Lahan Tercatat",
                    description = "Mulai pencatatan hulu dengan menambahkan blok lahan jagung, varietas benih, dan umur tanaman (HST).",
                    ctaLabel = "Tambah Blok Lahan",
                    onCtaClick = onOpenHarvestTab
                )
            }
        } else {
            items(plots.take(4), key = { it.id }) { plot ->
                val stage = GrowthStage.fromRaw(plot.growthStage)
                val progress = (plot.daysAfterPlanting.toFloat() / 105f).coerceIn(0f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(18.dp),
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
                                Text(
                                    text = plot.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${plot.variety} • ${formatDecimal(plot.areaHectares, 2)} ha • ${plot.locationName}",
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
                                text = "Umur: ${plot.daysAfterPlanting} HST",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Estimasi: ${formatWeight(plot.estimatedYieldKg)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.copyright_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.testTag("dashboard_copyright_text")
                )
            }
        }
    }
}
