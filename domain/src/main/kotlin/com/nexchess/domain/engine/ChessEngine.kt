package com.nexchess.domain.engine

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface EngineStatus {
    /** No engine is bundled with this build. */
    data object NotInstalled : EngineStatus

    data object Starting : EngineStatus

    data class Ready(val name: String) : EngineStatus

    data class Analyzing(val name: String) : EngineStatus

    data class Failed(val reason: String) : EngineStatus
}

/**
 * Contract for a UCI-style analysis engine. The native Stockfish adapter will
 * implement this; nothing above the data layer needs to know about JNI.
 */
interface ChessEngine {
    val status: StateFlow<EngineStatus>

    /**
     * A cold flow of search results. Cancelling the collector must stop the
     * search. The flow fails with [EngineUnavailableException] when no engine
     * can run.
     */
    fun analyze(request: AnalysisRequest): Flow<AnalysisEvent>
}

class EngineUnavailableException(message: String) : IllegalStateException(message)
