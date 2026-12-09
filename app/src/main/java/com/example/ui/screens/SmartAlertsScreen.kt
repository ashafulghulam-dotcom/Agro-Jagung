package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.data.model.AlertCategory
import com.example.data.model.AlertPriority
import com.example.ui.components.AgroEmptyState
import com.example.ui.components.AgroStatusChip
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.AgroReminderScheduler
import com.example.util.SmartNotificationHelper
import com.example.viewmodel.DerivedSmartAlert

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAlertsScreen(
    alerts: List<DerivedSmartAlert>,
    autoReminderEnabled: Boolean,
    onToggleAutoReminder: (Boolean) -> Unit,
    onBack: () -> Unit,
    onAddCustomAlert: (String, String, AlertCategory, AlertPriority) -> Unit,
    onToggleAcknowledge: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onNotifyFeedback: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingAlert by remember { mutableStateOf<DerivedSmartAlert?>(null) }

    fun dispatchTopAlertToSystem() {
        val top = alerts.firstOrNull { !it.acknowledged } ?: alerts.firstOrNull()
        val title = top?.title ?: "AgroJagung: Sistem Notifikasi Pintar Aktif"
        val body = top?.message ?: "Semua kondisi lahan, stok pupuk, dan harga pasar dalam pantauan real-time."
        val sent = SmartNotificationHelper.sendSmartAlertNotification(
            context = context,
            notificationId = (System.currentTimeMillis() % 10000).toInt(),
            title = title,
            body = body
        )
        if (sent) {
            onNotifyFeedback("Notifikasi pintar dikirim ke bilah status HP.")
        } else {
            onNotifyFeedback("Izin notifikasi belum aktif.")
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            dispatchTopAlertToSystem()
        } else {
            onNotifyFeedback("Izin notifikasi ditolak. Pengingat tetap tampil di dalam aplikasi.")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sistem Notifikasi Pintar") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("alerts_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("add_alert_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Buat pengingat baru")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Automatic Background Scheduler Card (WorkManager)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pengingat Otomatis Latar Belakang", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Memeriksa cuaca ekstrem, stok pupuk menipis, & jadwal kalender HST setiap 12 jam secara otomatis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoReminderEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleAutoReminder(enabled)
                                    if (enabled) {
                                        AgroReminderScheduler.schedulePeriodicReminders(context)
                                        onNotifyFeedback("Pengingat otomatis latar belakang diaktifkan (tiap 12 jam).")
                                    } else {
                                        AgroReminderScheduler.cancelPeriodicReminders(context)
                                        onNotifyFeedback("Pengingat otomatis latar belakang dinonaktifkan.")
                                    }
                                },
                                modifier = Modifier.testTag("auto_reminder_switch")
                            )
                        }

                        if (autoReminderEnabled) {
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !SmartNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        AgroReminderScheduler.triggerImmediateBackgroundCheck(context)
                                        onNotifyFeedback("Pemeriksaan latar belakang dijadwalkan sekarang.")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Jalankan Pemeriksaan Latar Belakang Sekarang")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !SmartNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                dispatchTopAlertToSystem()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_system_notification_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kirim Notifikasi HP")
                    }
                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pengingat")
                    }
                }
            }

            if (alerts.isEmpty()) {
                item {
                    AgroEmptyState(
                        icon = Icons.Filled.NotificationsNone,
                        title = "Semua Kondisi Terkendali",
                        description = "Belum ada peringatan darurat. Anda juga dapat menambahkan jadwal pengingat pemupukan atau penjemputan pengepul secara manual.",
                        ctaLabel = "Buat Pengingat Manual",
                        onCtaClick = { showCreateDialog = true }
                    )
                }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    val (bg, fg) = when (alert.priority) {
                        AlertPriority.TINGGI -> ExpenseTerracotta.copy(alpha = 0.14f) to ExpenseTerracotta
                        AlertPriority.SEDANG -> WarningAmber.copy(alpha = 0.16f) to WarningAmber
                        AlertPriority.RENDAH -> ProfitEmerald.copy(alpha = 0.14f) to ProfitEmerald
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AgroStatusChip(
                                        label = alert.category.label,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                    AgroStatusChip(
                                        label = if (alert.isAutomatic) "Otomatis" else "Manual",
                                        containerColor = bg,
                                        contentColor = fg
                                    )
                                }
                                if (!alert.isAutomatic) {
                                    Row {
                                        IconButton(onClick = { onToggleAcknowledge(alert.id, alert.acknowledged) }) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Tandai selesai",
                                                tint = if (alert.acknowledged) ProfitEmerald else MaterialTheme.colorScheme.outline
                                            )
                                        }
                                        IconButton(onClick = { deletingAlert = alert }) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Hapus pengingat",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(alert.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                alert.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAlertDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, message, category, priority ->
                onAddCustomAlert(title, message, category, priority)
                showCreateDialog = false
            }
        )
    }

    deletingAlert?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Pengingat?",
            message = "Pengingat \"${target.title}\" akan dihapus permanen.",
            onConfirm = {
                onDeleteAlert(target.id)
                deletingAlert = null
            },
            onDismiss = { deletingAlert = null }
        )
    }
}

@Composable
private fun CreateAlertDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, AlertCategory, AlertPriority) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AlertCategory.PUPUK) }
    var priority by remember { mutableStateOf(AlertPriority.SEDANG) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Pengingat Pintar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Pengingat") },
                    placeholder = { Text("Pemupukan Susulan Urea Blok Utara") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Detail Tindakan") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AlertCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AlertPriority.entries) { prio ->
                        FilterChip(
                            selected = priority == prio,
                            onClick = { priority = prio },
                            label = { Text(prio.label) }
                        )
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.isBlank() -> error = "Judul wajib diisi."
                    message.isBlank() -> error = "Detail tindakan wajib diisi."
                    else -> onSave(title, message, category, priority)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
