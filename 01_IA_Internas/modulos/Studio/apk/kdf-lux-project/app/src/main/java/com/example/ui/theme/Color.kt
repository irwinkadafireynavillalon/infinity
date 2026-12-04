package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class LuxuryThemePreset(
  val id: String,
  val name: String,
  val subtitle: String,
  val primaryAccent: Color,      // Mapped to AlphaGold
  val secondaryAccent: Color,    // Mapped to CyberCyan
  val tertiaryAccent: Color,     // Mapped to ShieldGreen
  val baseSurfaceTint: Color,    // Base RGB for glass cards
  val borderBaseColor: Color     // Base RGB for filigree borders
)

val HYPER_LUX_THEME_PRESETS = listOf(
  LuxuryThemePreset(
    id = "gold_silver",
    name = "Oro Imperial & Plata A&Ω",
    subtitle = "Oro 24K, Plata Platino y Cristal Real",
    primaryAccent = Color(0xFFFFD700),
    secondaryAccent = Color(0xFFF1F5F9),
    tertiaryAccent = Color(0xFFFFDF4F),
    baseSurfaceTint = Color(0xFF0B0D13),
    borderBaseColor = Color(0xFFE2E8F0)
  ),
  LuxuryThemePreset(
    id = "platinum_diamond",
    name = "Platino Puro & Diamante",
    subtitle = "Plata Radiante, Hielo Ártico y Cromo",
    primaryAccent = Color(0xFFF8FAFC),
    secondaryAccent = Color(0xFF7DD3FC),
    tertiaryAccent = Color(0xFFE2E8F0),
    baseSurfaceTint = Color(0xFF090D16),
    borderBaseColor = Color(0xFFBAE6FD)
  ),
  LuxuryThemePreset(
    id = "rose_gold",
    name = "Oro Rosa & Champagne",
    subtitle = "Oro Rosa Imperial, Perla y Champagne",
    primaryAccent = Color(0xFFFDA4AF),
    secondaryAccent = Color(0xFFFDE68A),
    tertiaryAccent = Color(0xFFFECDD3),
    baseSurfaceTint = Color(0xFF160B11),
    borderBaseColor = Color(0xFFFDA4AF)
  ),
  LuxuryThemePreset(
    id = "emerald_gold",
    name = "Esmeralda Real & Oro 24K",
    subtitle = "Verde Esmeralda de Élite y Oro Imperial",
    primaryAccent = Color(0xFFFFD700),
    secondaryAccent = Color(0xFF34D399),
    tertiaryAccent = Color(0xFF6EE7B7),
    baseSurfaceTint = Color(0xFF071410),
    borderBaseColor = Color(0xFF6EE7B7)
  ),
  LuxuryThemePreset(
    id = "sapphire_silver",
    name = "Zafiro Astral & Plata",
    subtitle = "Azul Zafiro Luminoso y Plata Esterlina",
    primaryAccent = Color(0xFF38BDF8),
    secondaryAccent = Color(0xFFE2E8F0),
    tertiaryAccent = Color(0xFFFDE047),
    baseSurfaceTint = Color(0xFF07101E),
    borderBaseColor = Color(0xFF7DD3FC)
  ),
  LuxuryThemePreset(
    id = "ruby_bronze",
    name = "Rubí Soberano & Bronce",
    subtitle = "Carmesí Real, Oro Viejo y Obsidiana",
    primaryAccent = Color(0xFFFB7185),
    secondaryAccent = Color(0xFFFBBF24),
    tertiaryAccent = Color(0xFFFDA4AF),
    baseSurfaceTint = Color(0xFF17080C),
    borderBaseColor = Color(0xFFFBBF24)
  )
)

// Base static palette references
val LuxuryGold = Color(0xFFFFD700)
val LuxuryGoldRich = Color(0xFFFFDF4F)
val LuxuryGoldDeep = Color(0xFFD4AF37)
val PlatinumSilver = Color(0xFFF1F5F9)
val SterlingSilver = Color(0xFFE2E8F0)
val ChromeSilver = Color(0xFFCBD5E1)

val DangerRed = Color(0xFFFF4D6D)
val DangerRedDark = Color(0xFFB2102F)

