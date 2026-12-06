package com.nexchess.domain.overlay

data class ScreenInsets(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0)

data class OverlayPosition(val x: Int, val y: Int)

/** Keeps the floating window inside the usable screen, whatever the rotation or insets. */
object OverlayPlacement {
    fun clamp(
        position: OverlayPosition,
        windowWidth: Int,
        windowHeight: Int,
        screenWidth: Int,
        screenHeight: Int,
        insets: ScreenInsets = ScreenInsets(),
    ): OverlayPosition {
        val minX = insets.left
        val minY = insets.top
        // A window larger than the usable area is pinned to its top-left corner.
        val maxX = maxOf(minX, screenWidth - insets.right - windowWidth)
        val maxY = maxOf(minY, screenHeight - insets.bottom - windowHeight)
        return OverlayPosition(position.x.coerceIn(minX, maxX), position.y.coerceIn(minY, maxY))
    }

    /** A first position: top-right, just below the status bar. */
    fun initial(windowWidth: Int, screenWidth: Int, insets: ScreenInsets, margin: Int) =
        OverlayPosition(
            x = maxOf(insets.left, screenWidth - insets.right - windowWidth - margin),
            y = insets.top + margin,
        )
}
