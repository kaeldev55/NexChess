package com.nexchess.app.ui.analysis

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.FenPanel
import com.nexchess.app.ui.components.LabelValueRow
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.ScreenColumn
import com.nexchess.app.ui.components.statusText
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.engine.EngineStatus

@Composable
fun AnalysisRoute() {
    val viewModel = containerViewModel {
        AnalysisViewModel(it.positionRepository, it.chessEngine)
    }
    val game by viewModel.game.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()

    ScreenColumn(title = stringResource(R.string.nav_analysis), subtitle = statusText(game)) {
        ChessBoard(
            position = game.position,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentWidth()
                .widthIn(max = 280.dp),
        )
        Panel {
            LabelValueRow(
                label = stringResource(R.string.analysis_engine),
                value = engineStatusText(engineStatus),
            )
            if (engineStatus == EngineStatus.NotInstalled) {
                Text(
                    stringResource(R.string.engine_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Stays disabled until an engine exists and a search action is wired in.
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.analysis_start))
            }
        }
        Panel(title = stringResource(R.string.analysis_lines)) {
            Text(
                stringResource(R.string.analysis_no_lines),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FenPanel(fen = Fen.format(game.position))
    }
}

@Composable
private fun engineStatusText(status: EngineStatus): String = when (status) {
    EngineStatus.NotInstalled -> stringResource(R.string.engine_not_installed)
    EngineStatus.Starting -> stringResource(R.string.engine_starting)
    is EngineStatus.Ready -> stringResource(R.string.engine_ready, status.name)
    is EngineStatus.Analyzing -> stringResource(R.string.engine_analyzing, status.name)
    is EngineStatus.Failed -> stringResource(R.string.engine_failed, status.reason)
}
