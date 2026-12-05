package com.nexchess.engine

import com.nexchess.domain.chess.ChessRules
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Move
import com.nexchess.domain.engine.AnalysisEvent
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.EngineUnavailableException
import com.nexchess.domain.engine.PrincipalVariation
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class LaunchedEngine(
    val transport: UciTransport,
    /** Path of the neural network the engine must load. */
    val evalFile: String,
)

/** Provides engine processes; the platform decides where the files live. */
interface EngineLauncher {
    val isInstalled: Boolean

    suspend fun launch(): LaunchedEngine
}

data class EngineOptions(val threads: Int = 1, val hashMegabytes: Int = 16)

/**
 * A [ChessEngine] speaking UCI. At most one engine process exists and at most
 * one search runs at a time.
 */
class UciEngine(
    private val launcher: EngineLauncher,
    private val options: EngineOptions = EngineOptions(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ChessEngine {

    private class Session(val transport: UciTransport, var name: String)

    private val mutex = Mutex()

    @Volatile
    private var session: Session? = null

    private val mutableStatus = MutableStateFlow(
        if (launcher.isInstalled) EngineStatus.Idle else EngineStatus.NotInstalled,
    )
    override val status: StateFlow<EngineStatus> = mutableStatus.asStateFlow()

    override fun analyze(request: AnalysisRequest): Flow<AnalysisEvent> = channelFlow {
        validate(request)
        mutex.withLock {
            // Startup is quick and bounded, so it is allowed to finish even if this
            // request is cancelled; the next one then reuses the process.
            val current = session ?: withContext(NonCancellable) { start() }
            var searching = false
            try {
                val transport = current.transport
                transport.send("setoption name MultiPV value ${request.multiPv}")
                awaitReady(transport)
                transport.send(positionCommand(request))
                transport.send(goCommand(request))
                searching = true
                mutableStatus.value = EngineStatus.Analyzing(current.name)

                var error: String? = null
                while (searching) {
                    val line = transport.lines.receiveCatching().getOrNull()
                        ?: throw fail(error ?: "The engine stopped unexpectedly")
                    when (val message = UciParser.parse(line)) {
                        is UciMessage.Info -> message.toVariation()
                            ?.let { send(AnalysisEvent.Line(it)) }
                        is UciMessage.BestMove -> {
                            searching = false
                            send(AnalysisEvent.Finished(message.move?.let(Move::fromUci)))
                        }
                        is UciMessage.Error -> error = error ?: message.text
                        else -> Unit
                    }
                }
            } finally {
                // Reached with a search still running only on cancellation.
                withContext(NonCancellable) {
                    if (searching && session === current) halt(current)
                    if (session === current) {
                        mutableStatus.value = EngineStatus.Ready(current.name)
                    }
                }
            }
        }
    }.buffer(Channel.UNLIMITED).flowOn(dispatcher)

    override suspend fun shutdown() = withContext(NonCancellable + dispatcher) {
        // A running search holds the lock; ask it to finish until we get in.
        var locked = mutex.tryLock()
        while (!locked) {
            session?.transport?.send("stop")
            locked = withTimeoutOrNull(STOP_RETRY_MILLIS) { mutex.lock() } != null
        }
        try {
            session?.let { current ->
                current.transport.send("quit")
                current.transport.awaitExit(QUIT_TIMEOUT_MILLIS)
                discard()
            }
            mutableStatus.value =
                if (launcher.isInstalled) EngineStatus.Idle else EngineStatus.NotInstalled
        } finally {
            mutex.unlock()
        }
    }

    /** Must hold [mutex]. */
    private suspend fun start(): Session {
        if (!launcher.isInstalled) {
            mutableStatus.value = EngineStatus.NotInstalled
            throw EngineUnavailableException("No chess engine is installed for this device")
        }
        mutableStatus.value = EngineStatus.Starting
        val launched = try {
            launcher.launch()
        } catch (error: IOException) {
            throw fail("The engine could not be started: ${error.message}")
        }

        val started = Session(launched.transport, "UCI engine")
        session = started
        var ready = false
        try {
            val transport = started.transport
            transport.send("uci")
            await(transport) { message ->
                if (message is UciMessage.Name) started.name = message.name
                message == UciMessage.UciOk
            }
            transport.send("setoption name Threads value ${options.threads}")
            transport.send("setoption name Hash value ${options.hashMegabytes}")
            transport.send("setoption name EvalFile value ${launched.evalFile}")
            awaitReady(transport)
            ready = true
        } finally {
            if (!ready && session === started) discard()
        }
        mutableStatus.value = EngineStatus.Ready(started.name)
        return started
    }

    private suspend fun awaitReady(transport: UciTransport) {
        transport.send("isready")
        await(transport) { it == UciMessage.ReadyOk }
    }

    private suspend fun await(transport: UciTransport, done: (UciMessage) -> Boolean) {
        val answered = withTimeoutOrNull(HANDSHAKE_TIMEOUT_MILLIS) {
            while (true) {
                val line = transport.lines.receiveCatching().getOrNull() ?: return@withTimeoutOrNull false
                if (done(UciParser.parse(line))) break
            }
            true
        }
        when (answered) {
            null -> throw fail("The engine did not respond")
            false -> throw fail("The engine stopped unexpectedly")
            true -> Unit
        }
    }

    /** Stops the running search and consumes its output so the next one starts clean. */
    private suspend fun halt(current: Session) {
        current.transport.send("stop")
        val stopped = withTimeoutOrNull(STOP_TIMEOUT_MILLIS) {
            while (true) {
                val line = current.transport.lines.receiveCatching().getOrNull() ?: break
                if (UciParser.parse(line) is UciMessage.BestMove) return@withTimeoutOrNull true
            }
            false
        }
        // An engine that ignores "stop" is killed; the next search starts a new one.
        if (stopped != true) {
            discard()
            mutableStatus.value = EngineStatus.Idle
        }
    }

    private fun discard() {
        session?.transport?.close()
        session = null
    }

    private fun fail(reason: String): EngineUnavailableException {
        discard()
        mutableStatus.value = EngineStatus.Failed(reason)
        return EngineUnavailableException(reason)
    }

    /** Refuses input that is illegal or that would terminate the engine. */
    private fun validate(request: AnalysisRequest) {
        var position = Fen.parse(request.fen).getOrElse {
            throw EngineUnavailableException("Invalid position: ${it.message}")
        }
        EnginePositionCheck.problem(position)?.let {
            throw EngineUnavailableException("Stockfish cannot analyse this position. $it.")
        }
        for (move in request.moves) {
            if (move !in ChessRules.legalMoves(position)) {
                throw EngineUnavailableException("Illegal move ${move.uci} in the game history")
            }
            position = ChessRules.apply(position, move)
        }
    }

    private fun positionCommand(request: AnalysisRequest): String {
        // Re-serialised, so only a well formed single line ever reaches the engine.
        val fen = Fen.format(Fen.parse(request.fen).getOrThrow())
        val moves = request.moves.joinToString("") { " " + it.uci }
        return "position fen $fen" + if (moves.isEmpty()) "" else " moves$moves"
    }

    private fun goCommand(request: AnalysisRequest): String = buildString {
        append("go")
        request.maxDepth?.let { append(" depth ").append(it) }
        request.moveTimeMillis?.let { append(" movetime ").append(it) }
        if (request.maxDepth == null && request.moveTimeMillis == null) append(" infinite")
    }

    private fun UciMessage.Info.toVariation(): PrincipalVariation? {
        if (isBound || pv.isEmpty()) return null
        val moves = pv.map { Move.fromUci(it) ?: return null }
        return PrincipalVariation(
            multiPv = multiPv,
            depth = depth ?: return null,
            score = score ?: return null,
            moves = moves,
            nodes = nodes,
            nodesPerSecond = nodesPerSecond,
        )
    }

    private companion object {
        const val HANDSHAKE_TIMEOUT_MILLIS = 30_000L
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val STOP_RETRY_MILLIS = 500L
        const val QUIT_TIMEOUT_MILLIS = 2_000L
    }
}
