package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AgronomyCareTip
import com.example.data.model.AlertPriority
import com.example.data.model.CornRegion
import com.example.data.model.GrowthStage
import com.example.data.model.IndonesianCornRegions
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.MonoKpiLarge
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.RainSkyBlue
import com.example.ui.theme.WarningAmber
import com.example.util.formatDecimal
import com.example.util.formatTimeHHmm
import com.example.viewmodel.WeatherUiState
import com.google.android.gms.location.LocationServices

@SuppressLint("MissingPermission")
@Composable
fun WeatherAndCareScreen(
    weatherState: WeatherUiState,
    selectedStage: GrowthStage,
    recommendations: List<AgronomyCareTip>,
    onSelectRegion: (CornRegion) -> Unit,
    onRefreshCurrentRegion: () -> Unit,
    onUseGpsCoordinates: (Double, Double) -> Unit,
    onSelectStage: (GrowthStage) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun fetchLastLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onUseGpsCoordinates(loc.latitude, loc.longitude)
                } else {
                    onShowMessage("Lokasi GPS belum terbaca. Pilih wilayah sentra jagung di bawah.")
                }
            }
            .addOnFailureListener {
                onShowMessage("Gagal mengakses GPS perangkat.")
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchLastLocation()
        } else {
            onShowMessage("Izin lokasi ditolak. Anda tetap dapat memilih sentra jagung secara manual.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Weather & Crop Care Hero Card
        item {
            val snap = weatherState.snapshot
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_crop_care_banner_1796818764631),
                        contentDescription = stringResource(R.string.cd_crop_care_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x990A2E1B),
                                        Color(0xDD0B2418)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snap?.regionName ?: "${weatherState.selectedRegion.name}, ${weatherState.selectedRegion.province}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                if (snap != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (snap.fromOfflineCache) {
                                            Icon(
                                                Icons.Filled.CloudOff,
                                                contentDescription = null,
                                                tint = Color(0xFFFFE5A8),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (snap.fromOfflineCache) {
                                                "Cache Offline • ${formatTimeHHmm(snap.fetchedAtMillis)}"
                                            } else {
                                                "Open-Meteo Live • ${formatTimeHHmm(snap.fetchedAtMillis)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFFE5A8)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = onRefreshCurrentRegion) {
                                if (weatherState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh_weather),
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        if (snap != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "${formatDecimal(snap.temperatureC, 1)}°C",
                                        style = MonoKpiLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = snap.conditionLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFC7F2D4)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    WeatherMiniStat(Icons.Filled.WaterDrop, "${snap.humidityPercent}%", "Lembap")
                                    WeatherMiniStat(Icons.Filled.WbSunny, "${formatDecimal(snap.precipitationMm)}mm", "Hujan")
                                    WeatherMiniStat(Icons.Filled.Air, "${formatDecimal(snap.windSpeedKmh, 0)}km/j", "Angin")
                                }
                            }
                        } else if (weatherState.errorMessage != null) {
                            Text(
                                text = weatherState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFDAD6)
                            )
                        }
                    }
                }
            }
        }

        // Region Selector & GPS Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sentra Jagung Indonesia", style = MaterialTheme.typography.titleMedium)
                FilledTonalButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            fetchLastLocation()
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("weather_gps_button")
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lokasi GPS")
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IndonesianCornRegions, key = { it.id }) { region ->
                    FilterChip(
                        selected = weatherState.selectedRegion.id == region.id,
                        onClick = { onSelectRegion(region) },
                        label = { Text(region.name) }
                    )
                }
            }
        }

        // 5-Day Forecast Strip
        val forecasts = weatherState.snapshot?.forecasts.orEmpty()
        if (forecasts.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Prakiraan 5 Hari",
                    subtitle = "Perencanaan jadwal pemupukan, semprot & jemur pipilan"
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(forecasts) { day ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.width(122.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(day.dateLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(day.conditionLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Text(
                                    "${formatDecimal(day.tempMaxC, 0)}° / ${formatDecimal(day.tempMinC, 0)}°",
                                    style = MonoKpiMedium
                                )
                                Text(
                                    "Hujan ${formatDecimal(day.rainMm, 1)} mm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (day.rainMm >= 10.0) RainSkyBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Growth Stage Selector for Agronomic Care Guide
        item {
            SectionHeader(
                title = "Panduan Perawatan Berbasis Cuaca",
                subtitle = "Pilih fase tanaman jagung Anda untuk rekomendasi agronomi presisi"
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GrowthStage.entries) { stage ->
                    FilterChip(
                        selected = selectedStage == stage,
                        onClick = { onSelectStage(stage) },
                        label = { Text("${stage.label} (${stage.hstRange})") }
                    )
                }
            }
        }

        // Dynamic Agronomic Care Cards
        items(recommendations, key = { it.id }) { tip ->
            val (badgeBg, badgeFg) = when (tip.severity) {
                AlertPriority.TINGGI -> ExpenseTerracotta.copy(alpha = 0.14f) to ExpenseTerracotta
                AlertPriority.SEDANG -> WarningAmber.copy(alpha = 0.16f) to WarningAmber
                AlertPriority.RENDAH -> ProfitEmerald.copy(alpha = 0.14f) to ProfitEmerald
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tip.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        AgroStatusChip(
                            label = tip.severity.label,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tip.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tip.actionSteps,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Dasar cuaca/agronomi: ${tip.rationale}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeatherMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = Color(0xFFFFE5A8), modifier = Modifier.size(16.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
    }
}
