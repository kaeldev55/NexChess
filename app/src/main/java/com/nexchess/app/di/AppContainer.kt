package com.nexchess.app.di

import android.content.Context
import com.nexchess.app.data.DataStoreSettingsRepository
import com.nexchess.app.data.EmptyHistoryRepository
import com.nexchess.app.data.StockfishLauncher
import com.nexchess.app.floating.AndroidOverlayPermission
import com.nexchess.app.floating.AndroidOverlayServiceLauncher
import com.nexchess.domain.analysis.AnalysisController
import com.nexchess.domain.engine.ChessEngine
import com.nexchess.domain.history.HistoryRepository
import com.nexchess.domain.overlay.FloatingWindowController
import com.nexchess.domain.overlay.FloatingWindowCoordinator
import com.nexchess.domain.position.InMemoryPositionRepository
import com.nexchess.domain.position.PositionRepository
import com.nexchess.domain.settings.SettingsRepository
import com.nexchess.engine.EngineOptions
import com.nexchess.engine.UciEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container. Replace a binding here to plug in Stockfish,
 * Room or the floating window without touching any screen.
 */
class AppContainer(context: Context) {
    val positionRepository: PositionRepository = InMemoryPositionRepository()
    val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(context.applicationContext)
    val historyRepository: HistoryRepository = EmptyHistoryRepository()
    val chessEngine: ChessEngine = UciEngine(
        launcher = StockfishLauncher(context.applicationContext),
        // Half the cores at most: analysis should not cook the phone.
        options = EngineOptions(
            threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4),
            hashMegabytes = 32,
        ),
    )

    /** App-wide, so analysis carries on while moving between screens. */
    val analysisController = AnalysisController(
        engine = chessEngine,
        positions = positionRepository,
        settings = settingsRepository,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    /** Starts the overlay service only on an explicit request, and only with the permission. */
    val floatingWindowController: FloatingWindowController = FloatingWindowCoordinator(
        permission = AndroidOverlayPermission(context.applicationContext),
        launcher = AndroidOverlayServiceLauncher(context.applicationContext),
        releaseAnalysis = { analysisController.release() },
    )
}
