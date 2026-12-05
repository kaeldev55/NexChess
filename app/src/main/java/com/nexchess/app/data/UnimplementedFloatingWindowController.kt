package com.nexchess.app.data

import com.nexchess.domain.overlay.FloatingWindowController
import com.nexchess.domain.overlay.FloatingWindowState

/** Reports that no floating window exists; show and hide deliberately do nothing. */
class UnimplementedFloatingWindowController : FloatingWindowController {
    override val state: FloatingWindowState = FloatingWindowState.NOT_IMPLEMENTED

    override fun show() = Unit

    override fun hide() = Unit
}
