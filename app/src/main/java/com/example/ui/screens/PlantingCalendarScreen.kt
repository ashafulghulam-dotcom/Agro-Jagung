package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CornPlot
import com.example.data.model.MilestoneStatus
import com.example.data.model.PlantingCalendarEngine
import com.example.data.model.PlotProfitability
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroStatusChip
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.MonoKpiLarge
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatWeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingCalendarAndRoiScreen(
    plots: List<CornPlot>,
    plotProfitability: List<PlotProfitability>,
    onToggleMilestone: (CornPlot, String) -> Unit,
    onNavigateToPlots: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Kalender Tanam, 1 = HPP & ROI

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalender Tanam & ROI Lahan") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_roi_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_planting_calendar")
                ) {
                    Text("Kalender HST")
                }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_plot_roi")
                ) {
                    Text("HPP & ROI Lahan")
                }
            }

            if (activeTab == 0) {
                PlantingCalendarTabContent(
                    plots = plots,
                    onToggleMilestone = onToggleMilestone,
                    onNavigateToPlots = onNavigateToPlots
                )
            } else {
                PlotProfitabilityTabContent(
                    profitabilityList = plotProfitability,
                    onNavigateToPlots = onNavigateToPlots
                )
            }
        }
    }
}

@Composable
private fun PlantingCalendarTabContent(
    plots: List<CornPlot>,
    onToggleMilestone: (CornPlot, String) -> Unit,
    onNavigateToPlots: () -> Unit
) {
    if (plots.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            AgroEmptyState(
                icon = Icons.Filled.CalendarMonth,
                title = "Belum Ada Blok Lahan",
                description = "Tambahkan blok lahan jagung terlebih dahulu agar AgroJagung menyusun jadwal pemupukan, penyiangan, dan estimasi panen otomatis.",
                ctaLabel = "Kelola Lahan Hulu",
                onCtaClick = onNavigateToPlots
            )
        }
        return
    }

    var selectedPlotId by remember(plots) { mutableStateOf(plots.first().id) }
    val selectedPlot = plots.firstOrNull { it.id == selectedPlotId } ?: plots.first()
    val schedule = remember(selectedPlot) { PlantingCalendarEngine.buildScheduleForPlot(selectedPlot) }
    val completedCount = schedule.count { it.status == MilestoneStatus.COMPLETED }
    val progress = completedCount.toFloat() / schedule.size.coerceAtLeast(1).toFloat()
    val daysLeft = PlantingCalendarEngine.estimatedDaysToHarvest(selectedPlot)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(plots, key = { it.id }) { p ->
                    FilterChip(
                        selected = p.id == selectedPlot.id,
                        onClick = { selectedPlotId = p.id },
                        label = { Text("${p.name} (${p.daysAfterPlanting} HST)") }
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "${selectedPlot.name} • ${selectedPlot.variety}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${selectedPlot.daysAfterPlanting} HST • Estimasi Panen ${if (daysLeft == 0L) "Sudah Masuk Jendela Panen" else "$daysLeft hari lagi"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Progres Checklist Budidaya",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                        Text(
                            "$completedCount / ${schedule.size} Tahap",
                            style = MonoKpiMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                    )
                }
            }
        }

        items(schedule, key = { "${selectedPlot.id}_${it.milestone.key}" }) { item ->
            val (chipBg, chipFg) = when (item.status) {
                MilestoneStatus.COMPLETED -> ProfitEmerald.copy(alpha = 0.16f) to ProfitEmerald
                MilestoneStatus.DUE_NOW -> CornGoldSecondary.copy(alpha = 0.2f) to CornGoldSecondary
                MilestoneStatus.OVERDUE -> ExpenseTerracotta.copy(alpha = 0.16f) to ExpenseTerracotta
                MilestoneStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = item.status == MilestoneStatus.COMPLETED,
                        onCheckedChange = { onToggleMilestone(selectedPlot, item.milestone.key) }
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.milestone.hstStart}-${item.milestone.hstEnd} HST • ${item.milestone.categoryLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AgroStatusChip(
                                label = if (item.status == MilestoneStatus.UPCOMING) {
                                    "H-${item.daysUntilStart}"
                                } else {
                                    item.status.label
                                },
                                containerColor = chipBg,
                                contentColor = chipFg
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(item.milestone.title, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.milestone.actionDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PlotProfitabilityTabContent(
    profitabilityList: List<PlotProfitability>,
    onNavigateToPlots: () -> Unit
) {
    if (profitabilityList.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            AgroEmptyState(
                icon = Icons.Filled.Insights,
                title = "Belum Ada Analisis Lahan",
                description = "Tambahkan blok lahan, catatan panen, dan kaitkan transaksi biaya pupuk/benih ke blok lahan untuk melihat HPP/kg dan ROI secara otomatis.",
                ctaLabel = "Kelola Blok Lahan",
                onCtaClick = onNavigateToPlots
            )
        }
        return
    }

    val totalProfitAll = profitabilityList.sumOf { it.netProfit }
    val avgYield = profitabilityList.map { it.yieldTonPerHa }.filter { it > 0.0 }.average().takeIf { !it.isNaN() } ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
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
                        Text("Akumulasi Laba Lahan", style = MaterialTheme.typography.labelSmall)
                        Text(
                            formatRupiah(totalProfitAll),
                            style = MonoKpiLarge,
                            color = if (totalProfitAll >= 0) ProfitEmerald else ExpenseTerracotta
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Rata Yield Aktual", style = MaterialTheme.typography.labelSmall)
                        Text("${formatDecimal(avgYield, 2)} ton/ha", style = MonoKpiLarge)
                    }
                }
            }
        }

        items(profitabilityList, key = { it.plot.id }) { item ->
            val roiColor = when {
                item.roiPercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
                item.roiPercent >= 0.0 -> ProfitEmerald
                else -> ExpenseTerracotta
            }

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
                            Text(item.plot.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.plot.variety} • ${formatDecimal(item.plot.areaHectares, 2)} ha • ${item.plot.locationName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AgroStatusChip(
                            label = item.roiPercent?.let { "ROI ${formatDecimal(it, 0)}%" } ?: "Belum ada biaya",
                            containerColor = roiColor.copy(alpha = 0.14f),
                            contentColor = roiColor
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Produktivitas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${formatDecimal(item.yieldTonPerHa, 2)} t/ha", style = MonoKpiMedium)
                            Text("Panen: ${formatWeight(item.totalHarvestKg)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("HPP / kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (item.hppPerKg > 0L) formatRupiah(item.hppPerKg) else "-",
                                style = MonoKpiMedium,
                                color = WarningAmber
                            )
                            Text("Biaya produksi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Laba Bersih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatRupiah(item.netProfit),
                                style = MonoKpiMedium,
                                color = if (item.netProfit >= 0) ProfitEmerald else ExpenseTerracotta
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Pendapatan: ${formatRupiah(item.totalRevenue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ProfitEmerald
                        )
                        Text(
                            "Biaya Terkait: ${formatRupiah(item.totalCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseTerracotta
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
