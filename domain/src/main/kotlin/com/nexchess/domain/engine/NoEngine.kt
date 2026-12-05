package com.nexchess.domain.engine

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/** An absent engine. It never yields results. */
class NoEngine : ChessEngine {
    override val status: StateFlow<EngineStatus> =
        MutableStateFlow<EngineStatus>(EngineStatus.NotInstalled).asStateFlow()

    override fun analyze(request: AnalysisRequest): Flow<AnalysisEvent> = flow {
        throw EngineUnavailableException("No chess engine is bundled with this build")
    }

    override suspend fun shutdown() = Unit
}
