package com.nexchess.app.ui.home

import androidx.lifecycle.ViewModel
import com.nexchess.domain.chess.Game
import com.nexchess.domain.position.PositionRepository
import kotlinx.coroutines.flow.StateFlow

class HomeViewModel(private val positions: PositionRepository) : ViewModel() {
    val game: StateFlow<Game> = positions.game

    /** Null on success, otherwise the reason the FEN was rejected. */
    fun loadFen(fen: String): String? = positions.loadFen(fen).exceptionOrNull()?.message
}
