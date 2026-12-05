package com.nexchess.domain.engine

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface EngineStatus {
    /** No engine is bundled with this build. */
    data object NotInstalled : EngineStatus

    /** Installed but not running. */
    data object Idle : EngineStatus

    data object Starting : EngineStatus

    data class Ready(val name: String) : EngineStatus

    data class Analyzing(val name: String) : EngineStatus

    data class Failed(val reason: String) : EngineStatus
}

/**
 * Contract for a UCI-style analysis engine. Nothing above the implementation
 * needs to know how the engine is run.
 */
interface ChessEngine {
    val status: StateFlow<EngineStatus>

    /**
     * A cold flow of search results. Searches run one at a time, and cancelling
     * the collector stops the search. The flow fails with
     * [EngineUnavailableException] when no engine can run.
     */
    fun analyze(request: AnalysisRequest): Flow<AnalysisEvent>

    /** Stops any search and releases the engine. A later search starts it again. */
    suspend fun shutdown()
}

class EngineUnavailableException(message: String) : IllegalStateException(message)
