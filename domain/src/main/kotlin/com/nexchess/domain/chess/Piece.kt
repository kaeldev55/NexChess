package com.nexchess.domain.chess

enum class PieceColor {
    WHITE,
    BLACK;

    val opposite: PieceColor get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val letter: Char) {
    PAWN('p'),
    KNIGHT('n'),
    BISHOP('b'),
    ROOK('r'),
    QUEEN('q'),
    KING('k');

    companion object {
        fun fromLetter(letter: Char): PieceType? =
            entries.firstOrNull { it.letter == letter.lowercaseChar() }
    }
}

data class Piece(val color: PieceColor, val type: PieceType) {
    /** FEN symbol: upper case for White, lower case for Black. */
    val symbol: Char
        get() = if (color == PieceColor.WHITE) type.letter.uppercaseChar() else type.letter
}
