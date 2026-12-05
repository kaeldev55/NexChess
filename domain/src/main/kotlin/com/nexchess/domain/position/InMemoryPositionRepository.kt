package com.nexchess.domain.position

import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Move
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class InMemoryPositionRepository : PositionRepository {
    private val state = MutableStateFlow(Game())

    override val game: StateFlow<Game> = state.asStateFlow()

    override fun play(move: Move): Boolean {
        val next = state.value.play(move) ?: return false
        state.value = next
        return true
    }

    override fun undo() = state.update { it.undo() }

    override fun reset() {
        state.value = Game()
    }

    override fun loadFen(fen: String): Result<Unit> =
        Fen.parse(fen).map { position -> state.value = Game(startPosition = position) }
}
