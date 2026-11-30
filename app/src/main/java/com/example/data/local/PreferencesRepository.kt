package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.TempUnit
import com.example.domain.ThemePreference
import com.example.domain.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "meteovent_prefs")

data class UserPreferences(
    val windUnit: WindUnit = WindUnit.KMH,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val activeSpotId: Long = 1L,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val THEME_PREF = stringPreferencesKey("theme_pref")
        val ACTIVE_SPOT_ID = longPreferencesKey("active_spot_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val wind = prefs[Keys.WIND_UNIT]?.let { name ->
            WindUnit.entries.firstOrNull { it.name == name }
        } ?: WindUnit.KMH
        val temp = prefs[Keys.TEMP_UNIT]?.let { name ->
            TempUnit.entries.firstOrNull { it.name == name }
        } ?: TempUnit.CELSIUS
        val theme = prefs[Keys.THEME_PREF]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.DARK
        val activeId = prefs[Keys.ACTIVE_SPOT_ID] ?: 1L
        UserPreferences(wind, temp, theme, activeId)
    }

    suspend fun setWindUnit(unit: WindUnit) {
        context.dataStore.edit { it[Keys.WIND_UNIT] = unit.name }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME_PREF] = theme.name }
    }

    suspend fun setActiveSpotId(spotId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_SPOT_ID] = spotId }
    }
}
