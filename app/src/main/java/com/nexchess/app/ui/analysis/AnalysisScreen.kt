package com.nexchess.app.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.di.containerViewModel
import com.nexchess.app.ui.components.BoardPage
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.Dot
import com.nexchess.app.ui.components.FenPanel
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.app.ui.components.statusText
import com.nexchess.app.ui.theme.NotationStyle
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.engine.EngineStatus

private const val LINE_SLOTS = 3

/** Shown wherever an engine value will go. It is deliberately not a number. */
private const val NO_VALUE = "—"

@Composable
fun AnalysisRoute() {
    val viewModel = containerViewModel {
        AnalysisViewModel(it.positionRepository, it.chessEngine)
    }
    val game by viewModel.game.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()

    BoardPage(
        title = stringResource(R.string.nav_analysis),
        subtitle = statusText(game),
        board = { ChessBoard(position = game.position, modifier = it) },
    ) {
        EnginePanel(engineStatus)
        EvaluationRow()
        LinesPanel()
        FenPanel(fen = Fen.format(game.position))
    }
}

@Composable
private fun EnginePanel(status: EngineStatus) {
    val running = status is EngineStatus.Ready || status is EngineStatus.Analyzing
    Panel {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dot(active = running)
            Text(
                stringResource(R.string.analysis_engine),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            StatusChip(text = engineStatusText(status), active = running)
        }
        if (status == EngineStatus.NotInstalled) {
            Text(
                stringResource(R.string.engine_explanation),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Stays disabled until an engine exists and a search action is wired in.
        Button(
            onClick = {},
            enabled = false,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.analysis_start))
        }
    }
}

/** Reserved places for the headline results of a search. */
@Composable
private fun EvaluationRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(R.string.eval_score, R.string.eval_depth, R.string.eval_best_move).forEach { label ->
            val name = stringResource(label)
            val description = stringResource(R.string.eval_unavailable, name)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                Column(
                    Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        NO_VALUE,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(name, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun LinesPanel() {
    Panel(title = stringResource(R.string.analysis_lines)) {
        repeat(LINE_SLOTS) { index ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1}", style = NotationStyle, modifier = Modifier.width(28.dp))
                Text(
                    NO_VALUE,
                    style = NotationStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            stringResource(R.string.analysis_no_lines),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
