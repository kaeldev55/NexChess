package com.nexchess.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders screens to PNG files for human review. It asserts nothing about looks. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    fun portrait() {
        captureAll("portrait-dark")
        selectTheme("LIGHT")
        try {
            captureAll("portrait-light")
        } finally {
            // Settings can outlive a test within one JVM, so restore the default.
            selectTheme("DARK")
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp-port-xhdpi")
    fun smallPortrait() = captureAll("small-dark")

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscape() = captureAll("landscape-dark")

    private fun openTab(route: String) = compose.onNodeWithTag("tab-$route").performClick()

    private fun selectTheme(mode: String) {
        openTab("settings")
        compose.onNodeWithTag("theme-$mode").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithTag("theme-$mode").assertIsSelected() }.isSuccess
        }
    }

    private fun captureAll(prefix: String) {
        for (route in listOf("home", "board", "analysis", "history", "settings")) {
            openTab(route)
            capture("$prefix-$route")
        }
        // The board with a piece selected, to show the highlights.
        openTab("board")
        compose.onNodeWithTag("square-g1").performClick()
        capture("$prefix-board-selected")
        compose.onNodeWithTag("square-g1").performClick()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val directory = File("build/outputs/ui-screenshots").apply { mkdirs() }
            File(directory, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}
