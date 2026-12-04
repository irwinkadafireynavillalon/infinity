package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CyberDarkColorScheme = darkColorScheme(
    primary = CyberGold,
    onPrimary = CyberDeepBlack,
    primaryContainer = CyberPurpleDark,
    onPrimaryContainer = TextWhite,
    secondary = CyberCyan,
    onSecondary = CyberDeepBlack,
    secondaryContainer = CyberBotCenter,
    onSecondaryContainer = CyberCyan,
    tertiary = CyberPurple,
    onTertiary = TextWhite,
    background = CyberDeepBlack,
    onBackground = TextWhite,
    surface = CyberSurfaceDark,
    onSurface = TextWhite,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = TextSilver,
    outline = CyberCyan,
    error = StatusOfflineRed
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = Typography,
        content = content
    )
}
