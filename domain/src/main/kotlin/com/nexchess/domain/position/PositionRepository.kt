package com.nexchess.domain.position

import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Move
import kotlinx.coroutines.flow.StateFlow

/**
 * The game currently on the board. Shared by the Chessboard, Analysis and Home
 * screens, and the future entry point for imported positions.
 */
interface PositionRepository {
    val game: StateFlow<Game>

    /** Returns false when the move is not legal in the current position. */
    fun play(move: Move): Boolean

    fun undo()

    fun reset()

    fun loadFen(fen: String): Result<Unit>
}
