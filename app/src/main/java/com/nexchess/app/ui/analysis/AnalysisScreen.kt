package com.nexchess.app.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.R
import com.nexchess.app.ui.components.BoardPage
import com.nexchess.app.ui.components.ChessBoard
import com.nexchess.app.ui.components.Dot
import com.nexchess.app.ui.components.FenPanel
import com.nexchess.app.ui.components.Panel
import com.nexchess.app.ui.components.StatusChip
import com.nexchess.app.ui.components.engineStatusText
import com.nexchess.app.ui.components.statusText
import com.nexchess.app.ui.theme.NotationStyle
import com.nexchess.domain.analysis.AnalysisLine
import com.nexchess.domain.analysis.analysisArrows
import com.nexchess.domain.analysis.AnalysisState
import com.nexchess.domain.chess.Fen
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.PieceColor
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.engine.ScoreText
import com.nexchess.domain.settings.AnalysisLimits

/** Shown wherever there is no engine value. It is deliberately not a number. */
private const val NO_VALUE = "—"

@Composable
fun AnalysisRoute() {
    val viewModel = analysisViewModel()
    val game by viewModel.game.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val rawAnalysis by viewModel.analysis.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // Results for an earlier position are never shown against this one.
    val analysis = rawAnalysis.forPosition(game.position)
    val best = analysis.bestMove

    BoardPage(
        title = stringResource(R.string.nav_analysis),
        subtitle = statusText(game),
        board = { modifier ->
            ChessBoard(
                position = game.position,
                modifier = modifier,
                highlighted = best?.let { setOf(it.from, it.to) }.orEmpty(),
                arrows = if (settings.showEngineArrows) {
                    analysisArrows(analysis, settings.floating.showAlternativeArrows)
                } else {
                    emptyList()
                },
            )
        },
    ) {
        EnginePanel(
            status = engineStatus,
            analysis = analysis,
            game = game,
            limits = settings.analysis,
            onStart = viewModel::start,
            onStop = viewModel::stop,
        )
        EvaluationRow(analysis, game.position.sideToMove)
        LinesPanel(analysis, game, settings.analysis.multiPv)
        FenPanel(fen = Fen.format(game.position))
        PositionInputPanel(
            currentFen = viewModel::currentFen,
            onSubmit = viewModel::submitFen,
        )
    }
}

@Composable
private fun EnginePanel(
    status: EngineStatus,
    analysis: AnalysisState,
    game: Game,
    limits: AnalysisLimits,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val running = status is EngineStatus.Ready || status is EngineStatus.Analyzing
    val installed = status != EngineStatus.NotInstalled
    Panel {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dot(active = analysis.searching)
            Text(
                stringResource(R.string.analysis_engine),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            StatusChip(text = engineStatusText(status), active = running)
        }
        Text(
            text = when {
                !installed -> stringResource(R.string.engine_missing)
                game.status.isOver -> stringResource(R.string.analysis_game_over)
                else -> stringResource(
                    R.string.analysis_limits,
                    limits.depth,
                    limits.multiPv,
                    limits.moveTimeSeconds,
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        analysis.error?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = if (analysis.enabled) onStop else onStart,
            enabled = installed,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (analysis.enabled) R.string.analysis_stop else R.string.analysis_start,
                ),
            )
        }
    }
}

/** Headline results of the search. The score is from White's point of view. */
@Composable
private fun EvaluationRow(analysis: AnalysisState, sideToMove: PieceColor) {
    val top = analysis.lines.firstOrNull()?.variation
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EvaluationTile(
            label = stringResource(R.string.eval_score),
            value = top?.let { ScoreText.format(it.score, sideToMove) },
            tag = "score",
            modifier = Modifier.weight(1f),
        )
        EvaluationTile(
            label = stringResource(R.string.eval_depth),
            value = top?.depth?.toString(),
            tag = "depth",
            modifier = Modifier.weight(1f),
        )
        EvaluationTile(
            label = stringResource(R.string.eval_best_move),
            value = analysis.bestMoveSan,
            tag = "best-move",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EvaluationTile(label: String, value: String?, tag: String, modifier: Modifier) {
    val description = if (value == null) {
        stringResource(R.string.eval_unavailable, label)
    } else {
        "$label: $value"
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
    ) {
        Column(
            Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value ?: NO_VALUE,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                modifier = Modifier.testTag(tag),
            )
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun LinesPanel(analysis: AnalysisState, game: Game, slots: Int) {
    Panel(title = stringResource(R.string.analysis_lines)) {
        repeat(slots) { index ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LineRow(index + 1, analysis.lines.getOrNull(index), game)
        }
        val speed = analysis.lines.firstOrNull()?.variation?.nodesPerSecond
        Text(
            text = when {
                analysis.lines.isEmpty() -> stringResource(R.string.analysis_no_lines)
                speed != null -> stringResource(R.string.analysis_speed, (speed / 1_000).toInt())
                else -> stringResource(R.string.analysis_perspective)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LineRow(rank: Int, line: AnalysisLine?, game: Game) {
    Row(
        Modifier.fillMaxWidth().testTag("line-$rank"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("$rank", style = NotationStyle, modifier = Modifier.width(16.dp))
        Text(
            text = line?.let { ScoreText.format(it.variation.score, game.position.sideToMove) }
                ?: NO_VALUE,
            style = NotationStyle,
            fontWeight = FontWeight.SemiBold,
            color = if (rank == 1) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.widthIn(min = 52.dp),
        )
        Text(
            text = line?.let { numbered(it.san, game) }.orEmpty(),
            style = NotationStyle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Numbers a principal variation from the current move, e.g. "3... a6 4. Ba4". */
private fun numbered(san: List<String>, game: Game): String = buildString {
    var number = game.position.fullmoveNumber
    var white = game.position.sideToMove == PieceColor.WHITE
    san.forEachIndexed { index, move ->
        if (white) {
            append(number).append(". ")
        } else if (index == 0) {
            append(number).append("... ")
        }
        append(move).append(' ')
        if (!white) number++
        white = !white
    }
}.trim()
