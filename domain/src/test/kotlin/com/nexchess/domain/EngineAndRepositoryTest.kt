package com.nexchess.domain

import com.nexchess.domain.chess.Position
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.EngineUnavailableException
import com.nexchess.domain.engine.NoEngine
import com.nexchess.domain.position.InMemoryPositionRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineAndRepositoryTest {

    @Test
    fun missingEngineFailsInsteadOfInventingResults() {
        val engine = NoEngine()
        assertEquals(EngineStatus.NotInstalled, engine.status.value)
        assertThrows(EngineUnavailableException::class.java) {
            runBlocking { engine.analyze(AnalysisRequest(Position.START_FEN)).toList() }
        }
    }

    @Test
    fun invalidFenLeavesTheCurrentGameUntouched() {
        val repository = InMemoryPositionRepository()
        val before = repository.game.value
        assertTrue(repository.loadFen("not a fen").isFailure)
        assertEquals(before, repository.game.value)
    }
}
