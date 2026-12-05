package com.nexchess.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nexchess.app.R

private val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
)

private val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)

/** For notation: FEN strings and move lists. */
val NotationStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, lineHeight = 20.sp)

private val base = Typography()

private fun TextStyle.manrope(weight: FontWeight? = null) =
    copy(fontFamily = Manrope, fontWeight = weight ?: fontWeight)

internal val NexTypography = Typography(
    displayLarge = base.displayLarge.manrope(FontWeight.Bold),
    displayMedium = base.displayMedium.manrope(FontWeight.Bold),
    displaySmall = base.displaySmall.manrope(FontWeight.Bold),
    headlineLarge = base.headlineLarge.manrope(FontWeight.Bold),
    headlineMedium = base.headlineMedium.manrope(FontWeight.Bold),
    headlineSmall = base.headlineSmall.manrope(FontWeight.SemiBold),
    titleLarge = base.titleLarge.manrope(FontWeight.SemiBold),
    titleMedium = base.titleMedium.manrope(FontWeight.SemiBold),
    titleSmall = base.titleSmall.manrope(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.manrope(),
    bodyMedium = base.bodyMedium.manrope(),
    bodySmall = base.bodySmall.manrope(),
    labelLarge = base.labelLarge.manrope(FontWeight.SemiBold),
    labelMedium = base.labelMedium.manrope(FontWeight.Medium),
    labelSmall = base.labelSmall.manrope(FontWeight.Medium),
)
