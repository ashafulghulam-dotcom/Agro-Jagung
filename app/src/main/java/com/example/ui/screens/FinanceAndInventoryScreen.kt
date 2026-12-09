package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FinanceTransaction
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.MonthlyBarEntry
import com.example.ui.components.MonthlyFinanceBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.MonoKpiLarge
import com.example.ui.theme.MonoKpiMedium
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.formatDecimal
import com.example.util.formatMonthKeyIndonesian
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import com.example.viewmodel.MonthlySummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceAndInventoryScreen(
    selectedMonthKey: String,
    monthlySummary: MonthlySummary,
    allTransactions: List<FinanceTransaction>,
    inventory: List<InventoryItem>,
    onShiftMonth: (Int) -> Unit,
    onAddTransaction: (String, TransactionType, TransactionCategory, Long, String, String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddInventoryItem: (String, InventoryCategory, Double, String, Double, Long, String) -> Unit,
    onAdjustInventory: (InventoryItem, Double) -> Unit,
    onDeleteInventoryItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Keuangan Bulanan, 1 = Inventaris Pupuk
    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddInvDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("subtab_finance")
            ) {
                Text("Keuangan Bulanan")
            }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("subtab_inventory")
            ) {
                Text("Inventaris Pupuk (${inventory.size})")
            }
        }

        if (selectedSubTab == 0) {
            MonthlyFinanceContent(
                selectedMonthKey = selectedMonthKey,
                monthlySummary = monthlySummary,
                allTransactions = allTransactions,
                onShiftMonth = onShiftMonth,
                onAddClick = { showAddTxDialog = true },
                onDeleteClick = onDeleteTransaction
            )
        } else {
            InventoryContent(
                inventory = inventory,
                onAddClick = { showAddInvDialog = true },
                onAdjustStock = onAdjustInventory,
                onDeleteClick = onDeleteInventoryItem
            )
        }
    }

    if (showAddTxDialog) {
        AddTransactionDialog(
            defaultMonthKey = selectedMonthKey,
            onDismiss = { showAddTxDialog = false },
            onSave = { title, type, cat, amount, monthKey, notes ->
                onAddTransaction(title, type, cat, amount, monthKey, notes)
                showAddTxDialog = false
            }
        )
    }

    if (showAddInvDialog) {
        AddInventoryDialog(
            onDismiss = { showAddInvDialog = false },
            onSave = { name, cat, qty, unit, minStock, unitPrice, notes ->
                onAddInventoryItem(name, cat, qty, unit, minStock, unitPrice, notes)
                showAddInvDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyFinanceContent(
    selectedMonthKey: String,
    monthlySummary: MonthlySummary,
    allTransactions: List<FinanceTransaction>,
    onShiftMonth: (Int) -> Unit,
    onAddClick: () -> Unit,
    onDeleteClick: (String) -> Unit
) {
    val barEntries = remember(allTransactions) {
        allTransactions
            .groupBy { it.monthKey }
            .toSortedMap()
            .map { (mk, list) ->
                val inc = list.filter { it.type == TransactionType.PEMASUKAN.name }.sumOf { it.amount }
                val exp = list.filter { it.type == TransactionType.PENGELUARAN.name }.sumOf { it.amount }
                val shortLabel = formatMonthKeyIndonesian(mk).take(3)
                MonthlyBarEntry(shortLabel, inc, exp)
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month Switcher + Net Profit Hero Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onShiftMonth(-1) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Bulan sebelumnya",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = formatMonthKeyIndonesian(selectedMonthKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Bulan berikutnya",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Laba Bersih Bulanan",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = formatRupiah(monthlySummary.netProfit),
                        style = MonoKpiLarge,
                        color = Color.White
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Pemasukan", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC7F2D4))
                                Text(formatRupiah(monthlySummary.totalIncome), style = MonoKpiMedium, color = Color.White)
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Pengeluaran", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFDAD6))
                                Text(formatRupiah(monthlySummary.totalExpense), style = MonoKpiMedium, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Bar Chart
        item {
            MonthlyFinanceBarChart(entries = barEntries)
        }

        // Expense Breakdown by Category
        if (monthlySummary.expenseByCategory.isNotEmpty()) {
            item {
                val totalExp = monthlySummary.totalExpense.coerceAtLeast(1L)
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
                        Text("Struktur Biaya Usaha Tani", style = MaterialTheme.typography.titleMedium)
                        monthlySummary.expenseByCategory.entries
                            .sortedByDescending { it.value }
                            .forEach { (cat, amt) ->
                                val ratio = (amt.toFloat() / totalExp.toFloat()).coerceIn(0f, 1f)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.label, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${formatRupiah(amt)} (${(ratio * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = ExpenseTerracotta,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                }
                            }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Buku Kas ${formatMonthKeyIndonesian(selectedMonthKey)}",
                action = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_transaction_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Transaksi")
                    }
                }
            )
        }

        if (monthlySummary.transactions.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Belum Ada Transaksi Bulan Ini",
                    description = "Catat pembelian pupuk, benih, upah tenaga kerja, atau pemasukan hasil penjualan panen untuk melihat laporan laba rugi bulanan.",
                    ctaLabel = "Catat Transaksi",
                    onCtaClick = onAddClick
                )
            }
        } else {
            items(monthlySummary.transactions, key = { it.id }) { tx ->
                val isIncome = tx.type == TransactionType.PEMASUKAN.name
                val cat = TransactionCategory.fromRaw(tx.category)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isIncome) ProfitEmerald.copy(alpha = 0.14f)
                                    else ExpenseTerracotta.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                tint = if (isIncome) ProfitEmerald else ExpenseTerracotta,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${cat.label} • ${formatShortDate(tx.transactionDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${if (isIncome) "+" else "-"}${formatRupiah(tx.amount)}",
                            style = MonoKpiMedium,
                            color = if (isIncome) ProfitEmerald else ExpenseTerracotta
                        )
                        IconButton(onClick = { onDeleteClick(tx.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus transaksi", tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun InventoryContent(
    inventory: List<InventoryItem>,
    onAddClick: () -> Unit,
    onAdjustStock: (InventoryItem, Double) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<InventoryCategory?>(null) }
    val filtered = remember(inventory, selectedFilter) {
        if (selectedFilter == null) inventory
        else inventory.filter { it.category == selectedFilter!!.name }
    }
    val lowStockItems = inventory.filter { it.quantity <= it.minStockThreshold }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lowStockItems.isNotEmpty()) {
            item {
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = WarningAmber)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${lowStockItems.size} stok pupuk/saprodi di bawah batas aman (${lowStockItems.joinToString { it.name }}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("Semua (${inventory.size})") }
                    )
                }
                items(InventoryCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedFilter == cat,
                        onClick = { selectedFilter = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Gudang Pupuk & Saprodi",
                subtitle = "Pantau stok Urea, NPK, benih & pemakaian harian",
                action = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_inventory_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stok")
                    }
                }
            )
        }

        if (filtered.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = "Inventaris Masih Kosong",
                    description = "Catat persediaan pupuk Urea, NPK Phonska, benih hibrida, dan pestisida agar notifikasi pintar memperingatkan saat stok menipis.",
                    ctaLabel = "Tambah Pupuk / Saprodi",
                    onCtaClick = onAddClick
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val isLow = item.quantity <= item.minStockThreshold
                val cat = InventoryCategory.fromRaw(item.category)
                val barTarget = (item.minStockThreshold * 2.5).coerceAtLeast(10.0)
                val ratio = (item.quantity / barTarget).toFloat().coerceIn(0f, 1f)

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
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${cat.label} • Harga satuan ${formatRupiah(item.unitPrice)}/${item.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AgroStatusChip(
                                label = if (isLow) "Stok Menipis" else "Stok Aman",
                                containerColor = if (isLow) ExpenseTerracotta.copy(alpha = 0.16f) else ProfitEmerald.copy(alpha = 0.14f),
                                contentColor = if (isLow) ExpenseTerracotta else ProfitEmerald
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${formatDecimal(item.quantity, 1)} ${item.unit}",
                                style = MonoKpiLarge,
                                color = if (isLow) ExpenseTerracotta else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Batas min: ${formatDecimal(item.minStockThreshold, 1)} ${item.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (isLow) ExpenseTerracotta else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(onClick = { onAdjustStock(item, -1.0) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Kurangi 1 ${item.unit}")
                                }
                                Text("Mutasi Cepat", style = MaterialTheme.typography.labelSmall)
                                FilledTonalIconButton(onClick = { onAdjustStock(item, 1.0) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Tambah 1 ${item.unit}")
                                }
                            }
                            IconButton(onClick = { onDeleteClick(item.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus inventaris", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AddTransactionDialog(
    defaultMonthKey: String,
    onDismiss: () -> Unit,
    onSave: (String, TransactionType, TransactionCategory, Long, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.PENGELUARAN) }
    var category by remember { mutableStateOf(TransactionCategory.PUPUK) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Transaksi Keuangan") },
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
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Tercatat pada periode: ${formatMonthKeyIndonesian(defaultMonthKey)}",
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
                    else -> onSave(title, type, category, amt, defaultMonthKey, notes)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun AddInventoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, InventoryCategory, Double, String, Double, Long, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(InventoryCategory.PUPUK) }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var minText by remember { mutableStateOf("25") }
    var priceText by remember { mutableStateOf("3500") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Inventaris Pupuk & Saprodi") },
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
                        label = { Text("Stok Awal") },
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
                    qty == null || qty < 0.0 -> error = "Stok awal tidak valid."
                    unit.isBlank() -> error = "Satuan wajib diisi."
                    else -> onSave(name, category, qty, unit, min, price, notes)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
