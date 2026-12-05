package com.nexchess.domain.settings

import kotlinx.coroutines.flow.Flow

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showCoordinates: Boolean = true,
    val showLegalMoves: Boolean = true,
)

interface SettingsRepository {
    val settings: Flow<UserSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setShowCoordinates(show: Boolean)

    suspend fun setShowLegalMoves(show: Boolean)
}
