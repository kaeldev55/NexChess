package com.nexchess.engine

import java.io.File
import org.junit.Assume.assumeTrue

/** Launches the Stockfish named by STOCKFISH_PATH with the network STOCKFISH_NET. */
class RealStockfish : EngineLauncher {
    private val binary = System.getenv("STOCKFISH_PATH")?.let(::File)
    private val network = System.getenv("STOCKFISH_NET")?.let(::File)

    /** Every process started, so tests can check that none is left running. */
    val processes = mutableListOf<ProcessTransport>()

    var networkOverride: String? = null

    override val isInstalled = true

    override suspend fun launch(): LaunchedEngine {
        val transport = ProcessTransport(listOf(binary!!.absolutePath), binary.parentFile)
        processes += transport
        return LaunchedEngine(transport, networkOverride ?: network!!.absolutePath)
    }

    val alive: Int
        get() = processes.count { it.isAlive }

    companion object {
        /** Skips locally without an engine, but never silently in CI. */
        fun require(): RealStockfish {
            val available = listOf("STOCKFISH_PATH", "STOCKFISH_NET")
                .all { name -> System.getenv(name)?.let { File(it).isFile } == true }
            check(available || System.getenv("CI") == null) { "CI must provide Stockfish" }
            assumeTrue("STOCKFISH_PATH and STOCKFISH_NET are not set", available)
            return RealStockfish()
        }
    }
}
