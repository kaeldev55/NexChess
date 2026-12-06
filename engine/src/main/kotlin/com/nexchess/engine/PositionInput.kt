package com.nexchess.engine

import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Position
import com.nexchess.domain.position.PositionRepository

/** Explicit, user-typed positions. Nothing here reads another app or the screen. */
object PositionInput {
    /** Parses and checks that both the chess rules and the engine can take [fen]. */
    fun validate(fen: String): Result<Position> {
        if (fen.isBlank()) return Result.failure(IllegalArgumentException("Enter a FEN"))
        val position = Fen.parse(fen).getOrElse { return Result.failure(it) }
        EnginePositionCheck.problem(position)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        return Result.success(position)
    }

    /** Validates, then replaces the board position. Invalid input leaves the board untouched. */
    fun submit(fen: String, positions: PositionRepository): Result<Unit> =
        validate(fen).mapCatching { positions.loadFen(Fen.format(it)).getOrThrow() }
}
