package com.nexchess.domain.chess

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Perft counts leaf nodes of the legal move tree. The expected values are the
 * published reference results, so any generator mistake changes a number.
 */
class PerftTest {

    private fun perft(position: Position, depth: Int): Long =
        if (depth == 0) {
            1L
        } else {
            ChessRules.legalMoves(position).sumOf { perft(ChessRules.apply(position, it), depth - 1) }
        }

    private fun check(fen: String, vararg expected: Long) {
        val position = Fen.parse(fen).getOrThrow()
        expected.forEachIndexed { index, nodes ->
            assertEquals("depth ${index + 1} of $fen", nodes, perft(position, index + 1))
        }
    }

    @Test
    fun startPosition() = check(Position.START_FEN, 20, 400, 8_902)

    @Test
    fun castlingPinsAndPromotions() = check(
        "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
        48, 2_039, 97_862,
    )

    @Test
    fun enPassantDiscoveredChecks() = check(
        "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",
        14, 191, 2_812, 43_238,
    )

    @Test
    fun promotionHeavy() = check(
        "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",
        6, 264, 9_467,
    )

    @Test
    fun discoveredCheckAndUnderpromotion() = check(
        "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8",
        44, 1_486, 62_379,
    )
}
