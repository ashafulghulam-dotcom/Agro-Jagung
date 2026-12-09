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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CornPlot
import com.example.data.model.FinanceTransaction
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroErrorBanner
import com.example.ui.components.AgroLoadingState
import com.example.ui.components.AgroSearchField
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.ConfirmDeleteDialog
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
    plots: List<CornPlot>,
    isLoadingFinance: Boolean,
    isLoadingInventory: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onAddTransaction: (String, TransactionType, TransactionCategory, Long, Long, String, String) -> Unit,
    onUpdateTransaction: (String, String, TransactionType, TransactionCategory, Long, Long, String, String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddInventoryItem: (String, InventoryCategory, Double, String, Double, Long, String, Boolean, String) -> Unit,
    onUpdateInventoryItem: (String, String, InventoryCategory, Double, String, Double, Long, String) -> Unit,
    onAdjustInventory: (InventoryItem, Double, Boolean, String) -> Unit,
    onDeleteInventoryItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Keuangan Bulanan, 1 = Inventaris Pupuk
    var showAddTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var deletingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showAddInvDialog by remember { mutableStateOf(false) }
    var editingInv by remember { mutableStateOf<InventoryItem?>(null) }
    var bulkAdjustingInv by remember { mutableStateOf<InventoryItem?>(null) }
    var deletingInv by remember { mutableStateOf<InventoryItem?>(null) }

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
                isLoading = isLoadingFinance,
                errorMessage = errorMessage,
                onRetry = onRetry,
                onShiftMonth = onShiftMonth,
                onAddClick = { showAddTxDialog = true },
                onEditClick = { editingTx = it },
                onDeleteClick = { deletingTx = it }
            )
        } else {
            InventoryContent(
                inventory = inventory,
                isLoading = isLoadingInventory,
                errorMessage = errorMessage,
                onRetry = onRetry,
                onAddClick = { showAddInvDialog = true },
                onQuickAdjustStock = { item, delta -> onAdjustInventory(item, delta, false, "") },
                onOpenBulkAdjust = { bulkAdjustingInv = it },
                onEditClick = { editingInv = it },
                onDeleteClick = { deletingInv = it }
            )
        }
    }

    if (showAddTxDialog) {
        AddOrEditTransactionDialog(
            plots = plots,
            onDismiss = { showAddTxDialog = false },
            onSave = { title, type, cat, amount, dateMs, plotName, notes ->
                onAddTransaction(title, type, cat, amount, dateMs, plotName, notes)
                showAddTxDialog = false
            }
        )
    }

    editingTx?.let { target ->
        AddOrEditTransactionDialog(
            initialTx = target,
            plots = plots,
            onDismiss = { editingTx = null },
            onSave = { title, type, cat, amount, dateMs, plotName, notes ->
                onUpdateTransaction(target.id, title, type, cat, amount, dateMs, plotName, notes)
                editingTx = null
            }
        )
    }

    if (showAddInvDialog) {
        AddOrEditInventoryDialog(
            plots = plots,
            onDismiss = { showAddInvDialog = false },
            onSave = { name, cat, qty, unit, minStock, unitPrice, notes, recordExpense, plotName ->
                onAddInventoryItem(name, cat, qty, unit, minStock, unitPrice, notes, recordExpense, plotName)
                showAddInvDialog = false
            }
        )
    }

    editingInv?.let { target ->
        AddOrEditInventoryDialog(
            initialItem = target,
            plots = plots,
            onDismiss = { editingInv = null },
            onSave = { name, cat, qty, unit, minStock, unitPrice, notes, _, _ ->
                onUpdateInventoryItem(target.id, name, cat, qty, unit, minStock, unitPrice, notes)
                editingInv = null
            }
        )
    }

    bulkAdjustingInv?.let { target ->
        BulkStockAdjustDialog(
            item = target,
            plots = plots,
            onDismiss = { bulkAdjustingInv = null },
            onConfirm = { delta, recordExpense, plotName ->
                onAdjustInventory(target, delta, recordExpense, plotName)
                bulkAdjustingInv = null
            }
        )
    }

    deletingTx?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Transaksi?",
            message = "Transaksi \"${target.title}\" sebesar ${formatRupiah(target.amount)} akan dihapus permanen dari laporan keuangan.",
            onConfirm = {
                onDeleteTransaction(target.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }

    deletingInv?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Item Inventaris?",
            message = "${target.name} (${formatDecimal(target.quantity, 1)} ${target.unit}) akan dihapus permanen dari gudang.",
            onConfirm = {
                onDeleteInventoryItem(target.id)
                deletingInv = null
            },
            onDismiss = { deletingInv = null }
        )
    }
}

