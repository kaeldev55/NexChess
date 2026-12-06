package com.nexchess.domain.analysis

import com.nexchess.domain.chess.ChessRules
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Square
import com.nexchess.domain.engine.PrincipalVariation
import com.nexchess.domain.engine.Score
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun mv(uci: String) = Move.fromUci(uci)!!
private fun sq(name: String) = Square.parse(name)!!
private fun gameOf(fen: String) = Game(startPosition = Fen.parse(fen).getOrThrow())

private fun line(rank: Int, uci: String, score: Score, depth: Int = 14) = AnalysisLine(
    PrincipalVariation(rank, depth, score, listOf(mv(uci))),
    san = listOf(uci),
)

private fun state(game: Game, vararg lines: AnalysisLine, enabled: Boolean = true, searching: Boolean = false) =
    AnalysisState(
        enabled = enabled,
        searching = searching,
        position = game.position,
        lines = lines.toList(),
        bestMove = lines.firstOrNull()?.firstMove,
        bestMoveSan = lines.firstOrNull()?.san?.first(),
    )

class BoardGeometryTest {
    @Test
    fun whiteOrientationPutsA1BottomLeftAndH8TopRight() {
        assertEquals(0 to 7, BoardGeometry.column(sq("a1"), false) to BoardGeometry.row(sq("a1"), false))
        assertEquals(7 to 0, BoardGeometry.column(sq("h8"), false) to BoardGeometry.row(sq("h8"), false))
        assertEquals(4 to 4, BoardGeometry.column(sq("e4"), false) to BoardGeometry.row(sq("e4"), false))
    }

    @Test
    fun blackOrientationPutsH8BottomLeftAndA1TopRight() {
        assertEquals(7 to 0, BoardGeometry.column(sq("a1"), true) to BoardGeometry.row(sq("a1"), true))
        assertEquals(0 to 7, BoardGeometry.column(sq("h8"), true) to BoardGeometry.row(sq("h8"), true))
        assertEquals(3 to 3, BoardGeometry.column(sq("e4"), true) to BoardGeometry.row(sq("e4"), true))
    }

    @Test
    fun centreAndSquareAtAreInverseForEverySquareAndOrientation() {
        for (flipped in listOf(false, true)) for (square in Square.all) {
            val (x, y) = BoardGeometry.centre(square, flipped, 800f)
            assertEquals(square, BoardGeometry.squareAt(x, y, flipped, 800f))
        }
    }

    @Test
    fun pointsOutsideTheBoardHaveNoSquare() {
        assertNull(BoardGeometry.squareAt(-1f, 10f, false, 800f))
        assertNull(BoardGeometry.squareAt(800f, 10f, false, 800f))
    }

    @Test
    fun knightMoveKeepsItsShapeInBothOrientations() {
        fun delta(flipped: Boolean): Pair<Int, Int> {
            val m = mv("g1f3")
            return BoardGeometry.column(m.to, flipped) - BoardGeometry.column(m.from, flipped) to
                BoardGeometry.row(m.to, flipped) - BoardGeometry.row(m.from, flipped)
        }
        assertEquals(-1 to -2, delta(false))
        assertEquals(1 to 2, delta(true))
    }

    @Test
    fun everyLegalMoveMapsToTwoDistinctOnBoardCentres() {
        val fens = listOf(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            "r3k2r/pppq1ppp/2n2n2/3pp3/3PP3/2N2N2/PPPQ1PPP/R3K2R w KQkq - 0 1", // castling
            "8/P6k/8/8/8/8/7p/K7 w - - 0 1", // promotion
            "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3", // en passant
        )
        for (fen in fens) for (flipped in listOf(false, true)) {
            for (move in ChessRules.legalMoves(Fen.parse(fen).getOrThrow())) {
                val a = BoardGeometry.centre(move.from, flipped, 80f)
                val b = BoardGeometry.centre(move.to, flipped, 80f)
                assertTrue(a != b)
                listOf(a, b).forEach { (x, y) -> assertTrue(x in 0f..80f && y in 0f..80f) }
            }
        }
    }
}

