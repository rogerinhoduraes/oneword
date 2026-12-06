package com.oneword.rsvp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Vermelho do ponto de foco, o mesmo do ícone. */
val FocalRed = Color(0xFFE8373A)
private val Navy = Color(0xFF16294D)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DB5E8),
    onPrimary = Color(0xFF0A1530),
    secondary = FocalRed,
    background = Color(0xFF060B16),
    surface = Color(0xFF0C1426),
    surfaceVariant = Color(0xFF1A2440),
)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    secondary = FocalRed,
)

@Composable
fun OneWordTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