// Reactive Compose-Tracked Theme & Glass Colors (Automatically recompose all screens when modified)
var AlphaGold by mutableStateOf(Color(0xFFFFD700))
var AlphaGoldDark by mutableStateOf(Color(0xFFD4AF37))
var CyberCyan by mutableStateOf(Color(0xFFF1F5F9))
var CyberCyanDark by mutableStateOf(Color(0xFFCBD5E1))
var ShieldGreen by mutableStateOf(Color(0xFFFFDF4F))
var ShieldGreenDark by mutableStateOf(Color(0xFFD4AF37))

// Crystal-Clear Glassmorphic Surfaces (Reactive to user opacity sliders)
var DeepBackground by mutableStateOf(Color(0x00000000))
var DarkSurface by mutableStateOf(Color(0x420B0D13))         // ~26% default card glass opacity
var DarkSurfaceElevated by mutableStateOf(Color(0x54141822)) // ~33% default elevated glass opacity
var DarkSurfaceBorder by mutableStateOf(Color(0xC7E2E8F0))   // ~78% default filigree border glow
var GlassBarSurface by mutableStateOf(Color(0x59080A0F))     // ~35% default top/bottom bar glass

// Typography Colors
var TextPrimary by mutableStateOf(Color(0xFFFFFFFF))
var TextSecondary by mutableStateOf(Color(0xFFF1F5F9))
var TextMuted by mutableStateOf(Color(0xFFCBD5E1))

/**
 * Centralized reactive controller for all Interface & Theme customization options.
 */
object UiThemeController {
  var selectedPresetId by mutableStateOf("gold_silver")
    private set

  // Card glass opacity: 0.05f (almost 100% transparent crystal) to 0.92f (solid)
  var cardGlassOpacity by mutableFloatStateOf(0.24f)
    private set

  // Background image visibility/clarity: 0.15f (darkened) to 1.00f (100% pure bright background image)
  var backgroundClarity by mutableFloatStateOf(0.88f)
    private set

  // Border filigree glow intensity: 0.15f to 1.00f
  var borderGlowIntensity by mutableFloatStateOf(0.78f)
    private set

  // Background image display mode: "CROP" (Pantalla Completa), "FIT" (Escudo Completo Centrado), "HALO" (Con Halo Dorado)
  var backgroundScaleMode by mutableStateOf("CROP")
    private set

  // Optional custom background image URI from gallery (null = default Royal A&Ω Shield)
  var customBackgroundUri by mutableStateOf<String?>(null)
    private set

  // Navigation style: "AUTO", "BOTTOM", "RAIL", "IMMERSIVE"
  var navigationStyle by mutableStateOf("AUTO")
    private set

  // Font & UI density scale: 0.90f (Compacto), 1.00f (Estándar), 1.12f (Amplio)
  var uiScaleMultiplier by mutableFloatStateOf(1.00f)
    private set

  // Whether to show glowing golden aura around the background shield
  var showGoldenAuraOverlay by mutableStateOf(true)
    private set

  // Floating assistant button toggle
  var isFloatingButtonEnabled by mutableStateOf(true)
    private set

  // Floating button icon type: "ROBOT", "SPARK", "BRAIN", "MIC", "GEM"
  var floatingButtonIconType by mutableStateOf("ROBOT")
    private set

  // App Icon Style: "GOLD_ROYAL", "PLATINUM_DIAMOND", "SHIELD_GUARDIAN", "CYBER_NEON"
  var appIconStyle by mutableStateOf("GOLD_ROYAL")
    private set

  // Font family type: "DEFAULT", "MONOSPACE", "SERIF", "SANS_SERIF"
  var fontFamilyType by mutableStateOf("DEFAULT")
    private set

  // Border thickness: 0.5f to 3.0f dp
  var borderWidthDp by mutableFloatStateOf(1.0f)
    private set

  // Border color preset: "GOLD", "CYAN", "EMERALD", "SILVER", "ROSE"
  var borderColorPreset by mutableStateOf("GOLD")
    private set

  // Text color preset: "WHITE", "GOLD", "CYAN", "WARM"
  var textColorPreset by mutableStateOf("WHITE")
    private set

