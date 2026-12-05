package com.nexchess.app.di

import android.content.Context
import com.nexchess.app.data.DataStoreSettingsRepository
import com.nexchess.app.data.EmptyHistoryRepository
import com.nexchess.app.data.UnimplementedFloatingWindowController
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.engine.NoEngine
import com.nexchess.domain.history.HistoryRepository
import com.nexchess.domain.overlay.FloatingWindowController
import com.nexchess.domain.position.InMemoryPositionRepository
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.settings.SettingsRepository

/**
 * Manual dependency container. Replace a binding here to plug in Stockfish,
 * Room or the floating window without touching any screen.
 */
class AppContainer(context: Context) {
    val positionRepository: PositionRepository = InMemoryPositionRepository()
    val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(context.applicationContext)
    val historyRepository: HistoryRepository = EmptyHistoryRepository()
    val chessEngine: ChessEngine = NoEngine()
    val floatingWindowController: FloatingWindowController = UnimplementedFloatingWindowController()
}
