package com.nexchess.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF8CC79A),
    onPrimary = Color(0xFF0E2616),
    primaryContainer = Color(0xFF223D2B),
    onPrimaryContainer = Color(0xFFC4E8CC),
    secondary = Color(0xFFA9BBAE),
    onSecondary = Color(0xFF17241C),
    secondaryContainer = Color(0xFF263029),
    onSecondaryContainer = Color(0xFFD3E2D7),
    background = Color(0xFF101312),
    onBackground = Color(0xFFE6EAE6),
    surface = Color(0xFF101312),
    onSurface = Color(0xFFE6EAE6),
    surfaceVariant = Color(0xFF222725),
    onSurfaceVariant = Color(0xFFA3ADA6),
    surfaceContainerLowest = Color(0xFF0C0F0E),
    surfaceContainerLow = Color(0xFF171B19),
    surfaceContainer = Color(0xFF151917),
    surfaceContainerHigh = Color(0xFF202523),
    surfaceContainerHighest = Color(0xFF282E2B),
    outline = Color(0xFF59635C),
    outlineVariant = Color(0xFF2A302D),
)

internal val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B43),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE9D4),
    onPrimaryContainer = Color(0xFF0C2615),
    secondary = Color(0xFF526357),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE7DF),
    onSecondaryContainer = Color(0xFF17241C),
    background = Color(0xFFF3F4EF),
    onBackground = Color(0xFF191C1A),
    surface = Color(0xFFF3F4EF),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = Color(0xFFE3E7E1),
    onSurfaceVariant = Color(0xFF4A534C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFBFCF9),
    surfaceContainerHigh = Color(0xFFE6E9E3),
    surfaceContainerHighest = Color(0xFFE0E4DD),
    outline = Color(0xFF727B74),
    outlineVariant = Color(0xFFD6DBD3),
)

@Immutable
data class BoardColors(
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMove: Color,
    val selected: Color,
    val selectedOutline: Color,
    val moveHint: Color,
    val check: Color,
    val whitePiece: Color,
    val whitePieceOutline: Color,
    val blackPiece: Color,
    val blackPieceOutline: Color,
)

internal val DarkBoardColors = BoardColors(
    lightSquare = Color(0xFFBFC8B8),
    darkSquare = Color(0xFF53705B),
    lastMove = Color(0x66E2D96B),
    selected = Color(0x808FE3A6),
    selectedOutline = Color(0xFFD9F5DF),
    moveHint = Color(0x73101312),
    check = Color(0xCCE0654F),
    whitePiece = Color(0xFFF4F1E6),
    whitePieceOutline = Color(0xFF1B1F1C),
    blackPiece = Color(0xFF262B28),
    blackPieceOutline = Color(0xFF0B0E0C),
)

internal val LightBoardColors = DarkBoardColors.copy(
    lightSquare = Color(0xFFE4E8D8),
    darkSquare = Color(0xFF759678),
)

val LocalBoardColors = staticCompositionLocalOf { DarkBoardColors }
