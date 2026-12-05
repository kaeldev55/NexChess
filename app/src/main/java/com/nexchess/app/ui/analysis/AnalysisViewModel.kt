package com.nexchess.app.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexchess.domain.analysis.AnalysisController
import com.nexchess.domain.analysis.AnalysisState
import com.nexchess.domain.chess.Game
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The search itself lives in [AnalysisController], which outlives this screen. */
class AnalysisViewModel(
    positions: PositionRepository,
    engine: ChessEngine,
    settingsRepository: SettingsRepository,
    private val controller: AnalysisController,
) : ViewModel() {
    val game: StateFlow<Game> = positions.game
    val engineStatus: StateFlow<EngineStatus> = engine.status
    val analysis: StateFlow<AnalysisState> = controller.state
    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun start() = controller.start()

    fun stop() = controller.stop()
}