  fun loadFromPreferences(context: Context) {
    val prefs = context.getSharedPreferences("hyperlux_ui_theme_prefs", Context.MODE_PRIVATE)
    selectedPresetId = prefs.getString("preset_id", "gold_silver") ?: "gold_silver"
    cardGlassOpacity = prefs.getFloat("card_glass_opacity", 0.24f).coerceIn(0.04f, 0.92f)
    backgroundClarity = prefs.getFloat("background_clarity", 0.88f).coerceIn(0.15f, 1.0f)
    borderGlowIntensity = prefs.getFloat("border_glow_intensity", 0.78f).coerceIn(0.15f, 1.0f)
    backgroundScaleMode = prefs.getString("background_scale_mode", "CROP") ?: "CROP"
    customBackgroundUri = prefs.getString("custom_background_uri", null)
    navigationStyle = prefs.getString("navigation_style", "AUTO") ?: "AUTO"
    uiScaleMultiplier = prefs.getFloat("ui_scale_multiplier", 1.00f).coerceIn(0.85f, 1.20f)
    showGoldenAuraOverlay = prefs.getBoolean("show_golden_aura", true)
    isFloatingButtonEnabled = prefs.getBoolean("floating_btn_enabled", true)
    floatingButtonIconType = prefs.getString("floating_btn_icon", "ROBOT") ?: "ROBOT"
    appIconStyle = prefs.getString("app_icon_style", "GOLD_ROYAL") ?: "GOLD_ROYAL"
    fontFamilyType = prefs.getString("font_family_type", "DEFAULT") ?: "DEFAULT"
    borderWidthDp = prefs.getFloat("border_width_dp", 1.0f).coerceIn(0.5f, 3.0f)
    borderColorPreset = prefs.getString("border_color_preset", "GOLD") ?: "GOLD"
    textColorPreset = prefs.getString("text_color_preset", "WHITE") ?: "WHITE"
    recomputePalette()
  }

  private fun saveToPreferences(context: Context) {
    context.getSharedPreferences("hyperlux_ui_theme_prefs", Context.MODE_PRIVATE)
      .edit()
      .putString("preset_id", selectedPresetId)
      .putFloat("card_glass_opacity", cardGlassOpacity)
      .putFloat("background_clarity", backgroundClarity)
      .putFloat("border_glow_intensity", borderGlowIntensity)
      .putString("background_scale_mode", backgroundScaleMode)
      .putString("custom_background_uri", customBackgroundUri)
      .putString("navigation_style", navigationStyle)
      .putFloat("ui_scale_multiplier", uiScaleMultiplier)
      .putBoolean("show_golden_aura", showGoldenAuraOverlay)
      .putBoolean("floating_btn_enabled", isFloatingButtonEnabled)
      .putString("floating_btn_icon", floatingButtonIconType)
      .putString("app_icon_style", appIconStyle)
      .putString("font_family_type", fontFamilyType)
      .putFloat("border_width_dp", borderWidthDp)
      .putString("border_color_preset", borderColorPreset)
      .putString("text_color_preset", textColorPreset)
      .apply()
  }

  fun selectPreset(context: Context, presetId: String) {
    selectedPresetId = presetId
    recomputePalette()
    saveToPreferences(context)
  }

  fun updateCardGlassOpacity(context: Context, opacity: Float) {
    cardGlassOpacity = opacity.coerceIn(0.04f, 0.92f)
    recomputePalette()
    saveToPreferences(context)
  }

  fun updateBackgroundClarity(context: Context, clarity: Float) {
    backgroundClarity = clarity.coerceIn(0.15f, 1.0f)
    saveToPreferences(context)
  }

  fun updateBorderGlowIntensity(context: Context, intensity: Float) {
    borderGlowIntensity = intensity.coerceIn(0.15f, 1.0f)
    recomputePalette()
    saveToPreferences(context)
  }

  fun updateBackgroundScaleMode(context: Context, mode: String) {
    backgroundScaleMode = mode
    saveToPreferences(context)
  }

  fun updateCustomBackgroundUri(context: Context, uriString: String?) {
    customBackgroundUri = uriString
    saveToPreferences(context)
  }

  fun updateNavigationStyle(context: Context, style: String) {
    navigationStyle = style
    saveToPreferences(context)
  }

