package com.nu.sem5prep.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object SettingsDataStore {
    val THEME_KEY = stringPreferencesKey("theme_mode")
    val RANGE_KEY = stringPreferencesKey("week_range")

    fun themeFlow(ctx: Context): Flow<String> =
        ctx.dataStore.data.map { prefs -> prefs[THEME_KEY] ?: "system" }

    suspend fun setTheme(ctx: Context, theme: String) {
        ctx.dataStore.edit { prefs -> prefs[THEME_KEY] = theme }
    }

    fun weekRangeFlow(ctx: Context): Flow<String> =
        ctx.dataStore.data.map { prefs -> prefs[RANGE_KEY] ?: "all" }

    suspend fun setWeekRange(ctx: Context, range: String) {
        ctx.dataStore.edit { prefs -> prefs[RANGE_KEY] = range }
    }
}
