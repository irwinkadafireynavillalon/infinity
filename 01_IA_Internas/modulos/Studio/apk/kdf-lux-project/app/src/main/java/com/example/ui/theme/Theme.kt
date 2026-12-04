package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val currentDensity = LocalDensity.current
  val customDensity = Density(
    density = currentDensity.density,
    fontScale = currentDensity.fontScale * UiThemeController.uiScaleMultiplier
  )

  val dynamicColorScheme = darkColorScheme(
    primary = AlphaGold,
    onPrimary = Color(0xFF1C1400),
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = AlphaGold,
    secondary = CyberCyan,
    onSecondary = Color(0xFF111827),
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = CyberCyan,
    tertiary = ShieldGreen,
    onTertiary = Color(0xFF261900),
    tertiaryContainer = DarkSurfaceElevated,
    onTertiaryContainer = ShieldGreen,
    error = DangerRed,
    onError = Color.White,
    background = DeepBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = DarkSurfaceBorder
  )

  CompositionLocalProvider(LocalDensity provides customDensity) {
    MaterialTheme(
      colorScheme = dynamicColorScheme,
      typography = Typography,
      content = content
    )
  }
}
