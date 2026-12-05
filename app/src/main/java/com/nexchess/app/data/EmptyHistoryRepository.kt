package com.nexchess.app.data

import com.nexchess.domain.history.HistoryEntry
import com.nexchess.domain.history.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Nothing is persisted until the Room implementation exists. */
class EmptyHistoryRepository : HistoryRepository {
    override val entries: Flow<List<HistoryEntry>> = flowOf(emptyList())
}
