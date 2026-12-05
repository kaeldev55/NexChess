package com.nexchess.domain.chess

data class CastlingRights(
    val whiteKingSide: Boolean = false,
    val whiteQueenSide: Boolean = false,
    val blackKingSide: Boolean = false,
    val blackQueenSide: Boolean = false,
)

/** An immutable chess position containing everything a FEN string describes. */
data class Position(
    val board: List<Piece?>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    init {
        require(board.size == 64) { "A board has exactly 64 squares" }
    }

    operator fun get(square: Square): Piece? = board[square.index]

    fun kingSquare(color: PieceColor): Square? =
        Square.all.firstOrNull { this[it] == Piece(color, PieceType.KING) }

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        val initial: Position by lazy { Fen.parse(START_FEN).getOrThrow() }
    }
}
