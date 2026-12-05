package com.nexchess.engine

import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.chess.PieceType
import com.nexchess.domain.chess.Position

/**
 * Stockfish exits on positions it cannot represent, so they are refused before
 * being sent. These mirror the limits in Stockfish's `Position::set`.
 */
object EnginePositionCheck {
    fun problem(position: Position): String? {
        val pieces = position.board.filterNotNull()
        if (pieces.size > 32) return "More than 32 pieces on the board"
        for (color in PieceColor.entries) {
            fun count(type: PieceType) = pieces.count { it.color == color && it.type == type }
            val pawns = count(PieceType.PAWN)
            val side = color.name.lowercase().replaceFirstChar { it.uppercase() }
            if (pawns > 8) return "$side has more than 8 pawns"
            val promoted = maxOf(count(PieceType.KNIGHT) - 2, 0) +
                maxOf(count(PieceType.BISHOP) - 2, 0) +
                maxOf(count(PieceType.ROOK) - 2, 0) +
                maxOf(count(PieceType.QUEEN) - 1, 0)
            if (promoted > 8 - pawns) return "$side has too many pieces"
        }
        if (position.halfmoveClock > 32_767 || position.fullmoveNumber > 50_000) {
            return "Move counters are out of range"
        }
        return null
    }
}
