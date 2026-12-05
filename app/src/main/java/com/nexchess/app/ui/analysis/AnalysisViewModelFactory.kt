package com.nexchess.app.ui.analysis

import androidx.compose.runtime.Composable
import com.nexchess.app.di.containerViewModel

/** Shared by the Analysis and Board screens. */
@Composable
fun analysisViewModel(): AnalysisViewModel = containerViewModel {
    AnalysisViewModel(
        it.positionRepository,
        it.chessEngine,
        it.settingsRepository,
        it.analysisController,
    )
}
