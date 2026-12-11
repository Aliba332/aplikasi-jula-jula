package com.julajula.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JulaJulaColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLight,
    onPrimaryContainer = EmeraldDark,
    secondary = SoftGold,
    onSecondary = TextPrimary,
    secondaryContainer = SoftGoldLight,
    onSecondaryContainer = TextPrimary,
    background = WarmBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F4F2),
    onSurfaceVariant = TextSecondary,
    error = StatusUnpaidRed,
    onError = Color.White,
    outline = DividerColor
)

@Composable
fun JulaJulaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JulaJulaColorScheme,
        content = content
    )
}