class ArrowPlanTest {
    private val game = Game()

    @Test
    fun bestMoveIsGreenAndAlternativesAreYellowAndBestIsLast() {
        val s = state(
            game,
            line(1, "e2e4", Score.Centipawns(30)),
            line(2, "d2d4", Score.Centipawns(25)),
            line(3, "g1f3", Score.Centipawns(20)),
        )
        val arrows = analysisArrows(s)
        assertEquals(3, arrows.size)
        assertEquals(listOf(false, false, true), arrows.map { it.best })
        assertEquals(mv("e2e4"), arrows.last().move)
        assertEquals(1, arrows.count { it.best })
    }

    @Test
    fun alternativesCanBeHiddenButBestRemains() {
        val s = state(game, line(1, "e2e4", Score.Centipawns(30)), line(2, "d2d4", Score.Centipawns(25)))
        assertEquals(listOf(mv("e2e4")), analysisArrows(s, includeAlternatives = false).map { it.move })
    }

    @Test
    fun duplicateAndBestMoveLinesDoNotDrawTwice() {
        val s = state(
            game,
            line(1, "e2e4", Score.Centipawns(30)),
            line(2, "d2d4", Score.Centipawns(25)),
            line(3, "d2d4", Score.Centipawns(24)),
            line(4, "e2e4", Score.Centipawns(10)),
        )
        assertEquals(2, analysisArrows(s).size)
    }

    @Test
    fun noResultMeansNoArrow() {
        assertTrue(analysisArrows(AnalysisState(enabled = true, position = game.position)).isEmpty())
    }

    @Test
    fun pausedAnalysisDrawsNothing() {
        val s = state(game, line(1, "e2e4", Score.Centipawns(30)), enabled = false)
        assertTrue(analysisArrows(s).isEmpty())
    }

    @Test
    fun staleResultsForAnotherPositionAreClearedImmediately() {
        val s = state(game, line(1, "e2e4", Score.Centipawns(30)))
        val moved = game.play(mv("d2d4"))!!
        assertTrue(analysisArrows(s.forPosition(moved.position)).isEmpty())
        val model = FloatingAnalysisModel.from(s, moved)
        assertTrue(model.arrows.isEmpty())
        assertNull(model.evalText)
        assertNull(model.bestMoveSan)
    }

    @Test
    fun arrowsFollowTheEngineBestMoveNotAnInventedOne() {
        val s = state(game, line(1, "g1f3", Score.Centipawns(30)))
        assertEquals(mv("g1f3"), analysisArrows(s).single().move)
    }
}

class FloatingModelTest {
    private val start = Game()

