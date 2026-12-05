package com.nexchess.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.overlay.FloatingWindowController
import com.nexchess.domain.overlay.FloatingWindowState
import com.nexchess.domain.settings.AnalysisLimits
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.ThemeMode
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    engine: ChessEngine,
    floatingWindow: FloatingWindowController,
) : ViewModel() {
    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val engineStatus: StateFlow<EngineStatus> = engine.status
    val floatingWindowState: FloatingWindowState = floatingWindow.state

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setShowCoordinates(show: Boolean) {
        viewModelScope.launch { repository.setShowCoordinates(show) }
    }

    fun setShowEngineArrows(show: Boolean) {
        viewModelScope.launch { repository.setShowEngineArrows(show) }
    }

    fun setAnalysisLimits(limits: AnalysisLimits) {
        viewModelScope.launch { repository.setAnalysisLimits(limits) }
    }

    fun setShowLegalMoves(show: Boolean) {
        viewModelScope.launch { repository.setShowLegalMoves(show) }
    }
}
