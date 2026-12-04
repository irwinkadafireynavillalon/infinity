package com.kdf.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBlack = Color(0xFF000000)
val DarkSurface = Color(0xFF0A0A0A)
val MetallicGold = Color(0xFFD4AF37)
val MetallicSilver = Color(0xFFC0C0C0)
val AlertRed = Color(0xFFFF3B30)

private val KdfColorScheme = darkColorScheme(
    primary = MetallicGold,
    secondary = MetallicSilver,
    background = ObsidianBlack,
    surface = DarkSurface,
    onPrimary = ObsidianBlack,
    onSecondary = ObsidianBlack,
    onBackground = MetallicSilver,
    onSurface = MetallicSilver,
    error = AlertRed
)

@Composable
fun KdfTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KdfColorScheme,
        content = content
    )
}
