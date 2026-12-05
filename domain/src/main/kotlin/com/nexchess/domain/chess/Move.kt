package com.nexchess.domain.chess

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
) {
    /** Long algebraic notation as used by the UCI protocol, e.g. `e7e8q`. */
    val uci: String get() = from.name + to.name + (promotion?.letter?.toString() ?: "")

    companion object {
        private val promotions =
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        /** Parses UCI notation; returns null for anything else, including `0000`. */
        fun fromUci(text: String): Move? {
            if (text.length !in 4..5) return null
            val from = Square.parse(text.substring(0, 2)) ?: return null
            val to = Square.parse(text.substring(2, 4)) ?: return null
            val promotion = if (text.length == 5) {
                PieceType.fromLetter(text[4])?.takeIf { it in promotions } ?: return null
            } else {
                null
            }
            return Move(from, to, promotion)
        }
    }
}
