package com.nexchess.domain.overlay

enum class FloatingWindowState {
    /** This build contains no floating window. */
    NOT_IMPLEMENTED,
    PERMISSION_REQUIRED,
    HIDDEN,
    VISIBLE,
}

/**
 * Seam for a future floating analysis window. It is intended only for permitted
 * analysis and review of finished games, never for assistance during live play.
 * An Android implementation will own the overlay permission and the service.
 */
interface FloatingWindowController {
    val state: FloatingWindowState

    fun show()

    fun hide()
}
