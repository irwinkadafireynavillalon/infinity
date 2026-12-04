package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Variables de color globales reactivas.
 * - La imagen de fondo y el velo transparente sobre la imagen de fondo permanecen FIJOS e INVARIABLES
 *   cuando el usuario cambia de tema.
 * - Los bordes y las letras combinan 2 colores metálicos (ejemplo: Oro con Plata).
 */

val DarkObsidian: Color
    get() = KdfThemeManager.effectiveScreenOverlayColor

val SurfaceObsidian: Color
    get() = KdfThemeManager.effectiveSurfaceColor

val SurfaceCard: Color
    get() = KdfThemeManager.effectiveSurfaceColor

val SurfaceCardElevated: Color
    get() = KdfThemeManager.effectiveSurfaceElevatedColor

val MetallicGold: Color
    get() = KdfThemeManager.effectivePrimaryMetallicColor

val LightGold: Color
    get() = KdfThemeManager.effectiveAccentMetallicColor

val DarkGold: Color
    get() = KdfThemeManager.effectivePrimaryMetallicColor.copy(alpha = 0.85f)

val GoldColor: Color
    get() = KdfThemeManager.effectiveBorderColor

val SilverPlata: Color
    get() = KdfThemeManager.effectiveSecondaryMetallicColor

val TextWhite: Color
    get() = KdfThemeManager.effectiveFontColor

val TextMuted: Color
    get() = KdfThemeManager.effectiveSecondaryMetallicColor.copy(alpha = 0.85f)

val MetallicPrimaryBrush: Brush
    get() = KdfThemeManager.effectiveMetallicBrush

val MetallicBorderBrush: Brush
    get() = KdfThemeManager.effectiveBorderBrush

val DualMetallicBorderBrush: Brush
    get() = KdfThemeManager.effectiveDualBorderBrush

val DualMetallicTextBrush: Brush
    get() = KdfThemeManager.effectiveDualTextBrush

val DualMetallicBorderStroke: BorderStroke
    get() = KdfThemeManager.dualBorderStroke()

val NeonGreen = Color(0xFF00FF7F)
val NeonRed = Color(0xFFFF3B30)
val NeonBlue = Color(0xFF00C7FF)
CrimsonRed = Color(0xFFFF2A4B)
val CyberCyan = Color(0xFF00F0FF)

// ==========================================
// PALETA COMPLETA KDF-TOOLS & CYBERPUNK 3D
// ==========================================
val KdfGold = Color(0xFFFFD700)
val KdfGoldDeep = Color(0xFFD4AF37)
val KdfGoldLight = Color(0xFFFFE875)
val KdfGoldMuted = Color(0xFF8C7322)

val KdfSilver = Color(0xFFD8DEE9)
val KdfSilverBright = Color(0xFFF1F5F9)
val KdfSilverMetallic = Color(0xFFA8B2C1)
val KdfSilverDark = Color(0xFF4C566A)

val KdfBlack = Color(0xFF07070B)
val KdfObsidian = Color(0xFF0F0E17)
val KdfCarbonSurface = Color(0xFF171524)
val KdfCardSurface = Color(0xFF1E1B2E)

val MewtwoPurple = Color(0xFF9B5DE5)
val MewtwoPurpleBright = Color(0xFFC77DFF)
val MewtwoPurpleDeep = Color(0xFF3C1E6E)
val MewtwoPurpleDark = Color(0xFF1F1138)

val KdfWhite = Color(0xFFFAFAFC)
val KdfSuccess = Color(0xFF10B981)
val KdfWarning = Color(0xFFF59E0B)
val KdfDanger = Color(0xFFEF4444)

// Acentos Super LuX AO
val CyberDeepBlack = Color(0xFF07070C)
val CyberSurfaceDark = Color(0xFF10121C)
val CyberSurfaceElevated = Color(0xFF171926)
val CyberHeaderBg = Color(0xFF0B0D16)
val CyberGold = Color(0xFFFFD700)
val CyberGoldLight = Color(0xFFFFE57F)
val CyberGoldDark = Color(0xFFC5A000)
val CyberPurple = Color(0xFF9C27B0)
val CyberPurpleDark = Color(0xFF2A0845)
val CyberPurpleMid = Color(0xFF64147D)
val CyberBotStart = Color(0xFF121422)
val CyberBotCenter = Color(0xFF181C30)
val CyberBotEnd = Color(0xFF0F111E)
val StatusOnlineGreen = Color(0xFF00E676)
val StatusOfflineRed = Color(0xFFFF1744)
val StatusProbingGold = Color(0xFFFFD600)

