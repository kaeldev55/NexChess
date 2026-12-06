package com.nexchess.domain.analysis

import com.nexchess.domain.chess.Move
import com.nexchess.domain.engine.AnalysisEvent
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.PrincipalVariation
import com.nexchess.domain.engine.Score
import com.nexchess.domain.position.InMemoryPositionRepository
import com.nexchess.domain.settings.AnalysisLimits
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.ThemeMode
import com.nexchess.domain.settings.UserSettings
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Engine that emits one line then waits forever, and records starts and cancellations. */
private class HangingEngine : ChessEngine {
    override val status: StateFlow<EngineStatus> = MutableStateFlow(EngineStatus.Idle)
    val requests = CopyOnWriteArrayList<AnalysisRequest>()
    val cancelled = AtomicInteger()
    val running = AtomicInteger()
    val shutdowns = AtomicInteger()

    override fun analyze(request: AnalysisRequest): Flow<AnalysisEvent> = flow {
        requests += request
        running.incrementAndGet()
        try {
            val move = Move.fromUci("e2e4")!!
            emit(AnalysisEvent.Line(PrincipalVariation(1, 10, Score.Centipawns(20), listOf(move))))
            delay(Long.MAX_VALUE)
        } finally {
            running.decrementAndGet()
            cancelled.incrementAndGet()
        }
    }

    override suspend fun shutdown() { shutdowns.incrementAndGet() }
}

private class FixedSettings : SettingsRepository {
    override val settings = MutableStateFlow(UserSettings(analysis = AnalysisLimits(depth = 8, multiPv = 1)))
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setShowCoordinates(show: Boolean) = Unit
    override suspend fun setShowLegalMoves(show: Boolean) = Unit
    override suspend fun setShowEngineArrows(show: Boolean) = Unit
    override suspend fun setAnalysisLimits(limits: AnalysisLimits) = Unit
    override suspend fun setShowAlternativeArrows(show: Boolean) = Unit
    override suspend fun setFloatingExpandedByDefault(expanded: Boolean) = Unit
}

class AnalysisCancellationTest {
    private val engine = HangingEngine()
    private val positions = InMemoryPositionRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val controller = AnalysisController(engine, positions, FixedSettings(), scope)

    @After
    fun tearDown() = scope.cancel()

    private fun await(condition: () -> Boolean) = runBlocking {
        withTimeout(10_000) { while (!condition()) delay(10) }
    }

    @Test
    fun aNewPositionCancelsTheRunningSearchAndClearsArrowsAtOnce() {
        controller.start()
        await { controller.state.value.bestMove != null }
        assertTrue(analysisArrows(controller.state.value).isNotEmpty())

        positions.play(Move.fromUci("d2d4")!!)
        // The old position's arrows are gone for the new one before any new result.
        assertTrue(analysisArrows(controller.state.value.forPosition(positions.game.value.position)).isEmpty())
        await { engine.requests.size == 2 }
        await { engine.running.get() == 1 }
        assertEquals(1, engine.running.get())
    }

    @Test
    fun rapidPositionChangesNeverLeaveTwoSearchesRunning() {
        controller.start()
        repeat(6) {
            positions.play(Move.fromUci("g1f3")!!)
            positions.undo()
        }
        await { engine.running.get() <= 1 }
        runBlocking { delay(300) }
        assertTrue(engine.running.get() <= 1)
    }

    @Test
    fun stopCancelsTheSearchAndDropsTheArrows() {
        controller.start()
        await { controller.state.value.bestMove != null }
        controller.stop()
        await { engine.running.get() == 0 }
        assertTrue(analysisArrows(controller.state.value).isEmpty())
        assertTrue(!controller.state.value.enabled)
    }

    @Test
    fun repeatedStartDoesNotLaunchASecondSearch() {
        repeat(4) { controller.start() }
        await { engine.requests.isNotEmpty() }
        runBlocking { delay(200) }
        assertEquals(1, engine.requests.size)
    }

    @Test
    fun releaseStopsAndShutsTheEngineDown() {
        controller.start()
        await { engine.running.get() == 1 }
        controller.release()
        await { engine.shutdowns.get() == 1 }
        assertEquals(0, engine.running.get())
        assertNull(controller.state.value.takeIf { it.searching })
    }
}
