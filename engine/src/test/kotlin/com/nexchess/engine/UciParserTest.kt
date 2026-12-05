package com.nexchess.engine

import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.engine.Score
import com.nexchess.domain.engine.ScoreText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The resource files are unedited output (paths aside) captured from Stockfish 19. */
class UciParserTest {

    private fun transcript(name: String): List<UciMessage> =
        checkNotNull(javaClass.getResourceAsStream("/sf19-$name.txt"))
            .bufferedReader().readLines().map(UciParser::parse)

    private fun List<UciMessage>.finalLines(): Map<Int, UciMessage.Info> =
        filterIsInstance<UciMessage.Info>()
            .filter { !it.isBound && it.pv.isNotEmpty() }
            .associateBy { it.multiPv }

    private fun List<UciMessage>.bestMove(): String? =
        filterIsInstance<UciMessage.BestMove>().single().move

    @Test
    fun handshake() {
        val messages = transcript("multipv")
        assertTrue(UciMessage.Name("Stockfish 19") in messages)
        assertTrue(UciMessage.UciOk in messages)
    }

    @Test
    fun multiPvLines() {
        val messages = transcript("multipv")
        val lines = messages.finalLines()
        assertEquals(setOf(1, 2, 3), lines.keys)
        lines.values.forEach { line ->
            assertEquals(10, line.depth)
            assertTrue(line.score is Score.Centipawns)
            assertTrue(line.nodes!! > 0)
            assertTrue(line.pv.all { Move.fromUci(it) != null })
        }
        assertEquals(lines.getValue(1).pv.first(), messages.bestMove())
    }

    @Test
    fun mateScores() {
        val mateInOne = transcript("mate1")
        assertEquals(Score.Mate(1), mateInOne.finalLines().getValue(1).score)
        assertEquals("a1a8", mateInOne.bestMove())

        val mateInTwo = transcript("mate2")
        assertEquals(Score.Mate(2), mateInTwo.finalLines().getValue(1).score)
        assertEquals("b1b7", mateInTwo.bestMove())

        assertEquals(Score.Mate(-3), transcript("mated3").finalLines().getValue(1).score)
    }

    @Test
    fun checkmatedPositionHasNoBestMove() {
        val messages = transcript("checkmated")
        assertNull(messages.bestMove())
        assertTrue(messages.any { it is UciMessage.Info && it.score == Score.Mate(0) })
    }

    @Test
    fun boundsAndErrorsAreMarked() {
        val bound = UciParser.parse(
            "info depth 12 multipv 1 score cp 31 lowerbound nodes 10 pv e2e4",
        ) as UciMessage.Info
        assertTrue(bound.isBound)
        assertEquals(listOf("e2e4"), bound.pv)
        assertTrue(
            UciParser.parse("info string CRITICAL ERROR: Command failed") is UciMessage.Error,
        )
        assertEquals(UciMessage.Other, UciParser.parse("info string Using 1 thread"))
        assertEquals(UciMessage.Other, UciParser.parse(""))
    }

    @Test
    fun uciMoveParsing() {
        assertEquals("e7e8q", Move.fromUci("e7e8q")?.uci)
        listOf("", "e2", "i2e4", "e2e9", "e7e8k", "0000", "(none)").forEach {
            assertNull(it, Move.fromUci(it))
        }
    }

    @Test
    fun scoresAreShownFromWhitesSide() {
        val white = PieceColor.WHITE
        val black = PieceColor.BLACK
        assertEquals("+0.30", ScoreText.format(Score.Centipawns(30), white))
        assertEquals("-0.30", ScoreText.format(Score.Centipawns(30), black))
        assertEquals("0.00", ScoreText.format(Score.Centipawns(0), black))
        assertEquals("M2", ScoreText.format(Score.Mate(2), white))
        assertEquals("-M2", ScoreText.format(Score.Mate(2), black))
        assertEquals("M3", ScoreText.format(Score.Mate(-3), black))
        assertEquals("#", ScoreText.format(Score.Mate(0), white))
    }
}
