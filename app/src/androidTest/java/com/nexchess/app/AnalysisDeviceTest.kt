package com.nexchess.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The whole path on a device: tap Start, see Stockfish's results on screen. */
@RunWith(AndroidJUnit4::class)
class AnalysisDeviceTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun value(tag: String): String =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString { it.text }

    @Test
    fun analysisShowsRealResults() {
        compose.onNodeWithTag("tab-analysis").performClick()
        compose.onNodeWithText("Start analysis").performScrollTo().performClick()

        compose.waitUntil(90_000) {
            value("best-move") != "—" && value("score") != "—" && value("depth") != "—"
        }
        compose.onNodeWithTag("line-1").performScrollTo()
        compose.onNodeWithText("Stop analysis").performScrollTo().performClick()
        compose.onNodeWithText("Start analysis").assertExists()
    }
}
