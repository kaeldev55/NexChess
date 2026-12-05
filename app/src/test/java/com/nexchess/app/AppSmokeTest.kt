package com.nexchess.app

import android.content.ClipboardManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.nexchess.domain.chess.Position
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs the real activity on the JVM to catch start-up, navigation and input bugs. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openTab(route: String) = compose.onNodeWithTag("tab-$route").performClick()

    private fun tapSquare(name: String) =
        compose.onNodeWithTag("square-$name").performScrollTo().performClick()

    @Test
    fun everyScreenOpens() {
        compose.onNodeWithText("Chess analysis workbench").assertExists()
        openTab("board")
        compose.onNodeWithTag("move-list").assertExists()
        openTab("analysis")
        compose.onNodeWithText("Not installed").assertExists()
        openTab("history")
        compose.onNodeWithText("Nothing saved yet").assertExists()
        openTab("settings")
        compose.onNodeWithText("Appearance").assertExists()
        openTab("home")
        compose.onNodeWithText("Chess analysis workbench").assertExists()
    }

    @Test
    fun aMoveCanBePlayedAndUndone() {
        openTab("board")
        tapSquare("e2")
        tapSquare("e4")
        compose.onNodeWithTag("move-list").assertTextEquals("1. e4")
        compose.onNodeWithText("Undo").performScrollTo().performClick()
        compose.onNodeWithTag("move-list").assertTextEquals("Tap a piece, then its destination.")
    }

    @Test
    fun aLoadedPositionCanBePromoted() {
        openTab("board")
        compose.onNodeWithText("Load FEN").performScrollTo().performClick()
        compose.onNodeWithTag("fen-input").performTextInput("8/P6k/8/8/8/8/7K/8 w - - 0 1")
        compose.onNodeWithText("Load").performClick()
        tapSquare("a7")
        tapSquare("a8")
        compose.onNodeWithContentDescription("queen").performClick()
        compose.onNodeWithTag("move-list").assertTextEquals("1. a8=Q")
    }

    @Test
    fun copyingTheFenFillsTheClipboardAndConfirms() {
        openTab("analysis")
        compose.onNodeWithText("Copy FEN").performScrollTo().performClick()
        compose.onNodeWithText("Copied").assertExists()
        val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
        assertEquals(Position.START_FEN, clipboard.primaryClip?.getItemAt(0)?.text.toString())
    }

    @Test
    fun analysisLimitsCanBeChanged() {
        openTab("settings")
        compose.onNodeWithTag("multipv-value").performScrollTo()
        val before = compose.onNodeWithTag("multipv-value").text().toInt()
        compose.onNodeWithTag("multipv-less").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onNodeWithTag("multipv-value").text() == (before - 1).toString()
        }
        // Settings outlive a test, so put the value back.
        compose.onNodeWithTag("multipv-more").performClick()
        compose.waitUntil(5_000) {
            compose.onNodeWithTag("multipv-value").text() == before.toString()
        }
    }

    @Test
    fun licencesAreShown() {
        openTab("settings")
        compose.onNodeWithText("Open-source licences").performScrollTo().performClick()
        compose.onNodeWithText("under the GNU General Public License", substring = true)
            .assertExists()
    }

    private fun SemanticsNodeInteraction.text(): String =
        fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
}
