package com.nexchess.engine

import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Position
import com.nexchess.domain.engine.AnalysisEvent
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.EngineUnavailableException
import com.nexchess.domain.engine.Score
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Drives a real Stockfish process. Nothing here is simulated. */
class StockfishIntegrationTest {

    private lateinit var stockfish: RealStockfish
    private lateinit var engine: UciEngine

    @Before
    fun setUp() {
        stockfish = RealStockfish.require()
        engine = UciEngine(stockfish, EngineOptions(threads = 1, hashMegabytes = 16))
    }

    @After
    fun tearDown() {
        if (::engine.isInitialized) runBlocking { engine.shutdown() }
    }

    private fun test(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) =
        runBlocking { withTimeout(60_000) { block() } }

    private suspend fun analyse(
        fen: String,
        multiPv: Int = 1,
        depth: Int = 10,
    ): List<AnalysisEvent> =
        engine.analyze(AnalysisRequest(fen, multiPv = multiPv, maxDepth = depth)).toList()

    private fun List<AnalysisEvent>.bestMove() = (last() as AnalysisEvent.Finished).bestMove

    private fun List<AnalysisEvent>.finalLines() =
        filterIsInstance<AnalysisEvent.Line>().map { it.variation }.associateBy { it.multiPv }

    @Test
    fun initialisesAndAnalyses() = test {
        assertEquals(EngineStatus.Idle, engine.status.value)
        val events = analyse(Position.START_FEN, depth = 12)
        assertEquals(EngineStatus.Ready("Stockfish 19"), engine.status.value)
        val line = events.finalLines().getValue(1)
        assertEquals(12, line.depth)
        assertEquals(line.moves.first(), events.bestMove())
    }

    @Test
    fun returnsTheRequestedNumberOfDistinctLines() = test {
        val lines = analyse(Position.START_FEN, multiPv = 3).finalLines()
        assertEquals(setOf(1, 2, 3), lines.keys)
        assertEquals(3, lines.values.map { it.moves.first() }.toSet().size)
        // A later request for fewer lines must not keep the old setting.
        assertEquals(setOf(1), analyse(Position.START_FEN).finalLines().keys)
    }

    @Test
    fun findsMates() = test {
        val one = analyse("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1")
        assertEquals(Score.Mate(1), one.finalLines().getValue(1).score)
        assertEquals(Move.fromUci("a1a8"), one.bestMove())

        // Morphy's zugzwang problem: not seen at depth 12, found well before 20.
        val two = analyse("kbK5/pp6/1P6/8/8/8/8/R7 w - - 0 1", depth = 20)
        assertEquals(Score.Mate(2), two.finalLines().getValue(1).score)
        assertEquals(Move.fromUci("a1a6"), two.bestMove())

        val mated = analyse("7k/8/5K2/8/8/8/8/6R1 b - - 0 1", depth = 12)
        assertEquals(Score.Mate(-3), mated.finalLines().getValue(1).score)
    }

    @Test
    fun finishedGameHasNoBestMove() = test {
        assertNull(analyse("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1").bestMove())
    }

    @Test
    fun cancellationStopsTheSearchAndKeepsTheProcess() = test {
        val firstLine = CompletableDeferred<Unit>()
        val search = launch {
            engine.analyze(AnalysisRequest(Position.START_FEN)).collect {
                firstLine.complete(Unit)
            }
        }
        firstLine.await()
        assertTrue(engine.status.value is EngineStatus.Analyzing)
        search.cancelAndJoin()
        assertTrue(engine.status.value is EngineStatus.Ready)

        assertNotNull(analyse(Position.START_FEN, depth = 6).bestMove())
        assertEquals("one process is reused", 1, stockfish.processes.size)
    }

    @Test
    fun concurrentRequestsShareOneProcess() = test {
        val results = List(3) { async { analyse(Position.START_FEN, depth = 8) } }.awaitAll()
        results.forEach { assertNotNull(it.bestMove()) }
        assertEquals(1, stockfish.processes.size)
    }

    @Test
    fun shutdownEndsAnUnlimitedSearchAndTheProcess() = test {
        val firstLine = CompletableDeferred<Unit>()
        val search = launch {
            engine.analyze(AnalysisRequest(Position.START_FEN)).collect {
                firstLine.complete(Unit)
            }
        }
        firstLine.await()
        engine.shutdown()
        search.join()
        assertEquals(0, stockfish.alive)
        assertEquals(EngineStatus.Idle, engine.status.value)

        // It starts again on demand.
        assertNotNull(analyse(Position.START_FEN, depth = 6).bestMove())
        assertEquals(2, stockfish.processes.size)
    }

    @Test
    fun recoversAfterTheProcessDies() = test {
        analyse(Position.START_FEN, depth = 6)
        stockfish.processes.single().close()
        stockfish.processes.single().awaitExit(5_000)

        val failure = runCatching { analyse(Position.START_FEN, depth = 6) }.exceptionOrNull()
        assertTrue("$failure", failure is EngineUnavailableException)
        assertNotNull(analyse(Position.START_FEN, depth = 6).bestMove())
        assertEquals(1, stockfish.alive)
    }

    @Test
    fun missingNetworkIsReportedAsAFailure() = test {
        stockfish.networkOverride = "/nonexistent.nnue"
        val failure = runCatching { analyse(Position.START_FEN) }.exceptionOrNull()
        assertTrue("$failure", failure is EngineUnavailableException)
        assertTrue("${failure?.message}", failure?.message.orEmpty().contains("etwork"))
        assertTrue(engine.status.value is EngineStatus.Failed)
        assertEquals(0, stockfish.alive)
    }

    @Test
    fun unsupportedPositionsNeverReachTheEngine() = test {
        val failure = runCatching { analyse("4k3/pppppppp/p7/8/8/8/8/4K3 w - - 0 1") }
            .exceptionOrNull()
        assertTrue("$failure", failure is EngineUnavailableException)
        assertTrue(stockfish.processes.isEmpty())
    }

    @Test
    fun performanceAndMemoryStayBounded() = test {
        val started = System.nanoTime()
        engine.analyze(AnalysisRequest(Position.START_FEN, maxDepth = 8)).first { true }
        val firstResultMillis = (System.nanoTime() - started) / 1_000_000

        val timed = engine
            .analyze(AnalysisRequest(Position.START_FEN, moveTimeMillis = 1_000)).toList()
        val nps = timed.finalLines().getValue(1).nodesPerSecond!!

        val rssAfterFirst = residentKilobytes()
        repeat(40) { analyse(Position.START_FEN, depth = 6) }
        val rssAfterMany = residentKilobytes()

        println(
            "first result ${firstResultMillis} ms, $nps nodes/s, " +
                "rss ${rssAfterFirst} kB -> ${rssAfterMany} kB",
        )
        assertEquals(1, stockfish.processes.size)
        assertTrue("searched too slowly: $nps", nps > 10_000)
        if (rssAfterFirst > 0) {
            assertTrue("engine memory grew", rssAfterMany - rssAfterFirst < 50_000)
        }
    }

    /** Resident memory of the engine process; 0 where /proc is unavailable. */
    private fun residentKilobytes(): Long {
        val field = ProcessTransport::class.java.getDeclaredField("process")
        field.isAccessible = true
        val pid = (field.get(stockfish.processes.single()) as Process).pid()
        val status = java.io.File("/proc/$pid/status")
        if (!status.exists()) return 0
        return status.readLines().first { it.startsWith("VmRSS:") }.filter(Char::isDigit).toLong()
    }
}
