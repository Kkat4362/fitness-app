package com.austun.fitness.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF2596BE)
val ProteinColor = Color(0xFF4FC3F7)
val CarbColor = Color(0xFFFFB74D)
val FatColor = Color(0xFFF06292)
val GoodColor = Color(0xFF81C784)

private val Colors = darkColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0D4C63),
    onPrimaryContainer = Color(0xFFCDEFFF),
    secondary = Color(0xFF7FD1AE),
    onSecondary = Color(0xFF00382A),
    secondaryContainer = Color(0xFF1F4A3D),
    onSecondaryContainer = Color(0xFFBDF0D9),
    tertiary = Color(0xFFF2B84B),
    background = Color(0xFF0F1419),
    onBackground = Color(0xFFE2E6EA),
    surface = Color(0xFF0F1419),
    onSurface = Color(0xFFE2E6EA),
    surfaceVariant = Color(0xFF222B33),
    onSurfaceVariant = Color(0xFFAAB4BE),
    surfaceContainerLowest = Color(0xFF0A0E12),
    surfaceContainerLow = Color(0xFF151C22),
    surfaceContainer = Color(0xFF19212A),
    surfaceContainerHigh = Color(0xFF212A33),
    surfaceContainerHighest = Color(0xFF2A343E),
    outline = Color(0xFF55616C),
    outlineVariant = Color(0xFF333E48),
    error = Color(0xFFFF8A80),
)

@Composable
fun FitnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Typography(), content = content)
}
