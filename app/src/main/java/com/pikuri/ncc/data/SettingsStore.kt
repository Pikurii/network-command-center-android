package com.pikuri.ncc.data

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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ncc_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val LOCAL_URL = stringPreferencesKey("local_url")
        val REMOTE_URL = stringPreferencesKey("remote_url")
        val AUTH_USER = stringPreferencesKey("auth_user")
        val AUTH_PASS = stringPreferencesKey("auth_pass")
        val THEME = stringPreferencesKey("theme")
        val LANG = stringPreferencesKey("lang")
        val NOTIFY_ENABLED = booleanPreferencesKey("notify_enabled")
        val NOTIFY_UNKNOWN = booleanPreferencesKey("notify_unknown")
        val POLL_MINUTES = intPreferencesKey("poll_minutes")
        val LAST_STATUS = stringPreferencesKey("last_status")
        val LAST_UNKNOWN_COUNT = intPreferencesKey("last_unknown_count")
        val LAST_WIDGET_PING = stringPreferencesKey("last_widget_ping")
        val LAST_WIDGET_SLA = stringPreferencesKey("last_widget_sla")
        val LAST_WIDGET_SPEED = stringPreferencesKey("last_widget_speed")
        val LAST_WIDGET_UPDATED = stringPreferencesKey("last_widget_updated")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            localUrl = p[Keys.LOCAL_URL] ?: "",
            remoteUrl = p[Keys.REMOTE_URL] ?: "",
            authUser = p[Keys.AUTH_USER] ?: "",
            authPass = p[Keys.AUTH_PASS] ?: "",
            theme = p[Keys.THEME] ?: "dark",
            lang = p[Keys.LANG] ?: "id",
            notifyEnabled = p[Keys.NOTIFY_ENABLED] ?: true,
            notifyUnknown = p[Keys.NOTIFY_UNKNOWN] ?: true,
            pollMinutes = (p[Keys.POLL_MINUTES] ?: 15).coerceIn(15, 120),
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { p ->
            p[Keys.LOCAL_URL] = NccApiClient.normalizeUrl(settings.localUrl)
            p[Keys.REMOTE_URL] = NccApiClient.normalizeUrl(settings.remoteUrl)
            p[Keys.AUTH_USER] = settings.authUser.trim()
            p[Keys.AUTH_PASS] = settings.authPass
            p[Keys.THEME] = settings.theme
            p[Keys.LANG] = settings.lang
            p[Keys.NOTIFY_ENABLED] = settings.notifyEnabled
            p[Keys.NOTIFY_UNKNOWN] = settings.notifyUnknown
            p[Keys.POLL_MINUTES] = settings.pollMinutes.coerceIn(15, 120)
        }
    }

    suspend fun getLastStatus(): String? = context.dataStore.data.first()[Keys.LAST_STATUS]

    suspend fun getLastUnknownCount(): Int = context.dataStore.data.first()[Keys.LAST_UNKNOWN_COUNT] ?: 0

    suspend fun saveMonitorSnapshot(
        status: String,
        unknownCount: Int,
        pingText: String,
        slaText: String,
        speedText: String,
        updatedText: String,
    ) {
        context.dataStore.edit { p ->
            p[Keys.LAST_STATUS] = status
            p[Keys.LAST_UNKNOWN_COUNT] = unknownCount
            p[Keys.LAST_WIDGET_PING] = pingText
            p[Keys.LAST_WIDGET_SLA] = slaText
            p[Keys.LAST_WIDGET_SPEED] = speedText
            p[Keys.LAST_WIDGET_UPDATED] = updatedText
        }
    }

    suspend fun getWidgetSnapshot(): Map<String, String> {
        val p = context.dataStore.data.first()
        return mapOf(
            "status" to (p[Keys.LAST_STATUS] ?: "ok"),
            "ping" to (p[Keys.LAST_WIDGET_PING] ?: "- ms"),
            "sla" to (p[Keys.LAST_WIDGET_SLA] ?: "- %"),
            "speed" to (p[Keys.LAST_WIDGET_SPEED] ?: "- / -"),
            "updated" to (p[Keys.LAST_WIDGET_UPDATED] ?: "--:--"),
        )
    }
}
