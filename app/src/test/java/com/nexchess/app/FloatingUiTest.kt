package com.nexchess.app

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.nexchess.app.ui.floating.FloatingAnalysisContent
import com.nexchess.app.ui.floating.FloatingUi
import com.nexchess.app.ui.theme.NexChessTheme
import com.nexchess.domain.analysis.AnalysisLine
import com.nexchess.domain.analysis.AnalysisState
import com.nexchess.domain.analysis.FloatingAnalysisModel
import com.nexchess.domain.chess.Game
import com.nexchess.domain.chess.Move
import com.nexchess.domain.engine.PrincipalVariation
import com.nexchess.domain.engine.Score
import com.nexchess.domain.overlay.FloatingLayout
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FloatingUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val game = Game()

    private fun ui(state: AnalysisState, expanded: Boolean = false) = FloatingUi(
        model = FloatingAnalysisModel.from(state, game),
        position = game.position,
        expanded = expanded,
        flipped = false,
        engineMissing = false,
        layout = FloatingLayout.compute(expanded, 400, 800),
        multiPv = 3,
    )

    private fun show(ui: FloatingUi, onToggle: () -> Unit = {}, onClose: () -> Unit = {}) {
        compose.setContent {
            NexChessTheme(darkTheme = true) {
                FloatingAnalysisContent(
                    ui = MutableStateFlow(ui),
                    onToggleAnalysis = onToggle,
                    onToggleExpanded = {},
                    onFlip = {},
                    onClose = onClose,
                    onDrag = { _, _ -> },
                )
            }
        }
    }

    @Test
    fun withoutResultsNoEvaluationOrBestMoveIsShown() {
        show(ui(AnalysisState(position = game.position)))
        compose.onNodeWithTag("floating-empty").assertIsDisplayed()
        compose.onNodeWithTag("floating-best").assertDoesNotExistCompat()
        compose.onNodeWithTag("floating-eval").assertDoesNotExistCompat()
    }

    @Test
    fun realResultsShowBestMoveEvalAndDepth() {
        val move = Move.fromUci("e2e4")!!
        val line = AnalysisLine(PrincipalVariation(1, 14, Score.Centipawns(35), listOf(move)), listOf("e4"))
        show(
            ui(
                AnalysisState(
                    enabled = true, position = game.position, lines = listOf(line),
                    bestMove = move, bestMoveSan = "e4",
                ),
            ),
        )
        compose.onNodeWithTag("floating-best").assertTextEquals("e4")
        compose.onNodeWithTag("floating-eval").assertTextEquals("+0.35")
        compose.onNodeWithTag("floating-depth").assertTextEquals("14")
        compose.onNodeWithText("Equal position").assertIsDisplayed()
    }

    @Test
    fun mateIsLabelledAsForcedMate() {
        val move = Move.fromUci("e2e4")!!
        val line = AnalysisLine(PrincipalVariation(1, 20, Score.Mate(2), listOf(move)), listOf("e4"))
        show(ui(AnalysisState(enabled = true, position = game.position, lines = listOf(line), bestMove = move, bestMoveSan = "e4")))
        compose.onNodeWithTag("floating-eval").assertTextEquals("M2")
        compose.onNodeWithTag("floating-mate").assertTextEquals("White mates in 2")
        compose.onNodeWithText("Forced mate").assertIsDisplayed()
    }

    @Test
    fun buttonsReportTheirClicks() {
        var toggled = 0
        var closed = 0
        show(ui(AnalysisState(position = game.position)), { toggled++ }, { closed++ })
        compose.onNodeWithTag("floating-toggle").performClick()
        compose.onNodeWithTag("floating-close").performClick()
        org.junit.Assert.assertEquals(1, toggled)
        org.junit.Assert.assertEquals(1, closed)
    }

    @Test
    fun expandedShowsTheBoardAndEvalBar() {
        show(ui(AnalysisState(position = game.position), expanded = true))
        compose.onNodeWithTag("chess-board").assertIsDisplayed()
        compose.onNodeWithTag("floating-evalbar").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotExistCompat() =
    assertDoesNotExist()

/** Consent: the overlay permission screen is never opened before the user has been told why. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FloatingConsentTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun enablingWithoutPermissionExplainsFirst() {
        compose.onNodeWithTag("tab-settings").performClick()
        compose.onNodeWithTag("floating-switch-row").performScrollTo().performClick()
        compose.onNodeWithText("Allow display over other apps?").assertIsDisplayed()
        compose.onNodeWithText("Not now").performClick()
        compose.onNodeWithText("Allow display over other apps?").assertDoesNotExist()
    }
}
