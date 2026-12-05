package com.nexchess.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.nexchess.app.R

enum class Destination(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    HOME("home", R.string.nav_home, R.drawable.ic_home),
    BOARD("board", R.string.nav_board, R.drawable.ic_board),
    ANALYSIS("analysis", R.string.nav_analysis, R.drawable.ic_analysis),
    HISTORY("history", R.string.nav_history, R.drawable.ic_history),
    SETTINGS("settings", R.string.nav_settings, R.drawable.ic_settings),
}
