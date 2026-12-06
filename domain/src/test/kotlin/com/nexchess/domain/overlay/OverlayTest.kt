package com.nexchess.domain.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayPlacementTest {
    private val insets = ScreenInsets(left = 0, top = 80, right = 0, bottom = 100)

    @Test
    fun insideStaysPut() {
        assertEquals(
            OverlayPosition(50, 200),
            OverlayPlacement.clamp(OverlayPosition(50, 200), 300, 150, 1080, 2400, insets),
        )
    }

    @Test
    fun clampsToEveryEdgeAndRespectsInsets() {
        val p = { x: Int, y: Int -> OverlayPlacement.clamp(OverlayPosition(x, y), 300, 150, 1080, 2400, insets) }
        assertEquals(OverlayPosition(0, 80), p(-500, -500))
        assertEquals(OverlayPosition(780, 2150), p(5000, 5000))
    }

    @Test
    fun rotationShrinksTheRangeAndKeepsTheWindowOnScreen() {
        val landscape = OverlayPlacement.clamp(OverlayPosition(780, 2150), 300, 150, 2400, 1080, insets)
        assertEquals(OverlayPosition(780, 830), landscape)
    }

    @Test
    fun oversizedWindowIsPinnedToTheTopLeft() {
        assertEquals(
            OverlayPosition(0, 80),
            OverlayPlacement.clamp(OverlayPosition(100, 100), 2000, 3000, 1080, 2400, insets),
        )
    }

    @Test
    fun initialPositionIsTopRightBelowTheStatusBar() {
        assertEquals(OverlayPosition(740, 120), OverlayPlacement.initial(300, 1080, insets, 40))
    }
}

private class FakePermission(var granted: Boolean) : OverlayPermission {
    override fun isGranted() = granted
}

private class FakeLauncher : OverlayServiceLauncher {
    var starts = 0
    var stops = 0
    override fun start() { starts++ }
    override fun stop() { stops++ }
}

class FloatingWindowCoordinatorTest {
    private val permission = FakePermission(granted = true)
    private val launcher = FakeLauncher()
    private var releases = 0
    private val controller = FloatingWindowCoordinator(permission, launcher) { releases++ }

    @Test
    fun startsHidden() {
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
        assertEquals(0, launcher.starts)
    }

    @Test
    fun withoutPermissionItAsksAndNeverStartsTheService() {
        permission.granted = false
        controller.show()
        assertEquals(FloatingWindowState.PERMISSION_REQUIRED, controller.state.value)
        assertEquals(0, launcher.starts)
    }

    @Test
    fun grantingThePermissionDoesNotOpenTheWindowByItself() {
        permission.granted = false
        controller.show()
        permission.granted = true
        controller.refreshPermission()
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
        assertEquals(0, launcher.starts)
        controller.show()
        assertEquals(FloatingWindowState.VISIBLE, controller.state.value)
        assertEquals(1, launcher.starts)
    }

    @Test
    fun repeatedShowStartsOneService() {
        repeat(3) { controller.show() }
        assertEquals(1, launcher.starts)
    }

    @Test
    fun hideStopsTheServiceOnce() {
        controller.show()
        controller.hide()
        controller.hide()
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
        assertEquals(1, launcher.stops)
    }

    @Test
    fun repeatedStartStopCyclesStayConsistent() {
        repeat(5) { controller.show(); controller.hide() }
        assertEquals(5, launcher.starts)
        assertEquals(5, launcher.stops)
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
    }

    @Test
    fun revocationWhileVisibleStopsTheService() {
        controller.show()
        permission.granted = false
        controller.refreshPermission()
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
        assertEquals(1, launcher.stops)
    }

    @Test
    fun serviceStoppingByItselfReturnsToHidden() {
        controller.show()
        controller.onServiceStopped()
        assertEquals(FloatingWindowState.HIDDEN, controller.state.value)
        assertEquals(0, launcher.stops)
    }

    @Test
    fun expandedStateSurvivesAndIsSetOnShow() {
        controller.show(startExpanded = true)
        assertEquals(true, controller.expanded.value)
        controller.setExpanded(false)
        assertEquals(false, controller.expanded.value)
    }

    @Test
    fun engineIsKeptWhileTheOverlayIsVisibleEvenIfTheAppLeaves() {
        controller.show()
        controller.setAppVisible(false)
        assertEquals(0, releases)
    }

    @Test
    fun engineIsReleasedWhenTheOverlayClosesWhileTheAppIsAway() {
        controller.show()
        controller.setAppVisible(false)
        controller.hide()
        assertEquals(1, releases)
    }

    @Test
    fun engineIsReleasedWhenTheAppLeavesWithoutAnOverlay() {
        controller.setAppVisible(false)
        assertEquals(1, releases)
    }

    @Test
    fun closingWhileTheAppIsVisibleKeepsTheEngine() {
        controller.show()
        controller.hide()
        assertEquals(0, releases)
    }
}

class FloatingLayoutTest {
    @Test
    fun compactIsNarrowAndHasNoBoard() {
        val spec = FloatingLayout.compute(expanded = false, usableWidthDp = 400, usableHeightDp = 800)
        assertEquals(FloatingLayout.COMPACT_WIDTH_DP, spec.windowWidthDp)
        assertEquals(0, spec.boardDp)
    }

    @Test
    fun compactFitsOnAVeryNarrowScreen() {
        assertEquals(224, FloatingLayout.compute(false, 240, 500).windowWidthDp)
    }

    @Test
    fun expandedPortraitFillsTheWidthUpToTheMaximum() {
        val phone = FloatingLayout.compute(true, 392, 800)
        assertEquals(360, phone.windowWidthDp)
        assertEquals(336, phone.boardDp)
        assertEquals(false, phone.sideBySide)
        val small = FloatingLayout.compute(true, 320, 700)
        assertEquals(304, small.windowWidthDp)
    }

    @Test
    fun expandedPortraitShrinksTheBoardOnShortScreens() {
        val spec = FloatingLayout.compute(true, 392, 520)
        assertEquals(260, spec.boardDp)
    }

    @Test
    fun expandedLandscapeSitsBesideTheInformationAndFitsTheHeight() {
        val spec = FloatingLayout.compute(true, 800, 360)
        assertEquals(true, spec.sideBySide)
        assertEquals(260, spec.boardDp) // capped
        assertTrue(spec.windowWidthDp <= 800 - 16)
        assertEquals(300 - 16 - 76, FloatingLayout.compute(true, 800, 300).boardDp)
    }
}
