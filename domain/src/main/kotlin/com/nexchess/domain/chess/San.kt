package com.nexchess.domain.chess

import kotlin.math.abs

/** Standard Algebraic Notation, used for the human-readable move list. */
object San {

    /** [move] must be legal in [position]. */
    fun format(position: Position, move: Move): String {
        val piece = requireNotNull(position[move.from]) { "No piece on ${move.from}" }
        val next = ChessRules.apply(position, move)
        val suffix = when {
            !ChessRules.isInCheck(next, next.sideToMove) -> ""
            ChessRules.legalMoves(next).isEmpty() -> "#"
            else -> "+"
        }

        if (piece.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
            return (if (move.to.file == 6) "O-O" else "O-O-O") + suffix
        }

        val isCapture = position[move.to] != null ||
            (piece.type == PieceType.PAWN && move.to == position.enPassantTarget)
        val body = buildString {
            if (piece.type == PieceType.PAWN) {
                if (isCapture) append(move.from.name[0])
            } else {
                append(piece.type.letter.uppercaseChar())
                append(disambiguation(position, move, piece))
            }
            if (isCapture) append('x')
            append(move.to.name)
            move.promotion?.let { append('=').append(it.letter.uppercaseChar()) }
        }
        return body + suffix
    }

    private fun disambiguation(position: Position, move: Move, piece: Piece): String {
        val rivals = ChessRules.legalMoves(position).filter {
            it.to == move.to && it.from != move.from && position[it.from] == piece
        }
        return when {
            rivals.isEmpty() -> ""
            rivals.none { it.from.file == move.from.file } -> move.from.name.substring(0, 1)
            rivals.none { it.from.rank == move.from.rank } -> move.from.name.substring(1)
            else -> move.from.name
        }
    }
}
