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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgronomyCalculatorEngine
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.MonoKpiLarge
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.util.formatDecimal
import com.example.util.formatRupiah
import com.example.util.formatWeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgroCalculatorScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeCalc by remember { mutableIntStateOf(0) } // 0 = Susut Kadar Air, 1 = Dosis Pupuk & Benih

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalkulator Agronomi") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("calc_back_button")) {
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
                    selected = activeCalc == 0,
                    onClick = { activeCalc = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("calc_tab_moisture")
                ) {
                    Text("Susut Kadar Air")
                }
                SegmentedButton(
                    selected = activeCalc == 1,
                    onClick = { activeCalc = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("calc_tab_fertilizer")
                ) {
                    Text("Dosis Pupuk & Benih")
                }
            }

            if (activeCalc == 0) {
                MoistureShrinkageCalculator()
            } else {
                FertilizerDosageCalculator()
            }
        }
    }
}

@Composable
private fun MoistureShrinkageCalculator() {
    var wetWeightText by remember { mutableStateOf("5000") }
    var initialMoistureText by remember { mutableStateOf("26") }
    var targetMoistureText by remember { mutableStateOf("15") }
    var dryPriceText by remember { mutableStateOf("5750") }

    val wetWeight = wetWeightText.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val initM = initialMoistureText.replace(",", ".").toDoubleOrNull()?.coerceIn(5.0, 50.0) ?: 26.0
    val targetM = targetMoistureText.replace(",", ".").toDoubleOrNull()?.coerceIn(5.0, 45.0) ?: 15.0
    val dryPrice = dryPriceText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

    val calc = AgronomyCalculatorEngine.calculateMoistureShrinkage(
        wetWeightKg = wetWeight,
        initialMoisturePct = initM,
        targetMoisturePct = targetM,
        dryPricePerKg = dryPrice
    )
    val dryWeight = calc.dryWeightKg
    val waterLossKg = calc.waterLossKg
    val shrinkPct = calc.shrinkPercent
    val estimatedRevenue = calc.estimatedRevenue

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Estimasi Bobot Pipilan Kering (KA ${formatDecimal(targetM, 0)}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatWeight(dryWeight),
                        style = MonoKpiLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Susut Air", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f))
                            Text("${formatWeight(waterLossKg)} (${formatDecimal(shrinkPct, 1)}%)", style = MonoKpiMedium, color = MaterialTheme.colorScheme.onPrimary)
                        }
                        Column {
                            Text("Estimasi Nilai Jual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f))
                            Text(formatRupiah(estimatedRevenue), style = MonoKpiMedium, color = MaterialTheme.colorScheme.secondaryContainer)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Parameter Pengeringan Pipilan", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = wetWeightText,
                        onValueChange = { wetWeightText = it },
                        label = { Text("Bobot Pipilan Basah (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = initialMoistureText,
                            onValueChange = { initialMoistureText = it },
                            label = { Text("KA Awal (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetMoistureText,
                            onValueChange = { targetMoistureText = it },
                            label = { Text("KA Target (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = dryPriceText,
                        onValueChange = { dryPriceText = it },
                        label = { Text("Harga Pipilan Kering di Pengepul (Rp/kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Rumus standar SNI pengeringan biji-bijian: Bobot Kering = Bobot Basah × (100 - KA Awal) ÷ (100 - KA Target).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FertilizerDosageCalculator() {
    var areaText by remember { mutableStateOf("1.0") }
    val area = areaText.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: 0.0

    val dosage = AgronomyCalculatorEngine.calculateFertilizerDosage(area)
    val seedKg = dosage.seedKg
    val ureaKg = dosage.ureaKg
    val npkKg = dosage.npkKg
    val organicKg = dosage.organicKg
    val estimatedYieldKg = dosage.estimatedYieldKg

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Luas Lahan Tanam", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = areaText,
                        onValueChange = { areaText = it },
                        label = { Text("Luas Lahan (Hektare)") },
                        placeholder = { Text("1.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Acuan standar budidaya jagung hibrida (jarak tanam 70 × 20 cm, populasi ±71.000 tanaman/ha).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Kebutuhan Sarana Produksi", style = MaterialTheme.typography.titleMedium)
                    DosageRow("Benih Jagung Hibrida", "${formatDecimal(seedKg, 1)} kg", "±18 kg / ha", CornGoldSecondary)
                    DosageRow("Pupuk Urea (N)", "${formatDecimal(ureaKg, 0)} kg (${formatDecimal(ureaKg / 50.0, 1)} sak)", "Tahap 1 (10 HST) & Tahap 2 (30 HST)", ProfitEmerald)
                    DosageRow("Pupuk NPK Phonska", "${formatDecimal(npkKg, 0)} kg (${formatDecimal(npkKg / 50.0, 1)} sak)", "Pupuk dasar 7-10 HST & susulan", ProfitEmerald)
                    DosageRow("Pupuk Organik / Kompos", formatWeight(organicKg), "Olah lahan sebelum tanam", MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Potensi Hasil Pipilan Kering", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(formatWeight(estimatedYieldKg), style = MonoKpiMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DosageRow(
    title: String,
    amount: String,
    note: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(amount, style = MonoKpiMedium, color = accent)
    }
}
