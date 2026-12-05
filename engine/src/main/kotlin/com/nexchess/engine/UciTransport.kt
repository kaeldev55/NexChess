package com.nexchess.engine

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel

/** A line-based connection to a running engine. */
interface UciTransport {
    /** Engine output. The channel closes when the engine exits. */
    val lines: ReceiveChannel<String>

    /** Writes a command; silently does nothing once the engine has gone. */
    fun send(command: String)

    fun awaitExit(timeoutMillis: Long): Boolean

    /** Kills the engine and waits for it to exit. Safe to call repeatedly. */
    fun close()
}

/** Runs the engine as a child process and talks to it over stdin and stdout. */
class ProcessTransport(command: List<String>, workingDirectory: File) : UciTransport {

    private val process = ProcessBuilder(command)
        .directory(workingDirectory)
        .redirectErrorStream(true)
        .start()
    private val writer = process.outputStream.bufferedWriter()
    private val output = Channel<String>(Channel.UNLIMITED)

    override val lines: ReceiveChannel<String> get() = output

    val isAlive: Boolean get() = process.isAlive

    init {
        // A dedicated thread, because reading a process cannot be cancelled.
        thread(name = "uci-reader", isDaemon = true) {
            try {
                process.inputStream.bufferedReader().forEachLine { output.trySend(it) }
            } catch (_: IOException) {
                // The stream closes underneath us when the process is killed.
            } finally {
                output.close()
            }
        }
    }

    @Synchronized
    override fun send(command: String) {
        require('\n' !in command && '\r' !in command) { "One command per call" }
        try {
            writer.write(command)
            writer.write("\n")
            writer.flush()
        } catch (_: IOException) {
            // The engine has exited; the closed output channel reports that.
        }
    }

    override fun awaitExit(timeoutMillis: Long): Boolean =
        process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)

    override fun close() {
        // Waits for the exit, so a replacement never runs alongside this process.
        if (process.isAlive) process.destroyForcibly().waitFor(1, TimeUnit.SECONDS)
        runCatching { writer.close() }
    }
}
