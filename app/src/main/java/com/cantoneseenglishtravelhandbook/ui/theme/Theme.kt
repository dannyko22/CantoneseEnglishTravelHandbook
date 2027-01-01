package com.cantoneseenglishtravelhandbook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DeepIndigo = Color(0xFF283C94)
val CantoneseCrimson = Color(0xFFB3261E)
val PronunciationBlue = Color(0xFF1557B0)

private val LightColors = lightColorScheme(
    primary = DeepIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7FA),
    onPrimaryContainer = Color(0xFF101D5A),
    secondary = CantoneseCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E1),
    onSecondaryContainer = Color(0xFF5C0C08),
    tertiary = PronunciationBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE1EEFF),
    onTertiaryContainer = Color(0xFF0A2E66),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF1A1C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C24),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0F2F8),
    surfaceVariant = Color(0xFFE5E8F2),
    onSurfaceVariant = Color(0xFF474A59),
    outlineVariant = Color(0xFFD5D9E6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBAC6FF),
    onPrimary = Color(0xFF0D2070),
    primaryContainer = Color(0xFF203180),
    onPrimaryContainer = Color(0xFFE3E7FA),
    secondary = Color(0xFFFFB4AB),
    onSecondary = Color(0xFF690005),
    secondaryContainer = Color(0xFF8C1D18),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFFA8C8FF),
    onTertiary = Color(0xFF002E6B),
    tertiaryContainer = Color(0xFF0D4494),
    onTertiaryContainer = Color(0xFFD6E3FF),
    background = Color(0xFF111319),
    onBackground = Color(0xFFE6E8F0),
    surface = Color(0xFF1A1C24),
    onSurface = Color(0xFFE6E8F0),
    surfaceContainerLow = Color(0xFF1E212B),
    surfaceContainer = Color(0xFF232632),
    surfaceVariant = Color(0xFF2D3140),
    onSurfaceVariant = Color(0xFFC2C6D6),
    outlineVariant = Color(0xFF3A3F52),
)

@Composable
fun CantoneseSpeakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = CantoneseSpeakTypography,
        content = content,
    )
}
