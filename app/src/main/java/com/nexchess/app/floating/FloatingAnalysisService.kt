package com.nexchess.app.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.nexchess.app.MainActivity
import com.nexchess.app.NexChessApplication
import com.nexchess.app.R
import com.nexchess.app.ui.floating.FloatingAnalysisContent
import com.nexchess.app.ui.floating.FloatingUi
import com.nexchess.app.ui.theme.NexChessTheme
import com.nexchess.domain.analysis.FloatingAnalysisModel
import com.nexchess.domain.engine.EngineStatus
import com.nexchess.domain.overlay.FloatingLayout
import com.nexchess.domain.overlay.OverlayPlacement
import com.nexchess.domain.overlay.OverlayPosition
import com.nexchess.domain.overlay.ScreenInsets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Owns the floating window. It is a foreground service so the system keeps it alive
 * with a visible notification, and it is only ever started by the user. It reuses the
 * app-wide analysis controller, so there is still exactly one engine process.
 */
class FloatingAnalysisService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private val owner = OverlayLifecycleOwner()
    private var view: ComposeView? = null
    private var params: WindowManager.LayoutParams? = null
    private var position = OverlayPosition(0, 0)
    private var placed = false
    private val flipped = MutableStateFlow(false)
    private val ui = MutableStateFlow<FloatingUi?>(null)

    private val container get() = (application as NexChessApplication).container

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        // Promote to foreground straight away: a service started with
        // startForegroundService must do so, even if it is stopped a moment later.
        startAsForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when {
            intent?.action == ACTION_STOP -> {
                container.floatingWindowController.hide()
                stopSelf()
            }
            // Permission revoked between the request and now: show nothing.
            !Settings.canDrawOverlays(this) -> {
                container.floatingWindowController.onServiceStopped()
                stopSelf()
            }
            view == null -> showWindow()
        }
        // Never restarted by the system: the window only exists when the user asked for it.
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showWindow() {
        val controller = container.floatingWindowController
        val analysis = container.analysisController
        val engine = container.chessEngine

        owner.create()
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            owner.attachTo(this)
            setContent {
                NexChessTheme(darkTheme = true) {
                    FloatingAnalysisContent(
                        ui = ui,
                        onToggleAnalysis = { if (analysis.state.value.enabled) analysis.stop() else analysis.start() },
                        onToggleExpanded = { controller.setExpanded(!controller.expanded.value) },
                        onFlip = { flipped.value = !flipped.value },
                        onClose = { controller.hide() },
                        onDrag = ::dragBy,
                    )
                }
            }
        }
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Not focusable: the window never takes the keyboard from the app underneath.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START }

        view = composeView
        params = layoutParams
        owner.resume()

        combine(
            container.positionRepository.game,
            analysis.state,
            container.settingsRepository.settings,
            controller.expanded,
            flipped,
        ) { game, state, settings, expanded, flip ->
            FloatingUi(
                model = FloatingAnalysisModel.from(
                    state = state,
                    game = game,
                    showArrows = settings.showEngineArrows,
                    showAlternatives = settings.floating.showAlternativeArrows,
                ),
                position = game.position,
                expanded = expanded,
                flipped = flip,
                engineMissing = engine.status.value == EngineStatus.NotInstalled,
                layout = layoutFor(expanded),
                multiPv = settings.analysis.multiPv,
            )
        }.onEach {
            ui.value = it
            applyLayout()
        }.launchIn(scope)

        try {
            windowManager.addView(composeView, layoutParams)
        } catch (error: RuntimeException) {
            // For example a revoked permission or a window that cannot be added.
            view = null
            container.floatingWindowController.onServiceStopped()
            stopSelf()
        }
    }

    // --- placement ---------------------------------------------------------------

    private fun density() = resources.displayMetrics.density

    private fun screenSizePx(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= 30) {
            val bounds = windowManager.currentWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        @Suppress("DEPRECATION")
        val metrics = DisplayMetrics().also { windowManager.defaultDisplay.getRealMetrics(it) }
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun insets(): ScreenInsets {
        if (Build.VERSION.SDK_INT >= 30) {
            val i = windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout(),
            )
            return ScreenInsets(i.left, i.top, i.right, i.bottom)
        }
        val statusBar = resources.getIdentifier("status_bar_height", "dimen", "android")
            .takeIf { it > 0 }?.let { resources.getDimensionPixelSize(it) } ?: 0
        return ScreenInsets(top = statusBar)
    }

    private fun layoutFor(expanded: Boolean) = FloatingLayout.compute(
        expanded = expanded,
        usableWidthDp = ((screenSizePx().first - insets().left - insets().right) / density()).toInt(),
        usableHeightDp = ((screenSizePx().second - insets().top - insets().bottom) / density()).toInt(),
    )

    private fun dragBy(dx: Float, dy: Float) {
        position = OverlayPosition(position.x + dx.toInt(), position.y + dy.toInt())
        applyLayout()
    }

    /** Clamps to the screen after every drag, resize, rotation or content change. */
    private fun applyLayout() {
        val v = view ?: return
        val p = params ?: return
        val (screenW, screenH) = screenSizePx()
        val insets = insets()
        val widthPx = (ui.value?.layout?.windowWidthDp ?: FloatingLayout.COMPACT_WIDTH_DP)
            .let { (it * density()).toInt() }
        if (!placed) {
            position = OverlayPlacement.initial(widthPx, screenW, insets, (16 * density()).toInt())
            placed = true
        }
        val height = if (v.height > 0) v.height else (160 * density()).toInt()
        val clamped = OverlayPlacement.clamp(position, widthPx, height, screenW, screenH, insets)
        position = clamped
        p.width = widthPx
        p.x = clamped.x
        p.y = clamped.y
        if (v.isAttachedToWindow) windowManager.updateViewLayout(v, p)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation: recompute the layout and pull the window back on screen.
        ui.value = ui.value?.copy(layout = layoutFor(ui.value?.expanded ?: false))
        applyLayout()
    }

    // --- shutdown ----------------------------------------------------------------

    override fun onDestroy() {
        scope.cancel()
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
        params = null
        owner.destroy()
        // Idempotent: also covers the system killing or stopping the service.
        container.floatingWindowController.onServiceStopped()
        super.onDestroy()
    }

    // --- notification ------------------------------------------------------------

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.floating_channel), NotificationManager.IMPORTANCE_LOW),
        )
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingAnalysisService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_knight)
            .setContentTitle(getString(R.string.floating_notification_title))
            .setContentText(getString(R.string.floating_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.floating_action_open), open)
            .addAction(0, getString(R.string.floating_action_stop), stop)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.nexchess.app.action.STOP_FLOATING"
        private const val CHANNEL_ID = "floating_analysis"
        private const val NOTIFICATION_ID = 1001
    }
}
