package com.nexchess.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Checks that the board is square, large enough and wholly visible without
 * scrolling on small and regular screens in both orientations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LayoutTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun regularPortrait() = checkBoards(minimum = 340.dp, landscape = false)

    @Test
    @Config(qualifiers = "w320dp-h480dp-port-mdpi")
    fun smallPortrait() = checkBoards(minimum = 260.dp, landscape = false)

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-mdpi")
    fun regularLandscape() = checkBoards(minimum = 280.dp, landscape = true)

    @Test
    @Config(qualifiers = "w568dp-h320dp-land-mdpi")
    fun smallLandscape() = checkBoards(minimum = 220.dp, landscape = true)

    private fun checkBoards(minimum: Dp, landscape: Boolean) {
        // Home shows a smaller preview by design, so it has no size minimum.
        for ((route, smallest) in listOf("home" to 150.dp, "board" to minimum, "analysis" to minimum)) {
            compose.onNodeWithTag("tab-$route").performClick()
            val board = compose.onNodeWithTag("chess-board")
            board.assertIsDisplayed()
            val bounds = board.getUnclippedBoundsInRoot()
            val root = compose.onRoot().getUnclippedBoundsInRoot()
            val width = bounds.right - bounds.left
            val height = bounds.bottom - bounds.top
            val tab = compose.onNodeWithTag("tab-home").getUnclippedBoundsInRoot()
            // The board must clear the bottom bar, or the screen edge with a side rail.
            val limit = if (landscape) root.bottom else tab.top

            assertEquals("$route board is square", width.value, height.value, 1f)
            assertTrue("$route board is only $width", width >= smallest)
            assertTrue("$route board starts above the screen", bounds.top >= 0.dp)
            assertTrue("$route board ends at ${bounds.bottom}, limit $limit", bounds.bottom <= limit)
            assertTrue("$route board is wider than the screen", bounds.right <= root.right)
            if (landscape) {
                assertTrue("$route board overlaps the rail", bounds.left >= tab.right)
            }
        }
        compose.onNodeWithTag("tab-settings").assertIsDisplayed()
    }
}
