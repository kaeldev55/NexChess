package com.nexchess.app

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs the real activity on the JVM to catch start-up and navigation crashes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openTab(route: String) = compose.onNodeWithTag("tab-$route").performClick()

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
    fun aMoveCanBePlayedOnTheBoard() {
        openTab("board")
        compose.onNodeWithTag("square-e2").performScrollTo().performClick()
        compose.onNodeWithTag("square-e4").performScrollTo().performClick()
        compose.onNodeWithTag("move-list").assertTextEquals("1. e4")
    }
}
