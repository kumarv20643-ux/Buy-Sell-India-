package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.PreferredContact
import com.example.model.ThemeMode
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.appPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bsi_app_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Persists non-secret user preferences (Language, Theme, Notifications, Location, Contact prefs),
 * recent search history, and recently viewed product IDs locally across app restarts and logouts.
 * Hardened with corruption recovery and safe IO guards.
 */
class AppPreferencesStore(private val context: Context) {

    private val settingsKey = stringPreferencesKey("user_settings_v1")
    private val searchHistoryKey = stringPreferencesKey("search_history_v1")
    private val recentlyViewedKey = stringPreferencesKey("recently_viewed_v1")
    private val lastSeenNotifMsKey = longPreferencesKey("notif_last_seen_ms_v1")
    private val lastAlertedNotifIdKey = stringPreferencesKey("notif_last_alerted_id_v1")

    val settingsFlow: Flow<UserSettings> = context.appPrefsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> decodeUserSettings(prefs[settingsKey]) }

    suspend fun loadSettings(): UserSettings {
        return try {
            settingsFlow.first()
        } catch (_: Throwable) {
            UserSettings()
        }
    }

    suspend fun saveSettings(settings: UserSettings) {
        try {
            val encoded = encodeUserSettings(settings)
            context.appPrefsDataStore.edit { prefs ->
                prefs[settingsKey] = encoded
            }
        } catch (_: Throwable) {
            // Safe ignore on transient storage error
        }
    }

    suspend fun loadSearchHistory(): List<String> {
        return try {
            val raw = context.appPrefsDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { it[searchHistoryKey] }
                .first()
            decodeStringList(raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun saveSearchHistory(items: List<String>) {
        try {
            val encoded = encodeStringList(items.take(30))
            context.appPrefsDataStore.edit { prefs ->
                prefs[searchHistoryKey] = encoded
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    suspend fun loadRecentlyViewedIds(): List<String> {
        return try {
            val raw = context.appPrefsDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { it[recentlyViewedKey] }
                .first()
            decodeStringList(raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun saveRecentlyViewedIds(ids: List<String>) {
        try {
            val encoded = encodeStringList(ids.take(40))
            context.appPrefsDataStore.edit { prefs ->
                prefs[recentlyViewedKey] = encoded
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    suspend fun loadLastSeenNotificationMs(): Long {
        return try {
            context.appPrefsDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { it[lastSeenNotifMsKey] ?: 0L }
                .first()
        } catch (_: Throwable) {
            0L
        }
    }

    suspend fun saveLastSeenNotificationMs(timestampMs: Long) {
        try {
            context.appPrefsDataStore.edit { prefs ->
                prefs[lastSeenNotifMsKey] = timestampMs
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    suspend fun loadLastAlertedNotificationId(): String {
        return try {
            context.appPrefsDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { it[lastAlertedNotifIdKey].orEmpty() }
                .first()
        } catch (_: Throwable) {
            ""
        }
    }

    suspend fun saveLastAlertedNotificationId(notificationId: String) {
        try {
            context.appPrefsDataStore.edit { prefs ->
                prefs[lastAlertedNotifIdKey] = notificationId
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    companion object {
        fun encodeUserSettings(s: UserSettings): String {
            return JSONObject().apply {
                put("language", s.language.code)
                put("themeMode", s.themeMode.name)
                put("notificationsEnabled", s.notificationsEnabled)
                put("notifChat", s.notifChat)
                put("notifInquiry", s.notifInquiry)
                put("notifProductUpdates", s.notifProductUpdates)
                put("notifSavedUpdates", s.notifSavedUpdates)
                put("notifAccount", s.notifAccount)
                put("locationState", s.locationState)
                put("locationDistrict", s.locationDistrict)
                put("locationCityVillage", s.locationCityVillage)
                put("nearbyRadiusKm", s.nearbyRadiusKm)
                put("locationPermissionPref", s.locationPermissionPref)
                put("showPhoneNumber", s.showPhoneNumber)
                put("allowCalls", s.allowCalls)
                put("allowWhatsapp", s.allowWhatsapp)
                put("preferredContact", s.preferredContact.name)
            }.toString()
        }

        fun decodeUserSettings(raw: String?): UserSettings {
            if (raw.isNullOrBlank()) return UserSettings()
            return try {
                val obj = JSONObject(raw)
                UserSettings(
                    language = AppLanguage.fromCode(obj.optString("language", "en")),
                    themeMode = ThemeMode.fromWire(obj.optString("themeMode", "SYSTEM")),
                    notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                    notifChat = obj.optBoolean("notifChat", true),
                    notifInquiry = obj.optBoolean("notifInquiry", true),
                    notifProductUpdates = obj.optBoolean("notifProductUpdates", true),
                    notifSavedUpdates = obj.optBoolean("notifSavedUpdates", true),
                    notifAccount = obj.optBoolean("notifAccount", true),
                    locationState = obj.optString("locationState", ""),
                    locationDistrict = obj.optString("locationDistrict", ""),
                    locationCityVillage = obj.optString("locationCityVillage", ""),
                    nearbyRadiusKm = obj.optInt("nearbyRadiusKm", 10),
                    locationPermissionPref = obj.optBoolean("locationPermissionPref", false),
                    showPhoneNumber = obj.optBoolean("showPhoneNumber", true),
                    allowCalls = obj.optBoolean("allowCalls", true),
                    allowWhatsapp = obj.optBoolean("allowWhatsapp", true),
                    preferredContact = PreferredContact.fromWire(obj.optString("preferredContact", "CHAT")),
                )
            } catch (_: Exception) {
                UserSettings()
            }
        }

        fun encodeStringList(items: List<String>): String = JSONArray(items).toString()

        fun decodeStringList(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
