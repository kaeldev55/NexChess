package com.nexchess.domain.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {

    private fun move(uci: String) = Move(
        from = Square.parse(uci.substring(0, 2))!!,
        to = Square.parse(uci.substring(2, 4))!!,
        promotion = uci.getOrNull(4)?.let { PieceType.fromLetter(it) },
    )

    private fun Game.playAll(vararg moves: String): Game =
        moves.fold(this) { game, uci -> requireNotNull(game.play(move(uci))) { "illegal $uci" } }

    private fun gameFrom(fen: String) = Game(startPosition = Fen.parse(fen).getOrThrow())

    @Test
    fun foolsMateIsCheckmate() {
        val game = Game().playAll("f2f3", "e7e5", "g2g4", "d8h4")
        assertEquals(GameStatus.CHECKMATE, game.status)
        assertEquals(listOf("f3", "e5", "g4", "Qh4#"), game.moves.map { it.san })
        assertTrue(game.legalMoves.isEmpty())
    }

    @Test
    fun stalemateIsDetected() {
        assertEquals(GameStatus.STALEMATE, gameFrom("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1").status)
    }

    @Test
    fun illegalMoveIsRejected() {
        assertNull(Game().play(move("e2e5")))
    }

    @Test
    fun undoRestoresThePreviousPosition() {
        val game = Game().playAll("e2e4", "c7c5")
        assertEquals(Position.initial, game.undo().undo().position)
        assertEquals(Position.initial, Game().undo().position)
    }

    @Test
    fun threefoldRepetitionEndsTheGame() {
        val shuffle = arrayOf("g1f3", "g8f6", "f3g1", "f6g8")
        val game = Game().playAll(*shuffle, *shuffle)
        assertEquals(GameStatus.DRAW_REPETITION, game.status)
        assertTrue(game.legalMoves.isEmpty())
    }

    @Test
    fun loneKingsAreADraw() {
        assertEquals(
            GameStatus.DRAW_INSUFFICIENT_MATERIAL,
            gameFrom("4k3/8/8/8/8/8/8/4K3 w - - 0 1").status,
        )
    }

    @Test
    fun sanHandlesCastlingPromotionAndDisambiguation() {
        val castle = gameFrom("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1").playAll("e1g1", "e8c8")
        assertEquals(listOf("O-O", "O-O-O"), castle.moves.map { it.san })

        val promotion = gameFrom("8/P6k/8/8/8/8/7K/8 w - - 0 1").playAll("a7a8q")
        assertEquals("a8=Q", promotion.moves.single().san)

        val knights = gameFrom("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1").playAll("b1d2")
        assertEquals("Nbd2", knights.moves.single().san)
    }

    @Test
    fun fenRoundTrips() {
        val fen = "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2"
        assertEquals(fen, Fen.format(Fen.parse(fen).getOrThrow()))
    }

    @Test
    fun invalidFenIsRejected() {
        listOf(
            "",
            "8/8/8/8/8/8/8/8 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K2P w - - 0 1",
            "4k3/8/8/8/8/8/4R3/4K3 w - - 0 1",
            "rnbqkbnr/pppppppp/9/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            "4k3/8/8/8/8/8/8/4K3 x - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - e6 0 1",
        ).forEach { assertNotNull("accepted: $it", Fen.parse(it).exceptionOrNull()) }
    }
}
