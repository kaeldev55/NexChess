package com.nexchess.domain.chess

enum class GameStatus {
    ONGOING,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_FIFTY_MOVES,
    DRAW_REPETITION,
    DRAW_INSUFFICIENT_MATERIAL;

    val isOver: Boolean get() = this != ONGOING && this != CHECK
}

data class PlayedMove(
    val move: Move,
    val san: String,
    val positionBefore: Position,
)

/** A starting position plus the moves played from it. Immutable. */
data class Game(
    val startPosition: Position = Position.initial,
    val position: Position = startPosition,
    val moves: List<PlayedMove> = emptyList(),
) {
    val lastMove: Move? get() = moves.lastOrNull()?.move

    val legalMoves: List<Move> by lazy {
        if (isDrawByRule) emptyList() else ChessRules.legalMoves(position)
    }

    val status: GameStatus by lazy {
        val inCheck = ChessRules.isInCheck(position, position.sideToMove)
        val hasMoves = ChessRules.legalMoves(position).isNotEmpty()
        when {
            !hasMoves && inCheck -> GameStatus.CHECKMATE
            !hasMoves -> GameStatus.STALEMATE
            hasInsufficientMaterial() -> GameStatus.DRAW_INSUFFICIENT_MATERIAL
            position.halfmoveClock >= 100 -> GameStatus.DRAW_FIFTY_MOVES
            isThreefoldRepetition() -> GameStatus.DRAW_REPETITION
            inCheck -> GameStatus.CHECK
            else -> GameStatus.ONGOING
        }
    }

    /** Returns the game after [move], or null if the move is not allowed. */
    fun play(move: Move): Game? {
        if (move !in legalMoves) return null
        return copy(
            position = ChessRules.apply(position, move),
            moves = moves + PlayedMove(move, San.format(position, move), position),
        )
    }

    fun undo(): Game {
        val last = moves.lastOrNull() ?: return this
        return copy(position = last.positionBefore, moves = moves.dropLast(1))
    }

    private val isDrawByRule: Boolean
        get() = hasInsufficientMaterial() ||
            position.halfmoveClock >= 100 ||
            isThreefoldRepetition()

    private fun isThreefoldRepetition(): Boolean {
        val current = position.repetitionKey()
        val earlier = moves.count { it.positionBefore.repetitionKey() == current }
        return earlier >= 2
    }

    /** King against king, optionally with a single bishop or knight. */
    private fun hasInsufficientMaterial(): Boolean {
        val others = position.board.filterNotNull().filter { it.type != PieceType.KING }
        return others.isEmpty() ||
            (others.size == 1 && others[0].type in setOf(PieceType.BISHOP, PieceType.KNIGHT))
    }

    /** Placement, side, castling and any en passant capture that is really playable. */
    private fun Position.repetitionKey(): List<Any?> {
        val capturable = enPassantTarget?.takeIf { target ->
            ChessRules.legalMoves(this).any {
                it.to == target && this[it.from]?.type == PieceType.PAWN
            }
        }
        return listOf(board, sideToMove, castlingRights, capturable)
    }
}
