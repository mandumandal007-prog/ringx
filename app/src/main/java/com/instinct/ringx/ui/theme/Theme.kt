package com.instinct.ringx.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.instinct.ringx.data.Palette

private val RingxColors = darkColorScheme(
    primary = Color(Palette.CYAN),
    onPrimary = Color(Palette.BG),
    primaryContainer = Color(0xFF10233A),
    onPrimaryContainer = Color(Palette.CYAN),
    secondary = Color(Palette.PURPLE),
    onSecondary = Color.White,
    tertiary = Color(Palette.BLUE),
    background = Color(Palette.BG),
    onBackground = Color(Palette.TEXT),
    surface = Color(Palette.SURFACE),
    onSurface = Color(Palette.TEXT),
    surfaceVariant = Color(Palette.CARD),
    onSurfaceVariant = Color(Palette.MUTED),
    outline = Color(0xFF2A3550),
    error = Color(Palette.RED)
)

private val RingxTypography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
)

@Composable
fun RingxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RingxColors, typography = RingxTypography, content = content)
}
