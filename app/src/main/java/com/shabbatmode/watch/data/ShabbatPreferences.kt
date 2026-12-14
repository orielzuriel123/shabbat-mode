package com.shabbatmode.watch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shabbat_prefs")

data class ShabbatConfig(
    val latitude: Double = 32.9900, // ברירת מחדל: רמת הגולן
    val longitude: Double = 35.6900,
    val elevation: Double = 400.0,
    val locationName: String = "ברירת מחדל (גולן)",
    val candleLightingMinutes: Int = 18,
    val inIsrael: Boolean = true,
    val autoScheduleEnabled: Boolean = false,
    val isShabbatActive: Boolean = false,
    val previousWakeGestureState: Int = 1,
    val lastLocationUpdateMillis: Long = 0L
)

class ShabbatPreferences(private val context: Context) {

    private object Keys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val ELEVATION = doublePreferencesKey("elevation")
        val LOCATION_NAME = stringPreferencesKey("location_name")
        val CANDLE_LIGHTING_MINUTES = intPreferencesKey("candle_lighting_minutes")
        val IN_ISRAEL = booleanPreferencesKey("in_israel")
        val AUTO_SCHEDULE_ENABLED = booleanPreferencesKey("auto_schedule_enabled")
        val IS_SHABBAT_ACTIVE = booleanPreferencesKey("is_shabbat_active")
        val PREVIOUS_WAKE_GESTURE = intPreferencesKey("previous_wake_gesture")
        val LAST_LOCATION_UPDATE = longPreferencesKey("last_location_update")
    }

    val configFlow: Flow<ShabbatConfig> = context.dataStore.data.map { prefs ->
        ShabbatConfig(
            latitude = prefs[Keys.LATITUDE] ?: 32.9900,
            longitude = prefs[Keys.LONGITUDE] ?: 35.6900,
            elevation = prefs[Keys.ELEVATION] ?: 400.0,
            locationName = prefs[Keys.LOCATION_NAME] ?: "ברירת מחדל (גולן)",
            candleLightingMinutes = prefs[Keys.CANDLE_LIGHTING_MINUTES] ?: 18,
            inIsrael = prefs[Keys.IN_ISRAEL] ?: true,
            autoScheduleEnabled = prefs[Keys.AUTO_SCHEDULE_ENABLED] ?: false,
            isShabbatActive = prefs[Keys.IS_SHABBAT_ACTIVE] ?: false,
            previousWakeGestureState = prefs[Keys.PREVIOUS_WAKE_GESTURE] ?: 1,
            lastLocationUpdateMillis = prefs[Keys.LAST_LOCATION_UPDATE] ?: 0L
        )
    }

    suspend fun getConfig(): ShabbatConfig = configFlow.first()

    suspend fun saveLocation(lat: Double, lon: Double, elevation: Double, name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LATITUDE] = lat
            prefs[Keys.LONGITUDE] = lon
            prefs[Keys.ELEVATION] = elevation.coerceAtLeast(0.0)
            prefs[Keys.LOCATION_NAME] = name
            prefs[Keys.LAST_LOCATION_UPDATE] = System.currentTimeMillis()
        }
    }

    suspend fun setCandleLightingMinutes(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CANDLE_LIGHTING_MINUTES] = minutes
        }
    }

    suspend fun setAutoScheduleEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SCHEDULE_ENABLED] = enabled
        }
    }

    suspend fun setShabbatActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_SHABBAT_ACTIVE] = active
        }
    }

    suspend fun savePreviousWakeGestureState(state: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREVIOUS_WAKE_GESTURE] = state
        }
    }
}
