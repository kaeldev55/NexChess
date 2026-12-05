package com.nexchess.app

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Position
import com.nexchess.domain.engine.AnalysisEvent
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.Score
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the packaged Stockfish on a device through the app's own engine binding. */
@RunWith(AndroidJUnit4::class)
class EngineDeviceTest {

    private val engine =
        (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
            as NexChessApplication).container.chessEngine

    @After
    fun tearDown() = runBlocking { engine.shutdown() }

    private fun test(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) =
        runBlocking { withTimeout(120_000) { block() } }

    private suspend fun analyse(fen: String, multiPv: Int = 1, depth: Int = 10) =
        engine.analyze(AnalysisRequest(fen, multiPv = multiPv, maxDepth = depth)).toList()

    private fun List<AnalysisEvent>.lines() =
        filterIsInstance<AnalysisEvent.Line>().map { it.variation }.associateBy { it.multiPv }

    private fun List<AnalysisEvent>.bestMove() = (last() as AnalysisEvent.Finished).bestMove

    /** Engine processes belonging to this app that are still running. */
    private fun engineProcesses(): Int = File("/proc").listFiles().orEmpty().count { directory ->
        runCatching { "libstockfish" in File(directory, "cmdline").readText() }.getOrDefault(false)
    }

    @Test
    fun initialisesAndFindsAMate() = test {
        assertNotEquals(EngineStatus.NotInstalled, engine.status.value)
        val events = analyse("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1")
        assertEquals(EngineStatus.Ready("Stockfish 19"), engine.status.value)
        assertEquals(Score.Mate(1), events.lines().getValue(1).score)
        assertEquals(Move.fromUci("a1a8"), events.bestMove())
        assertEquals(1, engineProcesses())
    }

    @Test
    fun returnsMultipleLines() = test {
        val lines = analyse(Position.START_FEN, multiPv = 3).lines()
        assertEquals(setOf(1, 2, 3), lines.keys)
    }

    @Test
    fun cancelsAndShutsDown() = test {
        val firstLine = CompletableDeferred<Unit>()
        val search = launch {
            engine.analyze(AnalysisRequest(Position.START_FEN)).collect {
                firstLine.complete(Unit)
            }
        }
        firstLine.await()
        search.cancelAndJoin()
        assertNotNull(analyse(Position.START_FEN, depth = 6).bestMove())
        assertEquals(1, engineProcesses())

        engine.shutdown()
        assertEquals(0, engineProcesses())
        assertEquals(EngineStatus.Idle, engine.status.value)
    }

    @Test
    fun reportsSpeedAndMemory() = test {
        val started = System.nanoTime()
        analyse(Position.START_FEN, depth = 1)
        val startMillis = (System.nanoTime() - started) / 1_000_000
        val events = engine
            .analyze(AnalysisRequest(Position.START_FEN, moveTimeMillis = 2_000))
            .toList()
        val speed = events.lines().getValue(1).nodesPerSecond!!
        repeat(20) { analyse(Position.START_FEN, depth = 6) }

        val resident = File("/proc").listFiles().orEmpty().firstNotNullOfOrNull { directory ->
            runCatching {
                if ("libstockfish" !in File(directory, "cmdline").readText()) {
                    null
                } else {
                    File(directory, "status").readLines().first { it.startsWith("VmRSS:") }
                }
            }.getOrNull()
        }
        Log.i(
            "NexChessPerf",
            "start ${startMillis} ms, $speed nodes/s, engine ${resident?.filter(Char::isDigit)} kB",
        )
        assertTrue("searched too slowly: $speed", speed > 10_000)
        assertEquals(1, engineProcesses())
    }
}