  fun updateUiScaleMultiplier(context: Context, scale: Float) {
    uiScaleMultiplier = scale.coerceIn(0.85f, 1.20f)
    saveToPreferences(context)
  }

  fun updateShowGoldenAura(context: Context, show: Boolean) {
    showGoldenAuraOverlay = show
    saveToPreferences(context)
  }

  fun updateFloatingButtonEnabled(context: Context, enabled: Boolean) {
    isFloatingButtonEnabled = enabled
    saveToPreferences(context)
  }

  fun updateFloatingButtonIconType(context: Context, type: String) {
    floatingButtonIconType = type
    saveToPreferences(context)
  }

  fun updateAppIconStyle(context: Context, style: String) {
    appIconStyle = style
    saveToPreferences(context)
  }

  fun updateFontFamilyType(context: Context, fontType: String) {
    fontFamilyType = fontType
    saveToPreferences(context)
  }

  fun updateBorderWidthDp(context: Context, widthDp: Float) {
    borderWidthDp = widthDp.coerceIn(0.5f, 3.0f)
    saveToPreferences(context)
  }

  fun updateBorderColorPreset(context: Context, preset: String) {
    borderColorPreset = preset
    recomputePalette()
    saveToPreferences(context)
  }

  fun updateTextColorPreset(context: Context, preset: String) {
    textColorPreset = preset
    when (preset) {
      "GOLD" -> {
        TextPrimary = Color(0xFFFFDF4F)
        TextSecondary = Color(0xFFFFD700)
      }
      "CYAN" -> {
        TextPrimary = Color(0xFFE0F2FE)
        TextSecondary = Color(0xFF7DD3FC)
      }
      "WARM" -> {
        TextPrimary = Color(0xFFFEF3C7)
        TextSecondary = Color(0xFFFDE68A)
      }
      else -> {
        TextPrimary = Color(0xFFFFFFFF)
        TextSecondary = Color(0xFFF1F5F9)
      }
    }
    saveToPreferences(context)
  }

  fun applyQuickClarityPreset(context: Context, presetIndex: Int) {
    when (presetIndex) {
      0 -> { // Cristal Claro (Default)
        cardGlassOpacity = 0.24f
        backgroundClarity = 0.88f
        borderGlowIntensity = 0.78f
      }
      1 -> { // Vitrina Puro Escudo Ultra-Claro
        cardGlassOpacity = 0.10f
        backgroundClarity = 0.98f
        borderGlowIntensity = 0.90f
      }
      else -> { // Cristal Satinado
        cardGlassOpacity = 0.45f
        backgroundClarity = 0.72f
        borderGlowIntensity = 0.70f
      }
    }
    recomputePalette()
    saveToPreferences(context)
  }

  fun resetToDefaults(context: Context) {
    selectedPresetId = "gold_silver"
    cardGlassOpacity = 0.24f
    backgroundClarity = 0.88f
    borderGlowIntensity = 0.78f
    backgroundScaleMode = "CROP"
    customBackgroundUri = null
    navigationStyle = "AUTO"
    uiScaleMultiplier = 1.00f
    showGoldenAuraOverlay = true
    recomputePalette()
    saveToPreferences(context)
  }

  private fun recomputePalette() {
    val preset = HYPER_LUX_THEME_PRESETS.find { it.id == selectedPresetId }
      ?: HYPER_LUX_THEME_PRESETS.first()

    AlphaGold = preset.primaryAccent
    CyberCyan = preset.secondaryAccent
    ShieldGreen = preset.tertiaryAccent

    val cardAlpha = cardGlassOpacity.coerceIn(0.04f, 0.92f)
    val elevatedAlpha = (cardAlpha + 0.08f).coerceIn(0.08f, 0.96f)
    val barAlpha = (cardAlpha + 0.10f).coerceIn(0.12f, 0.95f)

    DeepBackground = Color.Transparent
    DarkSurface = preset.baseSurfaceTint.copy(alpha = cardAlpha)
    DarkSurfaceElevated = preset.baseSurfaceTint.copy(alpha = elevatedAlpha)
    GlassBarSurface = preset.baseSurfaceTint.copy(alpha = barAlpha)
    DarkSurfaceBorder = preset.borderBaseColor.copy(alpha = borderGlowIntensity.coerceIn(0.15f, 1.0f))
  }
}
