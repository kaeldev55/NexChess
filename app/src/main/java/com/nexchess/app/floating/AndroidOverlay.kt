package com.nexchess.app.floating

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.nexchess.domain.overlay.OverlayPermission
import com.nexchess.domain.overlay.OverlayServiceLauncher

/** Whether the user has allowed NexChess to display over other apps. */
class AndroidOverlayPermission(private val context: Context) : OverlayPermission {
    override fun isGranted(): Boolean = Settings.canDrawOverlays(context)
}

/** Starts and stops [FloatingAnalysisService]. Only called after an explicit user request. */
class AndroidOverlayServiceLauncher(private val context: Context) : OverlayServiceLauncher {
    override fun start() {
        ContextCompat.startForegroundService(context, Intent(context, FloatingAnalysisService::class.java))
    }

    override fun stop() {
        context.stopService(Intent(context, FloatingAnalysisService::class.java))
    }
}

/** The system screen where the user grants the overlay permission for this app. */
fun overlayPermissionIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
