package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketPricePoint
import com.example.ui.theme.CornGoldSecondary
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.ForestLeafPrimary
import com.example.ui.theme.MonoKpiSmall
import com.example.ui.theme.ProfitEmerald
import com.example.util.formatRupiah
import com.example.util.formatRupiahCompact
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CommodityPriceTrendChart(
    points: List<MarketPricePoint>,
    modifier: Modifier = Modifier
) {
    val dryColor = CornGoldSecondary
    val wetColor = ForestLeafPrimary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        color = surfaceBg,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grafik Tren Harga Komoditas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChartLegendDot(color = dryColor, label = "Kering 15%")
                    ChartLegendDot(color = wetColor, label = "Basah 25%")
                }
            }

            Spacer(Modifier.height(10.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada data tren harga. Catat harga pasar harian untuk melihat grafik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            } else {
                val recent = remember(points) { points.takeLast(8) }
                var selectedIdx by remember(recent) { mutableIntStateOf(recent.lastIndex) }
                val safeIdx = selectedIdx.coerceIn(0, recent.lastIndex)
                val selectedPoint = recent[safeIdx]
                val prevPoint = if (safeIdx > 0) recent[safeIdx - 1] else null
                val dailyDelta = if (prevPoint != null) {
                    selectedPoint.dryKernelPrice - prevPoint.dryKernelPrice
                } else null

                val allValues = recent.flatMap { listOf(it.dryKernelPrice, it.wetKernelPrice) }
                val rawMin = allValues.minOrNull() ?: 0L
                val rawMax = allValues.maxOrNull() ?: 1000L
                val minVal = max(0L, rawMin - 300L)
                val maxVal = max(minVal + 500L, rawMax + 300L)
                val range = (maxVal - minVal).toFloat().coerceAtLeast(1f)

                // Interactive Tooltip Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPoint.dateLabel} • ${selectedPoint.marketSource}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Kering ${formatRupiah(selectedPoint.dryKernelPrice)} • Basah ${formatRupiah(selectedPoint.wetKernelPrice)}",
                                style = MonoKpiSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (dailyDelta != null) {
                            val deltaColor = if (dailyDelta >= 0) ProfitEmerald else ExpenseTerracotta
                            val sign = if (dailyDelta > 0) "+" else if (dailyDelta < 0) "-" else ""
                            AgroStatusChip(
                                label = "$sign${formatRupiah(abs(dailyDelta))}",
                                containerColor = deltaColor.copy(alpha = 0.14f),
                                contentColor = deltaColor
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tertinggi: ${formatRupiah(rawMax)}/kg",
                        style = MonoKpiSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Ketuk titik grafik untuk detail",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(6.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .pointerInput(recent) {
                            detectTapGestures { offset ->
                                if (recent.size <= 1) {
                                    selectedIdx = 0
                                } else {
                                    val padH = 14.dp.toPx()
                                    val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
                                    val normalizedX = ((offset.x - padH) / chartW).coerceIn(0f, 1f)
                                    selectedIdx = (normalizedX * (recent.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, recent.lastIndex)
                                }
                            }
                        }
                ) {
                    val padH = 14.dp.toPx()
                    val padTop = 12.dp.toPx()
                    val padBottom = 14.dp.toPx()
                    val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    // Horizontal dashed gridlines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    for (i in 0..3) {
                        val y = padTop + (chartH / 3f) * i
                        drawLine(
                            color = gridColor.copy(alpha = 0.65f),
                            start = Offset(padH, y),
                            end = Offset(size.width - padH, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    fun xFor(index: Int): Float {
                        if (recent.size == 1) return padH + chartW / 2f
                        return padH + (chartW / (recent.size - 1)) * index
                    }

                    fun yFor(price: Long): Float {
                        val normalized = ((price - minVal).toFloat() / range).coerceIn(0f, 1f)
                        return padTop + chartH * (1f - normalized)
                    }

                    // Active vertical guide line for selected point
                    val activeX = xFor(safeIdx)
                    drawLine(
                        color = dryColor.copy(alpha = 0.55f),
                        start = Offset(activeX, padTop),
                        end = Offset(activeX, padTop + chartH),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    // Area gradient under dry kernel line
                    if (recent.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(xFor(0), padTop + chartH)
                            lineTo(xFor(0), yFor(recent[0].dryKernelPrice))
                            for (i in 1 until recent.size) {
                                lineTo(xFor(i), yFor(recent[i].dryKernelPrice))
                            }
                            lineTo(xFor(recent.lastIndex), padTop + chartH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    dryColor.copy(alpha = 0.24f),
                                    dryColor.copy(alpha = 0.01f)
                                ),
                                startY = padTop,
                                endY = padTop + chartH
                            )
                        )
                    }

                    // Wet Kernel Line
                    if (recent.size >= 2) {
                        val wetPath = Path().apply {
                            moveTo(xFor(0), yFor(recent[0].wetKernelPrice))
                            for (i in 1 until recent.size) {
                                lineTo(xFor(i), yFor(recent[i].wetKernelPrice))
                            }
                        }
                        drawPath(
                            path = wetPath,
                            color = wetColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Dry Kernel Line
                    if (recent.size >= 2) {
                        val dryPath = Path().apply {
                            moveTo(xFor(0), yFor(recent[0].dryKernelPrice))
                            for (i in 1 until recent.size) {
                                lineTo(xFor(i), yFor(recent[i].dryKernelPrice))
                            }
                        }
                        drawPath(
                            path = dryPath,
                            color = dryColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Data point nodes with active selection halo
                    recent.forEachIndexed { idx, pt ->
                        val x = xFor(idx)
                        val yDry = yFor(pt.dryKernelPrice)
                        val yWet = yFor(pt.wetKernelPrice)
                        val isSelected = idx == safeIdx

                        if (isSelected) {
                            drawCircle(color = dryColor.copy(alpha = 0.22f), radius = 11.dp.toPx(), center = Offset(x, yDry))
                        }

                        drawCircle(color = surfaceBg, radius = 5.dp.toPx(), center = Offset(x, yWet))
                        drawCircle(color = wetColor, radius = if (isSelected) 4.5.dp.toPx() else 3.5.dp.toPx(), center = Offset(x, yWet))

                        drawCircle(color = surfaceBg, radius = if (isSelected) 7.dp.toPx() else 6.dp.toPx(), center = Offset(x, yDry))
                        drawCircle(color = dryColor, radius = if (isSelected) 5.2.dp.toPx() else 4.2.dp.toPx(), center = Offset(x, yDry))
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    recent.forEachIndexed { idx, pt ->
                        Text(
                            text = pt.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == safeIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

data class MonthlyBarEntry(
    val label: String,
    val income: Long,
    val expense: Long
)

@Composable
fun MonthlyFinanceBarChart(
    entries: List<MonthlyBarEntry>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Arus Kas Bulanan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChartLegendDot(color = ProfitEmerald, label = "Masuk")
                    ChartLegendDot(color = ExpenseTerracotta, label = "Keluar")
                }
            }

            Spacer(Modifier.height(12.dp))

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Catat pemasukan & pengeluaran untuk melihat perbandingan grafik bulanan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            } else {
                val display = entries.takeLast(5)
                val maxVal = display.maxOfOrNull { max(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L

                Text(
                    text = "Puncak: ${formatRupiahCompact(maxVal)}",
                    style = MonoKpiSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val slotWidth = size.width / display.size
                    val barWidth = min(22.dp.toPx(), slotWidth * 0.28f)
                    val gap = 4.dp.toPx()
                    val chartH = size.height - 8.dp.toPx()

                    drawLine(
                        color = gridColor,
                        start = Offset(0f, chartH),
                        end = Offset(size.width, chartH),
                        strokeWidth = 1.dp.toPx()
                    )

                    display.forEachIndexed { idx, item ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val incH = (item.income.toFloat() / maxVal.toFloat()) * (chartH - 12.dp.toPx())
                        val expH = (item.expense.toFloat() / maxVal.toFloat()) * (chartH - 12.dp.toPx())

                        if (incH > 0f) {
                            drawRoundRect(
                                color = ProfitEmerald,
                                topLeft = Offset(centerX - barWidth - gap / 2f, chartH - incH),
                                size = Size(barWidth, incH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        if (expH > 0f) {
                            drawRoundRect(
                                color = ExpenseTerracotta,
                                topLeft = Offset(centerX + gap / 2f, chartH - expH),
                                size = Size(barWidth, expH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    display.forEach { item ->
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
