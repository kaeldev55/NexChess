package com.nexchess.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.ThemeMode
import com.nexchess.domain.settings.UserSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore("settings")

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    override val settings: Flow<UserSettings> = context.settingsStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            val defaults = UserSettings()
            UserSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == preferences[THEME] }
                    ?: defaults.themeMode,
                showCoordinates = preferences[COORDINATES] ?: defaults.showCoordinates,
                showLegalMoves = preferences[LEGAL_MOVES] ?: defaults.showLegalMoves,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[THEME] = mode.name }
    }

    override suspend fun setShowCoordinates(show: Boolean) {
        context.settingsStore.edit { it[COORDINATES] = show }
    }

    override suspend fun setShowLegalMoves(show: Boolean) {
        context.settingsStore.edit { it[LEGAL_MOVES] = show }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val COORDINATES = booleanPreferencesKey("show_coordinates")
        val LEGAL_MOVES = booleanPreferencesKey("show_legal_moves")
    }
}
