package com.turni.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF00696B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EEEE),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF4A6363),
    secondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFB4532A),
    tertiaryContainer = Color(0xFFFFDBCC),
    background = Color(0xFFF6FAF9),
    surface = Color(0xFFF6FAF9),
    surfaceVariant = Color(0xFFDAE5E4),
    surfaceContainer = Color(0xFFEBF2F1),
    surfaceContainerLow = Color(0xFFF0F6F5),
    surfaceContainerHigh = Color(0xFFE5EDEC),
    surfaceContainerHighest = Color(0xFFDFE8E7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF80D4D5),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF004F51),
    onPrimaryContainer = Color(0xFFB8EEEE),
    secondary = Color(0xFFB0CCCB),
    secondaryContainer = Color(0xFF324B4B),
    tertiary = Color(0xFFFFB597),
    tertiaryContainer = Color(0xFF7A2E0E),
    background = Color(0xFF0F1515),
    surface = Color(0xFF0F1515),
    surfaceVariant = Color(0xFF3F4948),
    surfaceContainer = Color(0xFF1B2121),
    surfaceContainerLow = Color(0xFF171D1D),
    surfaceContainerHigh = Color(0xFF252B2B),
    surfaceContainerHighest = Color(0xFF303636),
)

@Composable
fun TurniTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
