package com.nexchess.domain.chess

import kotlin.math.abs

/** Works out which pieces travelled between two boards, so a UI can animate them. */
object PieceMotions {

    /** One move changes at most four squares (castling). */
    private const val MAX_CHANGED_SQUARES = 4

    /**
     * Maps each destination square to the square its piece came from. Covers
     * moves, castling, promotion and undo. Returns an empty map when the boards
     * differ by more than a single move, such as after loading a new position.
     */
    fun between(before: List<Piece?>, after: List<Piece?>): Map<Square, Square> {
        val changed = Square.all.filter { before[it.index] != after[it.index] }
        if (changed.size > MAX_CHANGED_SQUARES) return emptyMap()

        val departed = changed.filter { before[it.index] != null }.toMutableList()
        val motions = mutableMapOf<Square, Square>()
        for (to in changed) {
            val arrived = after[to.index] ?: continue
            val from = departed
                .filter { it != to && isSamePiece(before[it.index]!!, arrived, it, to) }
                .minByOrNull { abs(it.file - to.file) + abs(it.rank - to.rank) }
                ?: continue
            departed.remove(from)
            motions[to] = from
        }
        return motions
    }

    private fun isSamePiece(old: Piece, new: Piece, from: Square, to: Square): Boolean {
        if (old == new) return true
        if (old.color != new.color) return false
        fun isPromotion(pawn: Piece, other: Piece, otherSquare: Square) =
            pawn.type == PieceType.PAWN &&
                other.type != PieceType.PAWN &&
                other.type != PieceType.KING &&
                otherSquare.rank == if (pawn.color == PieceColor.WHITE) 7 else 0
        // A promotion, or the undo of one.
        return isPromotion(old, new, to) || isPromotion(new, old, from)
    }
}