@Composable
private fun MonthlyFinanceContent(
    selectedMonthKey: String,
    monthlySummary: MonthlySummary,
    allTransactions: List<FinanceTransaction>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (FinanceTransaction) -> Unit,
    onDeleteClick: (FinanceTransaction) -> Unit
) {
    var txSearch by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }

    val filteredTx = remember(monthlySummary.transactions, txSearch, typeFilter) {
        val q = txSearch.trim().lowercase()
        monthlySummary.transactions.filter { tx ->
            val matchType = typeFilter == null || tx.type == typeFilter!!.name
            val matchQ = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.plotName.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q)
            matchType && matchQ
        }
    }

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
        if (errorMessage != null) {
            item { AgroErrorBanner(message = errorMessage, onRetry = onRetry) }
        }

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

        if (monthlySummary.transactions.isNotEmpty()) {
            item {
                AgroSearchField(
                    query = txSearch,
                    onQueryChange = { txSearch = it },
                    placeholder = "Cari transaksi atau blok lahan...",
                    testTagName = "search_transactions_field"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = typeFilter == null,
                        onClick = { typeFilter = null },
                        label = { Text("Semua (${monthlySummary.transactions.size})") }
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = t },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }

        if (isLoading && allTransactions.isEmpty()) {
            item { AgroLoadingState("Memuat buku kas bulanan...") }
        } else if (monthlySummary.transactions.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Belum Ada Transaksi Bulan Ini",
                    description = "Catat pembelian pupuk, benih, upah tenaga kerja, atau pemasukan hasil penjualan panen untuk melihat laporan laba rugi dan HPP per lahan.",
                    ctaLabel = "Catat Transaksi",
                    onCtaClick = onAddClick
                )
            }
        } else if (filteredTx.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Transaksi Tidak Ditemukan",
                    description = "Coba ubah kata kunci pencarian atau filter pemasukan/pengeluaran.",
                    ctaLabel = "Reset Filter",
                    onCtaClick = {
                        txSearch = ""
                        typeFilter = null
                    }
                )
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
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
                                buildString {
                                    append("${cat.label} • ${formatShortDate(tx.transactionDateMillis)}")
                                    if (tx.plotName.isNotBlank()) append(" • ${tx.plotName}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${if (isIncome) "+" else "-"}${formatRupiah(tx.amount)}",
                                style = MonoKpiMedium,
                                color = if (isIncome) ProfitEmerald else ExpenseTerracotta
                            )
                            Row {
                                IconButton(
                                    onClick = { onEditClick(tx) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit transaksi",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteClick(tx) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus transaksi",
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
private fun InventoryContent(
    inventory: List<InventoryItem>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onAddClick: () -> Unit,
    onQuickAdjustStock: (InventoryItem, Double) -> Unit,
    onOpenBulkAdjust: (InventoryItem) -> Unit,
    onEditClick: (InventoryItem) -> Unit,
    onDeleteClick: (InventoryItem) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<InventoryCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(inventory, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        inventory.filter { item ->
            val matchCat = selectedFilter == null || item.category == selectedFilter!!.name
            val matchQ = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.notes.lowercase().contains(q)
            matchCat && matchQ
        }
    }
    val lowStockItems = inventory.filter { it.quantity <= it.minStockThreshold }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMessage != null) {
            item { AgroErrorBanner(message = errorMessage, onRetry = onRetry) }
        }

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
            SectionHeader(
                title = "Gudang Pupuk & Saprodi",
                subtitle = "Pantau stok Urea, NPK, benih & mutasi lapangan",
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

        if (inventory.isNotEmpty()) {
            item {
                AgroSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari pupuk, benih, atau pestisida...",
                    testTagName = "search_inventory_field"
                )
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
        }

        if (isLoading && inventory.isEmpty()) {
            item { AgroLoadingState("Memuat inventaris gudang pupuk...") }
        } else if (inventory.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = "Inventaris Masih Kosong",
                    description = "Catat persediaan pupuk Urea, NPK Phonska, benih hibrida, dan pestisida agar notifikasi pintar memperingatkan saat stok menipis.",
                    ctaLabel = "Tambah Pupuk / Saprodi",
                    onCtaClick = onAddClick
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                AgroEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = "Barang Tidak Ditemukan",
                    description = "Coba ubah kategori atau kata kunci pencarian inventaris Anda.",
                    ctaLabel = "Reset Filter",
                    onCtaClick = {
                        searchQuery = ""
                        selectedFilter = null
                    }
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(onClick = { onQuickAdjustStock(item, -5.0) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Kurangi 5 ${item.unit}")
                                }
                                FilledTonalButton(
                                    onClick = { onOpenBulkAdjust(item) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mutasi")
                                }
                                FilledTonalIconButton(onClick = { onQuickAdjustStock(item, 5.0) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Tambah 5 ${item.unit}")
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditClick(item) }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit inventaris",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteClick(item) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus inventaris",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
