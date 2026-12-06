package com.nexchess.app.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexchess.domain.analysis.AnalysisController
import com.nexchess.domain.analysis.AnalysisState
import com.nexchess.domain.chess.Game
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.chess.Fen
import com.nexchess.engine.PositionInput
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The search itself lives in [AnalysisController], which outlives this screen. */
class AnalysisViewModel(
    private val positions: PositionRepository,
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

    /** FEN of the board now, for the input field. */
    fun currentFen(): String = Fen.format(positions.game.value.position)

    /**
     * Explicit position entry. Returns an error message, or null on success. A valid
     * position replaces the board, which cancels the running search and clears the
     * arrows; analysis starts only when [analyse] is true.
     */
    fun submitFen(fen: String, analyse: Boolean): String? {
        val result = PositionInput.submit(fen, positions)
        result.exceptionOrNull()?.let { return it.message ?: "Invalid FEN" }
        if (analyse) controller.start()
        return null
    }
}
