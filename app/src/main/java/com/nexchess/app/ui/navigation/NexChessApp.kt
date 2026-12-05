package com.nexchess.app.ui.navigation

import android.content.res.Configuration
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nexchess.app.ui.analysis.AnalysisRoute
import com.nexchess.app.ui.board.BoardRoute
import com.nexchess.app.ui.history.HistoryRoute
import com.nexchess.app.ui.home.HomeRoute
import com.nexchess.app.ui.settings.SettingsRoute

private const val FADE_IN_MILLIS = 220
private const val FADE_OUT_MILLIS = 90

/** Bottom bar in portrait; a side rail in landscape, where height is scarce. */
@Composable
fun NexChessApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Destination.HOME.route
    val landscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val select: (Destination) -> Unit = { navController.openTab(it) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { if (!landscape) BottomBar(currentRoute, select) },
    ) { padding ->
        Row(Modifier.padding(padding)) {
            if (landscape) SideRail(currentRoute, select)
            NavHost(
                navController = navController,
                startDestination = Destination.HOME.route,
                modifier = Modifier.weight(1f),
                enterTransition = { fadeIn(tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS)) },
                exitTransition = { fadeOut(tween(FADE_OUT_MILLIS)) },
                popEnterTransition = { fadeIn(tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS)) },
                popExitTransition = { fadeOut(tween(FADE_OUT_MILLIS)) },
            ) {
                composable(Destination.HOME.route) {
                    HomeRoute(onOpenBoard = { select(Destination.BOARD) })
                }
                composable(Destination.BOARD.route) { BoardRoute() }
                composable(Destination.ANALYSIS.route) { AnalysisRoute() }
                composable(Destination.HISTORY.route) { HistoryRoute() }
                composable(Destination.SETTINGS.route) { SettingsRoute() }
            }
        }
    }
}

@Composable
private fun BottomBar(currentRoute: String, onSelect: (Destination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outlineVariant)
        NavigationBar(containerColor = colors.surfaceContainer, tonalElevation = 0.dp) {
            Destination.entries.forEach { destination ->
                val selected = currentRoute == destination.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(destination) },
                    icon = { DestinationIcon(destination) },
                    label = { DestinationLabel(destination, selected) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onPrimaryContainer,
                        selectedTextColor = colors.onSurface,
                        indicatorColor = colors.primaryContainer,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag("tab-${destination.route}"),
                )
            }
        }
    }
}

@Composable
private fun SideRail(currentRoute: String, onSelect: (Destination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row {
        NavigationRail(
            containerColor = colors.surfaceContainer,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.fillMaxHeight(),
        ) {
            // Scrolls on very short screens instead of clipping the last item.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Destination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelect(destination) },
                        icon = { DestinationIcon(destination) },
                        label = { DestinationLabel(destination, selected) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            indicatorColor = colors.primaryContainer,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("tab-${destination.route}"),
                    )
                }
            }
        }
        VerticalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun DestinationIcon(destination: Destination) {
    Icon(painterResource(destination.icon), contentDescription = null, Modifier.size(22.dp))
}

@Composable
private fun DestinationLabel(destination: Destination, selected: Boolean) {
    Text(
        stringResource(destination.label),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun NavHostController.openTab(destination: Destination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
