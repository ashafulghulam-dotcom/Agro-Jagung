package com.example.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agrojagung_app_preferences"
)

enum class AppThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class ReminderDigest(
    val lowStockCount: Int = 0,
    val readyHarvestCount: Int = 0,
    val dueTaskCount: Int = 0,
    val topAlertHeadline: String = ""
)

class AppPreferences(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<AppThemeMode> = appContext.appPrefsDataStore.data.map { prefs ->
        AppThemeMode.fromRaw(prefs[KEY_THEME_MODE])
    }

    val autoReminderEnabledFlow: Flow<Boolean> = appContext.appPrefsDataStore.data.map { prefs ->
        prefs[KEY_AUTO_REMINDER_ENABLED] ?: true
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        appContext.appPrefsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setAutoReminderEnabled(enabled: Boolean) {
        appContext.appPrefsDataStore.edit { prefs ->
            prefs[KEY_AUTO_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun saveReminderDigest(digest: ReminderDigest) {
        appContext.appPrefsDataStore.edit { prefs ->
            prefs[KEY_LOW_STOCK_COUNT] = digest.lowStockCount
            prefs[KEY_READY_HARVEST_COUNT] = digest.readyHarvestCount
            prefs[KEY_DUE_TASK_COUNT] = digest.dueTaskCount
            prefs[KEY_TOP_ALERT_HEADLINE] = digest.topAlertHeadline.take(120)
        }
    }

    suspend fun loadReminderDigest(): ReminderDigest {
        val prefs = appContext.appPrefsDataStore.data.first()
        return ReminderDigest(
            lowStockCount = prefs[KEY_LOW_STOCK_COUNT] ?: 0,
            readyHarvestCount = prefs[KEY_READY_HARVEST_COUNT] ?: 0,
            dueTaskCount = prefs[KEY_DUE_TASK_COUNT] ?: 0,
            topAlertHeadline = prefs[KEY_TOP_ALERT_HEADLINE].orEmpty()
        )
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_AUTO_REMINDER_ENABLED = booleanPreferencesKey("auto_reminder_enabled")
        val KEY_LOW_STOCK_COUNT = intPreferencesKey("digest_low_stock")
        val KEY_READY_HARVEST_COUNT = intPreferencesKey("digest_ready_harvest")
        val KEY_DUE_TASK_COUNT = intPreferencesKey("digest_due_tasks")
        val KEY_TOP_ALERT_HEADLINE = stringPreferencesKey("digest_top_alert")
    }
}
