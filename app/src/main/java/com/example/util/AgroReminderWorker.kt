package com.example.util

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.remote.WeatherRepository
import java.util.concurrent.TimeUnit

class AgroReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        val digest = prefs.loadReminderDigest()
        val weatherRepo = WeatherRepository(applicationContext)
        val region = weatherRepo.getSavedRegion()

        // Try refreshing live weather silently; fall back to cached weather offline
        val weatherSnapshot = weatherRepo.fetchWeather(
            regionName = "${region.name}, ${region.province}",
            latitude = region.latitude,
            longitude = region.longitude,
            regionId = region.id
        ).getOrNull() ?: weatherRepo.loadCachedWeather()

        val highlights = mutableListOf<String>()
        if (weatherSnapshot != null && (weatherSnapshot.precipitationMm >= 5.0 || weatherSnapshot.windSpeedKmh >= 18.0)) {
            highlights.add("Cuaca ${weatherSnapshot.regionName}: ${weatherSnapshot.conditionLabel} (tunda semprot)")
        }
        if (digest.lowStockCount > 0) {
            highlights.add("${digest.lowStockCount} stok pupuk menipis")
        }
        if (digest.readyHarvestCount > 0) {
            highlights.add("${digest.readyHarvestCount} blok lahan siap panen")
        }
        if (digest.dueTaskCount > 0) {
            highlights.add("${digest.dueTaskCount} jadwal kalender tanam aktif")
        }

        val title = when {
            highlights.isNotEmpty() -> "AgroJagung: Ringkasan Lahan & Cuaca"
            digest.topAlertHeadline.isNotBlank() -> digest.topAlertHeadline
            else -> "AgroJagung: Pantauan Harian Aktif"
        }

        val body = when {
            highlights.isNotEmpty() -> highlights.joinToString(" • ")
            weatherSnapshot != null -> "${weatherSnapshot.regionName}: ${formatDecimal(weatherSnapshot.temperatureC, 0)}°C (${weatherSnapshot.conditionLabel}). Semua lahan dalam pantauan."
            else -> "Buka AgroJagung untuk memeriksa kalender tanam, stok pupuk, dan tren harga terbaru."
        }

        if (highlights.isNotEmpty() || inputData.getBoolean(KEY_FORCE_NOTIFY, false)) {
            SmartNotificationHelper.sendSmartAlertNotification(
                context = applicationContext,
                notificationId = BACKGROUND_NOTIFICATION_ID,
                title = title,
                body = body
            )
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK = "agrojagung_periodic_smart_reminder"
        const val KEY_FORCE_NOTIFY = "force_notify"
        private const val BACKGROUND_NOTIFICATION_ID = 7021
    }
}

object AgroReminderScheduler {
    fun schedulePeriodicReminders(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val request = PeriodicWorkRequestBuilder<AgroReminderWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            AgroReminderWorker.UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicReminders(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(AgroReminderWorker.UNIQUE_PERIODIC_WORK)
    }

    fun triggerImmediateBackgroundCheck(context: Context) {
        val data = androidx.work.workDataOf(AgroReminderWorker.KEY_FORCE_NOTIFY to true)
        val request = OneTimeWorkRequestBuilder<AgroReminderWorker>()
            .setInputData(data)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }
}
