package com.nexchess.domain.chess

import org.junit.Assert.assertEquals
import org.junit.Test

class PieceMotionsTest {

    private fun position(fen: String) = Fen.parse(fen).getOrThrow()

    private fun square(name: String) = Square.parse(name)!!

    /** Checks the motions of [uci] and of undoing it. */
    private fun assertMotions(fen: String, uci: String, vararg expected: Pair<String, String>) {
        val before = position(fen)
        val move = ChessRules.legalMoves(before).single { it.uci == uci }
        val after = ChessRules.apply(before, move)
        val forward = expected.associate { (from, to) -> square(to) to square(from) }
        assertEquals(forward, PieceMotions.between(before.board, after.board))
        val backward = forward.entries.associate { (to, from) -> from to to }
        assertEquals(backward, PieceMotions.between(after.board, before.board))
    }

    @Test
    fun quietMove() = assertMotions(Position.START_FEN, "g1f3", "g1" to "f3")

    @Test
    fun capture() = assertMotions("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1", "e4d5", "e4" to "d5")

    @Test
    fun enPassant() = assertMotions("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1", "e5d6", "e5" to "d6")

    @Test
    fun castlingMovesKingAndRook() =
        assertMotions("4k3/8/8/8/8/8/8/4K2R w K - 0 1", "e1g1", "e1" to "g1", "h1" to "f1")

    @Test
    fun promotion() = assertMotions("8/P6k/8/8/8/8/7K/8 w - - 0 1", "a7a8q", "a7" to "a8")

    @Test
    fun unrelatedPositionsDoNotAnimate() {
        val other = position("4k3/8/8/8/8/8/8/4K3 w - - 0 1")
        assertEquals(emptyMap<Square, Square>(), PieceMotions.between(Position.initial.board, other.board))
    }
}
