package com.nexchess.domain.history

import kotlinx.coroutines.flow.Flow

data class HistoryEntry(
    val id: Long,
    val title: String,
    val fen: String,
    val savedAtEpochMillis: Long,
)

/** Saved games and analyses. A Room implementation is planned. */
interface HistoryRepository {
    val entries: Flow<List<HistoryEntry>>
}
