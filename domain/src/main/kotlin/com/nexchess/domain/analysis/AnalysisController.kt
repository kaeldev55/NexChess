package com.nexchess.domain.analysis

import com.nexchess.domain.chess.ChessRules
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Position
import com.nexchess.domain.chess.San
import com.nexchess.domain.engine.AnalysisEvent
import com.nexchess.domain.engine.AnalysisRequest
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.EngineUnavailableException
import com.nexchess.domain.engine.PrincipalVariation
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.settings.AnalysisLimits
import com.nexchess.domain.settings.SettingsRepository
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An engine line whose moves have been checked against the chess rules. */
data class AnalysisLine(
    val variation: PrincipalVariation,
    /** The first moves of the line in algebraic notation. */
    val san: List<String>,
) {
    val firstMove: Move get() = variation.moves.first()
}

data class AnalysisState(
    /** True while the user wants analysis; it follows the board until stopped. */
    val enabled: Boolean = false,
    val searching: Boolean = false,
    /** The position the results belong to. Never show them for another one. */
    val position: Position? = null,
    /** Best line first. */
    val lines: List<AnalysisLine> = emptyList(),
    val bestMove: Move? = null,
    val bestMoveSan: String? = null,
    val error: String? = null,
) {
    /** These results if they describe [current], otherwise only the on/off state. */
    fun forPosition(current: Position): AnalysisState =
        if (position == current) this else AnalysisState(enabled = enabled, error = error)
}

/**
 * Runs the engine on whatever is on the board while analysis is switched on.
 * A new position or new limits cancel the running search before starting another.
 */
class AnalysisController(
    private val engine: ChessEngine,
    private val positions: PositionRepository,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(AnalysisState())
    val state: StateFlow<AnalysisState> = mutableState.asStateFlow()

    /** Identifies the current search, so a cancelled one can no longer publish. */
    private val generation = AtomicLong()
    private var job: Job? = null

    @Synchronized
    fun start() {
        if (job?.isActive == true && mutableState.value.enabled) return
        job?.cancel()
        mutableState.update { it.copy(enabled = true, error = null) }
        job = scope.launch {
            val limits = settings.settings.map { it.analysis }.distinctUntilChanged()
            combine(positions.game, limits) { game, current -> game to current }
                .distinctUntilChanged()
                .collectLatest { (game, current) -> search(game, current) }
        }
    }

    /** Stops searching and keeps the latest results on screen. */
    @Synchronized
    fun stop() {
        generation.incrementAndGet()
        job?.cancel()
        job = null
        mutableState.update { it.copy(enabled = false, searching = false) }
    }

    /** Stops and also releases the engine, for when the app leaves the foreground. */
    fun release() {
        stop()
        scope.launch { engine.shutdown() }
    }

    private suspend fun search(game: Game, limits: AnalysisLimits) {
        val id = generation.incrementAndGet()
        fun publish(change: (AnalysisState) -> AnalysisState) {
            mutableState.update { if (generation.get() == id) change(it) else it }
        }

        val position = game.position
        val over = game.status.isOver
        publish { AnalysisState(enabled = true, searching = !over, position = position) }
        if (over) return

        val request = AnalysisRequest(
            fen = Fen.format(game.startPosition),
            moves = game.moves.map { it.move },
            multiPv = limits.multiPv,
            maxDepth = limits.depth,
            moveTimeMillis = limits.moveTimeSeconds * 1_000L,
        )
        try {
            engine.analyze(request).collect { event ->
                when (event) {
                    is AnalysisEvent.Line -> {
                        val line = toLine(position, event.variation) ?: return@collect
                        publish { it.withLine(line) }
                    }
                    is AnalysisEvent.Finished -> {
                        val best = event.bestMove?.takeIf { it in ChessRules.legalMoves(position) }
                        publish {
                            it.copy(
                                searching = false,
                                bestMove = best,
                                bestMoveSan = best?.let { move -> San.format(position, move) },
                            )
                        }
                    }
                }
            }
        } catch (error: EngineUnavailableException) {
            publish { it.copy(enabled = false, searching = false, error = error.message) }
        }
    }

    private fun AnalysisState.withLine(line: AnalysisLine): AnalysisState {
        val updated = (lines.filter { it.variation.multiPv != line.variation.multiPv } + line)
            .sortedBy { it.variation.multiPv }
        val best = updated.first()
        return copy(lines = updated, bestMove = best.firstMove, bestMoveSan = best.san.first())
    }

    /** Null when not even the first move is legal here. */
    private fun toLine(start: Position, variation: PrincipalVariation): AnalysisLine? {
        var position = start
        val san = mutableListOf<String>()
        for (move in variation.moves.take(MAX_SAN_PLIES)) {
            if (move !in ChessRules.legalMoves(position)) break
            san += San.format(position, move)
            position = ChessRules.apply(position, move)
        }
        return if (san.isEmpty()) null else AnalysisLine(variation, san)
    }

    private companion object {
        const val MAX_SAN_PLIES = 10
    }
}
