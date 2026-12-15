package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mechPrefsDataStore by preferencesDataStore(name = "mechbazaar_prefs")

class LanguagePrefsStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("preferred_language")
    private val keyRadiusKm = intPreferencesKey("default_radius_km")
    private val keyLocationDisabled = booleanPreferencesKey("location_disabled")

    val preferredLanguageFlow: Flow<String> = context.mechPrefsDataStore.data
        .map { prefs -> prefs[keyLanguage] ?: "en" }

    val radiusKmFlow: Flow<Int> = context.mechPrefsDataStore.data
        .map { prefs -> prefs[keyRadiusKm] ?: 25 }

    val locationDisabledFlow: Flow<Boolean> = context.mechPrefsDataStore.data
        .map { prefs -> prefs[keyLocationDisabled] ?: false }

    suspend fun setPreferredLanguage(code: String) {
        context.mechPrefsDataStore.edit { prefs -> prefs[keyLanguage] = code }
    }

    suspend fun setRadiusKm(km: Int) {
        context.mechPrefsDataStore.edit { prefs -> prefs[keyRadiusKm] = km }
    }

    suspend fun setLocationDisabled(disabled: Boolean) {
        context.mechPrefsDataStore.edit { prefs -> prefs[keyLocationDisabled] = disabled }
    }
}
