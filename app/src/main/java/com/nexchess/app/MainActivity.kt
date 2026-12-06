package com.nexchess.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexchess.app.ui.navigation.NexChessApp
import com.nexchess.app.ui.theme.NexChessTheme
import com.nexchess.domain.settings.ThemeMode
import com.nexchess.domain.settings.UserSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settingsRepository = (application as NexChessApplication).container.settingsRepository

        setContent {
            val settings by settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            DisposableEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                onDispose {}
            }
            NexChessTheme(darkTheme = darkTheme) {
                NexChessApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as NexChessApplication).container.floatingWindowController.setAppVisible(true)
    }

    override fun onResume() {
        super.onResume()
        // The user may have just granted or revoked the overlay permission in settings.
        (application as NexChessApplication).container.floatingWindowController.refreshPermission()
    }

    override fun onStop() {
        super.onStop()
        // No searching in the background: it would drain the battery, and the
        // engine's memory is better returned to the system. The coordinator keeps
        // the engine while the floating window is open, because that is what the
        // user asked for, and releases it once the window closes.
        if (!isChangingConfigurations) {
            (application as NexChessApplication).container.floatingWindowController
                .setAppVisible(false)
        }
    }
}