    @Test
    fun whiteAdvantageIsShownFromWhitesPointOfView() {
        val m = FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Centipawns(80))), start)
        assertEquals("+0.80", m.evalText)
        assertEquals(Verdict.WHITE_ADVANTAGE, m.verdict)
        assertEquals(14, m.depth)
        assertTrue(m.whiteShare!! > 0.5f)
        assertEquals(RunStatus.FINISHED, m.status)
    }

    @Test
    fun scoreForBlackToMoveIsFlippedToWhitesPointOfView() {
        val black = start.play(mv("e2e4"))!!
        val m = FloatingAnalysisModel.from(state(black, line(1, "e7e5", Score.Centipawns(60))), black)
        assertEquals("-0.60", m.evalText)
        assertEquals(Verdict.BLACK_ADVANTAGE, m.verdict)
        assertTrue(m.whiteShare!! < 0.5f)
    }

    @Test
    fun smallScoresAreEqualAndTheBoundaryIsInclusive() {
        fun verdict(cp: Int) =
            FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Centipawns(cp))), start).verdict
        assertEquals(Verdict.EQUAL, verdict(0))
        assertEquals(Verdict.EQUAL, verdict(30))
        assertEquals(Verdict.EQUAL, verdict(-30))
        assertEquals(Verdict.WHITE_ADVANTAGE, verdict(31))
        assertEquals(Verdict.BLACK_ADVANTAGE, verdict(-31))
    }

    @Test
    fun mateScoresAreFormattedAndDistinguishedFromCentipawns() {
        val white = FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Mate(2))), start)
        assertEquals("M2", white.evalText)
        assertEquals(Verdict.FORCED_MATE_WHITE, white.verdict)
        assertEquals(2, white.mateIn)
        assertEquals(1f, white.whiteShare)

        val againstWhite = FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Mate(-3))), start)
        assertEquals("-M3", againstWhite.evalText)
        assertEquals(Verdict.FORCED_MATE_BLACK, againstWhite.verdict)
        assertEquals(-3, againstWhite.mateIn)

        val black = start.play(mv("e2e4"))!!
        val blackMates = FloatingAnalysisModel.from(state(black, line(1, "e7e5", Score.Mate(4))), black)
        assertEquals("-M4", blackMates.evalText)
        assertEquals(Verdict.FORCED_MATE_BLACK, blackMates.verdict)
        assertEquals(0f, blackMates.whiteShare)

        val cp = FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Centipawns(500))), start)
        assertNull(cp.mateIn)
    }

    @Test
    fun noForcedMateFoundIsNotReportedAsMate() {
        val m = FloatingAnalysisModel.from(state(start, line(1, "e2e4", Score.Centipawns(120))), start)
        assertNull(m.mateIn)
        assertFalse(m.verdict == Verdict.FORCED_MATE_WHITE || m.verdict == Verdict.FORCED_MATE_BLACK)
    }

    @Test
    fun completedCheckmateIsDetectedFromTheRulesWithoutTheEngine() {
        val mated = gameOf("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3")
        val m = FloatingAnalysisModel.from(AnalysisState(enabled = true), mated)
        assertEquals(RunStatus.GAME_OVER, m.status)
        assertEquals(Verdict.CHECKMATE_BLACK_WON, m.verdict)
        assertNull(m.evalText)
        assertNull(m.bestMoveSan)
        assertTrue(m.arrows.isEmpty())
        assertEquals(0f, m.whiteShare)
    }

    @Test
    fun stalemateIsADrawNotAMate() {
        val m = FloatingAnalysisModel.from(AnalysisState(), gameOf("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
        assertEquals(RunStatus.GAME_OVER, m.status)
        assertEquals(Verdict.DRAW, m.verdict)
    }

    @Test
    fun statusFollowsTheAnalysisState() {
        val l = line(1, "e2e4", Score.Centipawns(10))
        assertEquals(RunStatus.PAUSED, FloatingAnalysisModel.from(AnalysisState(position = start.position), start).status)
        assertEquals(RunStatus.SEARCHING, FloatingAnalysisModel.from(state(start, l, searching = true), start).status)
        val failed = AnalysisState(error = "boom", position = start.position)
        val m = FloatingAnalysisModel.from(failed, start)
        assertEquals(RunStatus.ERROR, m.status)
        assertEquals("boom", m.error)
        assertFalse(m.hasResult)
    }

    @Test
    fun arrowSettingsAreHonoured() {
        val s = state(start, line(1, "e2e4", Score.Centipawns(10)), line(2, "d2d4", Score.Centipawns(5)))
        assertTrue(FloatingAnalysisModel.from(s, start, showArrows = false).arrows.isEmpty())
        assertEquals(1, FloatingAnalysisModel.from(s, start, showAlternatives = false).arrows.size)
        assertEquals(2, FloatingAnalysisModel.from(s, start).arrows.size)
        assertNotNull(FloatingAnalysisModel.from(s, start).lines.firstOrNull())
    }

    @Test
    fun evalBarIsMonotonicAndBounded() {
        val white = com.nexchess.domain.chess.PieceColor.WHITE
        val shares = listOf(-2000, -300, 0, 300, 2000).map { EvalBar.whiteShare(Score.Centipawns(it), white) }
        assertEquals(shares.sorted(), shares)
        assertEquals(0.5f, shares[2], 0.001f)
        assertTrue(shares.all { it in 0.02f..0.98f })
    }
}
