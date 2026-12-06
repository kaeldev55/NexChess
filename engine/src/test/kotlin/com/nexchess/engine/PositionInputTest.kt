package com.nexchess.engine

import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Position
import com.nexchess.domain.position.InMemoryPositionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionInputTest {
    @Test
    fun acceptsTheStartPositionAndTrimsWhitespace() {
        assertTrue(PositionInput.validate("  ${Position.START_FEN}  ").isSuccess)
    }

    @Test
    fun rejectsBlankGarbageAndImpossibleBoards() {
        listOf(
            "",
            "   ",
            "not a fen",
            "8/8/8/8/8/8/8/8 w - - 0 1", // no kings
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBN w KQkq - 0 1", // short rank
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR x KQkq - 0 1", // bad side
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 0", // bad fullmove
            "4k3/8/8/8/8/8/8/4K2R b K - 0 1", // fine syntax, white not in check -> valid
        ).forEachIndexed { index, fen ->
            val ok = PositionInput.validate(fen).isSuccess
            assertEquals("case $index: '$fen'", index == 7, ok)
        }
    }

    @Test
    fun rejectsPositionsTheEngineCannotRepresent() {
        val tooManyPawns = "4k3/pppppppp/p7/8/8/8/PPPPPPPP/4K3 w - - 0 1"
        assertTrue(PositionInput.validate(tooManyPawns).isFailure)
    }

    @Test
    fun submitReplacesTheBoardAndInvalidInputLeavesItUntouched() {
        val repository = InMemoryPositionRepository()
        repository.play(Move.fromUci("e2e4")!!)
        val before = repository.game.value
        assertTrue(PositionInput.submit("nonsense", repository).isFailure)
        assertEquals(before, repository.game.value)

        val fen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1"
        assertTrue(PositionInput.submit(fen, repository).isSuccess)
        assertEquals(fen, com.nexchess.domain.chess.Fen.format(repository.game.value.position))
        assertTrue(repository.game.value.moves.isEmpty())
    }
}
