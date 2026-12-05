package com.nexchess.app.ui.analysis

import androidx.lifecycle.ViewModel
import com.nexchess.domain.chess.Game
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.position.PositionRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Exposes the position and engine status. Starting a search is added together
 * with the first real [ChessEngine] implementation.
 */
class AnalysisViewModel(
    positions: PositionRepository,
    engine: ChessEngine,
) : ViewModel() {
    val game: StateFlow<Game> = positions.game
    val engineStatus: StateFlow<EngineStatus> = engine.status
}
