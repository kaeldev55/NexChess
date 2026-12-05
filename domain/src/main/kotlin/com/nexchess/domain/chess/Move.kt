package com.nexchess.domain.chess

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
) {
    /** Long algebraic notation as used by the UCI protocol, e.g. `e7e8q`. */
    val uci: String get() = from.name + to.name + (promotion?.letter?.toString() ?: "")
}
