package com.nexchess.domain.overlay

import kotlinx.coroutines.flow.StateFlow

enum class FloatingWindowState {
    /** Nothing is shown and no service runs. */
    HIDDEN,

    /** Showing was requested but the overlay permission is missing. */
    PERMISSION_REQUIRED,

    /** The overlay service was started and the window is up. */
    VISIBLE,
}

/**
 * The floating analysis window. Only ever started by an explicit user action, and
 * meant for local games, training and analysis where engine help is permitted.
 */
interface FloatingWindowController {
    val state: StateFlow<FloatingWindowState>

    /** Whether the window opens expanded; kept across service restarts so a rotation does not reset it. */
    val expanded: StateFlow<Boolean>

    /** Starts the window if the permission is held, otherwise moves to [FloatingWindowState.PERMISSION_REQUIRED]. */
    fun show(startExpanded: Boolean = false)

    /** Stops the service. */
    fun hide()

    fun setExpanded(expanded: Boolean)

    /** The service reports that it has ended for any reason, such as the notification action. */
    fun onServiceStopped()

    /** Call when returning from system settings or whenever the permission may have changed. */
    fun refreshPermission()

    /** True while NexChess itself is on screen; the engine is only kept alive for the overlay. */
    fun setAppVisible(visible: Boolean)
}
