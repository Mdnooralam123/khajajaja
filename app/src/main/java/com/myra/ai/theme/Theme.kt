package com.myra.ai.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MyraColors {
    val Background = Color(0xFF05060A)
    val Surface = Color(0xFF0E1322)
    val Card = Color(0xFF151C30)
    val CardBorder = Color(0xFF232C45)
    val Crimson = Color(0xFFE11D48)
    val Purple = Color(0xFF7C3AED)
    val Turquoise = Color(0xFF2DD4BF)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextMuted = Color(0xFF9AA3B8)
    val Warning = Color(0xFFF59E0B)
}

private val MyraDarkScheme = darkColorScheme(
    primary = MyraColors.Crimson,
    onPrimary = Color.White,
    secondary = MyraColors.Purple,
    tertiary = MyraColors.Turquoise,
    background = MyraColors.Background,
    onBackground = MyraColors.TextPrimary,
    surface = MyraColors.Surface,
    onSurface = MyraColors.TextPrimary,
    surfaceVariant = MyraColors.Card,
    onSurfaceVariant = MyraColors.TextMuted,
    outline = MyraColors.CardBorder,
)

/** Dark theme only in this build. A light scheme is not included yet. */
@Composable
fun MyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MyraDarkScheme, content = content)
}
