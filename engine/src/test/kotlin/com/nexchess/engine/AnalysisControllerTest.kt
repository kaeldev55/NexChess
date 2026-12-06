package com.nexchess.engine

import com.nexchess.domain.analysis.AnalysisController
import com.nexchess.domain.analysis.AnalysisState
import com.nexchess.domain.chess.Move
import com.nexchess.domain.position.InMemoryPositionRepository
import com.nexchess.domain.settings.AnalysisLimits
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.domain.settings.ThemeMode
import com.nexchess.domain.settings.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class MemorySettings(limits: AnalysisLimits) : SettingsRepository {
    override val settings = MutableStateFlow(UserSettings(analysis = limits))

    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setShowCoordinates(show: Boolean) = Unit
    override suspend fun setShowLegalMoves(show: Boolean) = Unit
    override suspend fun setShowEngineArrows(show: Boolean) = Unit
    override suspend fun setAnalysisLimits(limits: AnalysisLimits) {
        settings.update { it.copy(analysis = limits) }
    }
    override suspend fun setShowAlternativeArrows(show: Boolean) = Unit
    override suspend fun setFloatingExpandedByDefault(expanded: Boolean) = Unit
}

class AnalysisControllerTest {

    private lateinit var stockfish: RealStockfish
    private lateinit var engine: UciEngine
    private lateinit var controller: AnalysisController
    private val positions = InMemoryPositionRepository()
    private val settings = MemorySettings(AnalysisLimits(depth = 10, multiPv = 3))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        stockfish = RealStockfish.require()
        engine = UciEngine(stockfish)
        controller = AnalysisController(engine, positions, settings, scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        if (::engine.isInitialized) runBlocking { engine.shutdown() }
    }

    private suspend fun awaitState(condition: (AnalysisState) -> Boolean): AnalysisState =
        withTimeout(30_000) { controller.state.first(condition) }

    private suspend fun awaitResult(): AnalysisState = awaitState {
        !it.searching && it.position == positions.game.value.position && it.bestMove != null
    }

    @Test
    fun analysesAndFollowsTheBoard() = runBlocking {
        controller.start()
        val first = awaitResult()
        assertEquals(3, first.lines.size)
        assertTrue(first.lines.all { it.san.isNotEmpty() })

        positions.play(Move.fromUci("e2e4")!!)
        val second = awaitResult()
        // Black is to move now, so the best move starts on a black square rank.
        assertTrue(second.bestMove!!.from.rank >= 6)

        settings.setAnalysisLimits(AnalysisLimits(depth = 8, multiPv = 2))
        awaitState { !it.searching && it.lines.size == 2 }
        Unit
    }

    @Test
    fun rapidPositionChangesLeaveOnlyTheLatestResult() = runBlocking {
        controller.start()
        listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5").forEach {
            positions.play(Move.fromUci(it)!!)
        }
        val state = awaitResult()
        val legal = positions.game.value.legalMoves
        assertTrue(state.lines.all { it.firstMove in legal })
        assertEquals(1, stockfish.processes.size)
    }

    @Test
    fun stopKeepsResultsAndIgnoresLaterMoves() = runBlocking {
        controller.start()
        awaitResult()
        controller.stop()
        val stopped = controller.state.value
        assertFalse(stopped.enabled)
        assertEquals(3, stopped.lines.size)

        positions.play(Move.fromUci("e2e4")!!)
        Thread.sleep(300)
        assertEquals(stopped, controller.state.value)
        assertTrue(stopped.forPosition(positions.game.value.position).lines.isEmpty())
    }

    @Test
    fun checkmateOnTheBoardNeedsNoSearch() = runBlocking {
        listOf("f2f3", "e7e5", "g2g4", "d8h4").forEach { positions.play(Move.fromUci(it)!!) }
        controller.start()
        val state = awaitState { it.position != null }
        assertFalse(state.searching)
        assertTrue(state.lines.isEmpty())
        assertTrue(stockfish.processes.isEmpty())
    }

    @Test
    fun engineFailureSwitchesAnalysisOffWithAReason() = runBlocking {
        stockfish.networkOverride = "/nonexistent.nnue"
        controller.start()
        val state = awaitState { it.error != null }
        assertFalse(state.enabled)
    }
}
