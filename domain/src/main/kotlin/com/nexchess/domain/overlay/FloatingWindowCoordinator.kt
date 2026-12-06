package com.nexchess.domain.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun interface OverlayPermission {
    fun isGranted(): Boolean
}

/** Starts and stops the Android foreground service that owns the window. */
interface OverlayServiceLauncher {
    fun start()

    fun stop()
}

/**
 * The state machine behind the floating window. It never starts the service
 * twice, never starts it without the permission, and returns the engine's
 * memory once neither the app nor the overlay is on screen.
 */
class FloatingWindowCoordinator(
    private val permission: OverlayPermission,
    private val launcher: OverlayServiceLauncher,
    /** Stops any search the overlay started and releases the engine process. */
    private val releaseAnalysis: () -> Unit,
) : FloatingWindowController {
    private val mutableState = MutableStateFlow(FloatingWindowState.HIDDEN)
    override val state: StateFlow<FloatingWindowState> = mutableState.asStateFlow()

    private val mutableExpanded = MutableStateFlow(false)
    override val expanded: StateFlow<Boolean> = mutableExpanded.asStateFlow()

    private var appVisible = true

    @Synchronized
    override fun show(startExpanded: Boolean) {
        if (mutableState.value == FloatingWindowState.VISIBLE) return
        if (!permission.isGranted()) {
            mutableState.value = FloatingWindowState.PERMISSION_REQUIRED
            return
        }
        mutableExpanded.value = startExpanded
        mutableState.value = FloatingWindowState.VISIBLE
        launcher.start()
    }

    @Synchronized
    override fun hide() {
        val wasVisible = mutableState.value == FloatingWindowState.VISIBLE
        mutableState.value = FloatingWindowState.HIDDEN
        if (wasVisible) {
            launcher.stop()
            releaseIfIdle()
        }
    }

    override fun setExpanded(expanded: Boolean) {
        mutableExpanded.value = expanded
    }

    @Synchronized
    override fun onServiceStopped() {
        if (mutableState.value == FloatingWindowState.VISIBLE) {
            mutableState.value = FloatingWindowState.HIDDEN
            releaseIfIdle()
        }
    }

    @Synchronized
    override fun refreshPermission() {
        when (mutableState.value) {
            // Granted in settings: the user still has to ask again, nothing opens by itself.
            FloatingWindowState.PERMISSION_REQUIRED ->
                if (permission.isGranted()) mutableState.value = FloatingWindowState.HIDDEN
            // Revoked while showing.
            FloatingWindowState.VISIBLE -> if (!permission.isGranted()) hide()
            FloatingWindowState.HIDDEN -> Unit
        }
    }

    @Synchronized
    override fun setAppVisible(visible: Boolean) {
        appVisible = visible
        if (!visible) releaseIfIdle()
    }

    private fun releaseIfIdle() {
        if (!appVisible && mutableState.value != FloatingWindowState.VISIBLE) releaseAnalysis()
    }
}
