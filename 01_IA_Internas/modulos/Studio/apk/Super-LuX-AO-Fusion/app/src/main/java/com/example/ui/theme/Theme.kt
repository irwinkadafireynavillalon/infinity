package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R

/**
 * Modos de Combinación Bicolor para Bordes y Letras en KDF-Studio:
 * 1. DARK_GOLD_METALLIC: Oro con Plata (#FFD700 + #E2E8F0) en bordes y letras.
 * 2. LIGHT_SILVER_METALLIC: Plata con Oro (#E2E8F0 + #FFD700) en bordes y letras.
 * 3. THEME_METALLIC: Combinación de los 2 colores propios del tema activo en bordes y letras.
 *
 * IMPORTANTE: Ni el color de la imagen de fondo ni el color del transparente sobre la imagen
 * de fondo cambian al cambiar de tema.
 */
enum class KdfCssPaletteMode(val cssId: String, val displayName: String) {
    DARK_GOLD_METALLIC(
        cssId = "oro-con-plata",
        displayName = "Bordes y Letras: Oro con Plata (#FFD700 + #E2E8F0)"
    ),
    LIGHT_SILVER_METALLIC(
        cssId = "plata-con-oro",
        displayName = "Bordes y Letras: Plata con Oro (#E2E8F0 + #FFD700)"
    ),
    THEME_METALLIC(
        cssId = "bicolor-tema-activo",
        displayName = "Bordes y Letras: Combinación de 2 Colores del Tema"
    )
}

data class KdfThemePalette(
    val id: String,
    val name: String,
    val description: String,
    val primary: Color,
    val secondary: Color,
    val background: Color = Color(0xFF0A0A12),
    val surface: Color = Color(0xFF0E1018),
    val surfaceElevated: Color = Color(0xFF151924),
    val accent: Color,
    val metallicStops: List<Color> = listOf(Color(0xFFFFD700), Color(0xFFE2E8F0)),
    val defaultBorderColor: Color = Color(0xFFFFD700),
    val defaultFontColor: Color = Color(0xFFFFD700),
    val defaultBorderWidthDp: Float = 1.5f,
    val defaultGlassAlpha: Float = 0.65f,
    val backgroundImageRes: Int = R.drawable.kdf_lion_bg,
    val backgroundStyleName: String = "Fondo Original Fijo (Invariable al cambiar de tema)",
    val appIconRes: Int = R.drawable.img_kdf_logo,
    val appIconStyleName: String = "Monograma KDF Oro & Plata Imperial",
    val cssPresetMode: KdfCssPaletteMode = KdfCssPaletteMode.THEME_METALLIC,
    val isPremium: Boolean = false
)

object KdfThemeManager {
    private const val PREFS_NAME = "kdf_global_theme_prefs"
    private const val KEY_THEME_INDEX = "active_theme_index"
    private const val KEY_CSS_MODE = "active_css_palette_mode"
    private const val KEY_FONT_SCALE = "font_size_scale"
    private const val KEY_BORDER_WIDTH = "border_width_dp"
    private const val KEY_GLASS_ALPHA = "glass_alpha"
    private const val KEY_CUSTOM_BG_URI = "custom_bg_image_uri"
    private const val KEY_DARK_BLACK_INK = "dark_mode_black_ink_accent"
    private const val KEY_IS_PREMIUM = "is_premium_active"

    // Colores fijos e invariables para el fondo y el cristal transparente sobre la imagen de fondo
    val FIXED_BACKGROUND_COLOR = Color(0xFF0A0A12)
    val FIXED_TRANSPARENT_SURFACE_BASE = Color(0xFF0E1018)
    val FIXED_TRANSPARENT_SURFACE_ELEVATED_BASE = Color(0xFF151924)

    val allThemes = listOf(
        // 1. Oro con Plata (Bordes y Letras en 2 colores: Oro + Plata)
        KdfThemePalette(
            id = "oro_con_plata",
            name = "Oro con Plata Imperial",
            description = "Bordes y Letras combinados en 2 colores: Oro (#FFD700) con Plata (#E2E8F0). Fondo y transparente fijos.",
            primary = Color(0xFFFFD700),           // Color 1: Oro Brillante
            secondary = Color(0xFFE2E8F0),         // Color 2: Plata Metálica
            accent = Color(0xFFFFDF73),
            metallicStops = listOf(Color(0xFFFFD700), Color(0xFFE2E8F0)),
            defaultBorderColor = Color(0xFFFFD700),
            defaultFontColor = Color(0xFFFFD700),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.DARK_GOLD_METALLIC,
            isPremium = false
        ),
        // 2. Plata con Oro (Bordes y Letras en 2 colores: Plata + Oro)
        KdfThemePalette(
            id = "plata_con_oro",
            name = "Plata con Oro Cromado",
            description = "Bordes y Letras combinados en 2 colores: Plata (#E2E8F0) con Oro (#FFD700). Fondo y transparente fijos.",
            primary = Color(0xFFE2E8F0),           // Color 1: Plata Metálica
            secondary = Color(0xFFFFD700),         // Color 2: Oro Imperial
            accent = Color(0xFFFFD700),
            metallicStops = listOf(Color(0xFFE2E8F0), Color(0xFFFFD700)),
            defaultBorderColor = Color(0xFFE2E8F0),
            defaultFontColor = Color(0xFFE2E8F0),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.LIGHT_SILVER_METALLIC,
            isPremium = false
        ),
        // 3. Oro con Cian Cyberpunk
        KdfThemePalette(
            id = "oro_con_cian",
            name = "Oro con Cian Cyberpunk",
            description = "Bordes y Letras combinados en 2 colores: Oro (#FFD700) con Cian (#00E5FF). Fondo y transparente fijos.",
            primary = Color(0xFFFFD700),           // Color 1: Oro
            secondary = Color(0xFF00E5FF),         // Color 2: Cian
            accent = Color(0xFF00E5FF),
            metallicStops = listOf(Color(0xFFFFD700), Color(0xFF00E5FF)),
            defaultBorderColor = Color(0xFFFFD700),
            defaultFontColor = Color(0xFFFFD700),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC,
            isPremium = false
        ),
        // 4. Bimetálico Real Perla (TEMA PREMIUM)
        KdfThemePalette(
            id = "bimetalico_perla",
            name = "Bimetálico Real Perla",
            description = "Edición Exclusiva Premium: Bordes y Letras en Oro Imperial (#D4AF37) con Plata Perla (#F8FAFC). Fondo fijo.",
            primary = Color(0xFFD4AF37),           // Color 1: Oro Imperial
            secondary = Color(0xFFF8FAFC),         // Color 2: Plata Perla
            accent = Color(0xFFFFFFFF),
            metallicStops = listOf(Color(0xFFD4AF37), Color(0xFFF8FAFC)),
            defaultBorderColor = Color(0xFFD4AF37),
            defaultFontColor = Color(0xFFF8FAFC),
            defaultBorderWidthDp = 1.6f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC,
            isPremium = true
        ),
        // 5. Launch KDF · Oro 24K con Plata Imperial (PREMIUM)
        KdfThemePalette(
            id = "launch_kdf_oro_plata",
            name = "Launch KDF Oro 24K & Plata",
            description = "Tema Oficial Launch KDF: Bordes y Letras en Oro 24K (#FFDF73) con Plata Cromada (#CBD5E1). Fondo fijo.",
            primary = Color(0xFFFFDF73),           // Color 1: Oro 24K
            secondary = Color(0xFFCBD5E1),         // Color 2: Plata Cromada
            accent = Color(0xFFFFD700),
            metallicStops = listOf(Color(0xFFFFDF73), Color(0xFFCBD5E1)),
            defaultBorderColor = Color(0xFFFFDF73),
            defaultFontColor = Color(0xFFFFDF73),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC,
            isPremium = true
        ),
        // 6. Cian con Púrpura Neón
        KdfThemePalette(
            id = "cian_con_purpura",
            name = "Cian con Púrpura Neón",
            description = "Bordes y Letras combinados en 2 colores: Cian (#00E5FF) con Púrpura (#B56BFF). Fondo y transparente fijos.",
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFFB56BFF),
            accent = Color(0xFF00E5FF),
            metallicStops = listOf(Color(0xFF00E5FF), Color(0xFFB56BFF)),
            defaultBorderColor = Color(0xFF00E5FF),
            defaultFontColor = Color(0xFF00E5FF),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC
        ),
        // 7. Esmeralda con Oro
        KdfThemePalette(
            id = "esmeralda_con_oro",
            name = "Esmeralda con Oro",
            description = "Bordes y Letras combinados en 2 colores: Esmeralda (#00FF7F) con Oro (#FFD700). Fondo y transparente fijos.",
            primary = Color(0xFF00FF7F),
            secondary = Color(0xFFFFD700),
            accent = Color(0xFFFFD700),
            metallicStops = listOf(Color(0xFF00FF7F), Color(0xFFFFD700)),
            defaultBorderColor = Color(0xFF00FF7F),
            defaultFontColor = Color(0xFF00FF7F),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC
        ),
        // 8. Púrpura con Plata
        KdfThemePalette(
            id = "purpura_con_plata",
            name = "Púrpura con Plata",
            description = "Bordes y Letras combinados en 2 colores: Púrpura (#B56BFF) con Plata (#E2E8F0). Fondo y transparente fijos.",
            primary = Color(0xFFB56BFF),
            secondary = Color(0xFFE2E8F0),
            accent = Color(0xFFE2E8F0),
            metallicStops = listOf(Color(0xFFB56BFF), Color(0xFFE2E8F0)),
            defaultBorderColor = Color(0xFFB56BFF),
            defaultFontColor = Color(0xFFB56BFF),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC
        ),
        // 9. Carmesí con Oro
        KdfThemePalette(
            id = "carmesi_con_oro",
            name = "Carmesí con Oro",
            description = "Bordes y Letras combinados en 2 colores: Carmesí (#FF2A4B) con Oro (#FFD700). Fondo y transparente fijos.",
            primary = Color(0xFFFF2A4B),
            secondary = Color(0xFFFFD700),
            accent = Color(0xFFFFD700),
            metallicStops = listOf(Color(0xFFFF2A4B), Color(0xFFFFD700)),
            defaultBorderColor = Color(0xFFFF2A4B),
            defaultFontColor = Color(0xFFFFD700),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC
        ),
        // 10. Titanio Plata con Cian
        KdfThemePalette(
            id = "titanio_plata_cian",
            name = "Titanio Plata con Cian",
            description = "Bordes y Letras combinados en 2 colores: Plata (#E2E8F0) con Cian (#00E5FF). Fondo y transparente fijos.",
            primary = Color(0xFFE2E8F0),
            secondary = Color(0xFF00E5FF),
            accent = Color(0xFF00E5FF),
            metallicStops = listOf(Color(0xFFE2E8F0), Color(0xFF00E5FF)),
            defaultBorderColor = Color(0xFFE2E8F0),
            defaultFontColor = Color(0xFFE2E8F0),
            defaultBorderWidthDp = 1.5f,
            defaultGlassAlpha = 0.65f,
            backgroundImageRes = R.drawable.kdf_lion_bg,
            appIconRes = R.drawable.img_kdf_logo,
            cssPresetMode = KdfCssPaletteMode.THEME_METALLIC
        )
    )

    var currentThemeIndex by mutableStateOf(0)
    var isPremium by mutableStateOf(false)
    var cssPaletteMode by mutableStateOf(KdfCssPaletteMode.DARK_GOLD_METALLIC)
    var fontSizeScale by mutableStateOf(1.0f)
    var customFontColor by mutableStateOf<Color?>(null)
    var borderWidth by mutableStateOf(1.5.dp)
    var customBorderColor by mutableStateOf<Color?>(null)
    var customPrimaryMetallicColor by mutableStateOf<Color?>(null)
    var customSecondaryMetallicColor by mutableStateOf<Color?>(null)
    var customBackgroundColor by mutableStateOf<Color?>(null)
    var customSurfaceColor by mutableStateOf<Color?>(null)
    var glassAlpha by mutableStateOf(0.65f)
    var customBackgroundImageUri by mutableStateOf<String?>(null)
    var customAppIconRes by mutableStateOf<Int?>(null)
    var useBlackInkBordersInDarkMode by mutableStateOf(false)

    private val baseTheme: KdfThemePalette
        get() = allThemes[currentThemeIndex.coerceIn(0, allThemes.lastIndex)]

    /**
     * Color 1 de la combinación dual para Bordes y Letras (ejemplo: Oro #FFD700).
     */
    val effectivePrimaryMetallicColor: Color
        get() = customPrimaryMetallicColor ?: when (cssPaletteMode) {
            KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFFFFD700) // Oro
            KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFFE2E8F0) // Plata
            KdfCssPaletteMode.THEME_METALLIC -> baseTheme.primary
        }

    val effectiveLogoColorFilter: androidx.compose.ui.graphics.ColorFilter?
        get() = null

    /**
     * Color 2 de la combinación dual para Bordes y Letras (ejemplo: Plata #E2E8F0).
     */
    val effectiveSecondaryMetallicColor: Color
        get() = customSecondaryMetallicColor ?: when (cssPaletteMode) {
            KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFFE2E8F0) // Plata
            KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFFFFD700) // Oro
            KdfCssPaletteMode.THEME_METALLIC -> baseTheme.secondary
        }

    val effectiveAccentMetallicColor: Color
        get() = effectiveSecondaryMetallicColor

    val effectiveBorderColor: Color
        get() = customBorderColor ?: effectivePrimaryMetallicColor

    val effectiveFontColor: Color
        get() = customFontColor ?: effectivePrimaryMetallicColor

    /**
     * El color del transparente sobre la imagen de fondo NO cambia al cambiar de tema.
     */
    val effectiveSurfaceColor: Color
        get() = FIXED_TRANSPARENT_SURFACE_BASE.copy(alpha = 0.65f)

    val effectiveSurfaceElevatedColor: Color
        get() = FIXED_TRANSPARENT_SURFACE_ELEVATED_BASE.copy(alpha = 0.74f)

    val effectiveScreenOverlayColor: Color
        get() = FIXED_BACKGROUND_COLOR.copy(alpha = 0.14f)

    /**
     * Gradiente de 2 colores para los Bordes (ejemplo: Oro con Plata).
     */
    val effectiveDualBorderBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                effectivePrimaryMetallicColor,
                effectiveSecondaryMetallicColor,
                effectivePrimaryMetallicColor
            )
        )

    /**
     * Gradiente de 2 colores para las Letras (ejemplo: Oro con Plata).
     */
    val effectiveDualTextBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                effectivePrimaryMetallicColor,
                effectiveSecondaryMetallicColor
            )
        )

    val effectiveMetallicBrush: Brush
        get() = effectiveDualBorderBrush

    val effectiveBorderBrush: Brush
        get() = effectiveDualBorderBrush

    fun dualBorderStroke(width: Dp = borderWidth): BorderStroke =
        BorderStroke(width, effectiveDualBorderBrush)

    val currentTheme: KdfThemePalette
        get() {
            val base = baseTheme
            return base.copy(
                primary = effectivePrimaryMetallicColor,
                secondary = effectiveSecondaryMetallicColor,
                accent = effectiveAccentMetallicColor,
                background = FIXED_BACKGROUND_COLOR,
                surface = effectiveSurfaceColor,
                surfaceElevated = effectiveSurfaceElevatedColor,
                backgroundImageRes = R.drawable.kdf_lion_bg,
                appIconRes = customAppIconRes ?: base.appIconRes
            )
        }

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentThemeIndex = prefs.getInt(KEY_THEME_INDEX, 0).coerceIn(0, allThemes.lastIndex)
        val savedMode = prefs.getString(KEY_CSS_MODE, KdfCssPaletteMode.DARK_GOLD_METALLIC.name)
        cssPaletteMode = runCatching { KdfCssPaletteMode.valueOf(savedMode!!) }
            .getOrDefault(KdfCssPaletteMode.DARK_GOLD_METALLIC)
        val base = allThemes[currentThemeIndex]
        fontSizeScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.8f, 1.4f)
        borderWidth = prefs.getFloat(KEY_BORDER_WIDTH, base.defaultBorderWidthDp).coerceIn(0.5f, 3.5f).dp
        glassAlpha = 0.65f
        customBackgroundImageUri = prefs.getString(KEY_CUSTOM_BG_URI, null)?.takeIf { it.isNotBlank() }
        useBlackInkBordersInDarkMode = prefs.getBoolean(KEY_DARK_BLACK_INK, false)
        isPremium = prefs.getBoolean(KEY_IS_PREMIUM, false)
    }

    fun setCssPaletteMode(context: Context, mode: KdfCssPaletteMode) {
        cssPaletteMode = mode
        customPrimaryMetallicColor = null
        customSecondaryMetallicColor = null
        customBorderColor = null
        customBackgroundColor = null
        customSurfaceColor = null
        customFontColor = null

        when (mode) {
            KdfCssPaletteMode.DARK_GOLD_METALLIC -> {
                currentThemeIndex = 0
                borderWidth = 1.5.dp
            }
            KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> {
                currentThemeIndex = 1
                borderWidth = 1.5.dp
            }
            KdfCssPaletteMode.THEME_METALLIC -> {
                if (currentThemeIndex == 0 || currentThemeIndex == 1) {
                    currentThemeIndex = 2
                }
                val base = baseTheme
                borderWidth = base.defaultBorderWidthDp.dp
            }
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CSS_MODE, mode.name)
            .putInt(KEY_THEME_INDEX, currentThemeIndex)
            .putFloat(KEY_BORDER_WIDTH, borderWidth.value)
            .apply()
    }

    fun setTheme(context: Context, index: Int) {
        currentThemeIndex = index.coerceIn(0, allThemes.lastIndex)
        val base = allThemes[currentThemeIndex]
        cssPaletteMode = base.cssPresetMode
        customPrimaryMetallicColor = null
        customSecondaryMetallicColor = null
        customBorderColor = null
        customBackgroundColor = null
        customSurfaceColor = null
        customFontColor = null
        borderWidth = base.defaultBorderWidthDp.dp
        customAppIconRes = base.appIconRes

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_THEME_INDEX, currentThemeIndex)
            .putString(KEY_CSS_MODE, cssPaletteMode.name)
            .putFloat(KEY_BORDER_WIDTH, base.defaultBorderWidthDp)
            .apply()
    }

    fun setPremium(context: Context, premium: Boolean) {
        isPremium = premium
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_IS_PREMIUM, premium).apply()
    }

    fun setCustomBackgroundUri(context: Context, uriString: String?) {
        customBackgroundImageUri = uriString
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_BG_URI, uriString ?: "").apply()
    }

    fun updateGlassTransparency(context: Context, alpha: Float) {
        // El transparente sobre la imagen de fondo se mantiene fijo sin cambiar de color
        glassAlpha = 0.65f
    }

    fun applyUniversalPalette(
        primaryBorder: Color,
        background: Color,
        surface: Color,
        fontColor: Color
    ) {
        customPrimaryMetallicColor = primaryBorder
        customSecondaryMetallicColor = fontColor
        customBorderColor = primaryBorder
        customFontColor = fontColor
    }

    fun colorToCssHex(color: Color): String {
        val argb = color.toArgb()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return String.format("#%02X%02X%02X", r, g, b)
    }

    fun parseCssColorOrNull(hexInput: String): Color? {
        val clean = hexInput.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> {
                    val rgb = clean.toLong(16)
                    Color(0xFF000000 or rgb)
                }
                8 -> {
                    val argb = clean.toLong(16)
                    Color(argb)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun generateCssStylesheet(): String {
        val pHex = colorToCssHex(effectivePrimaryMetallicColor)
        val sHex = colorToCssHex(effectiveSecondaryMetallicColor)
        val borderPx = "%.1fpx".format(borderWidth.value)

        return """
:root[data-kdf-theme="${baseTheme.id}"] {
  --kdf-color-1: $pHex;
  --kdf-color-2: $sHex;
  --kdf-dual-border-gradient: linear-gradient(135deg, $pHex 0%, $sHex 50%, $pHex 100%);
  --kdf-dual-text-gradient: linear-gradient(90deg, $pHex 0%, $sHex 100%);
  --kdf-border-width: $borderPx;
  --kdf-background-image-filter: none; /* Fijo e invariable */
  --kdf-background-overlay: rgba(10, 10, 18, 0.68); /* Fijo e invariable */
}
        """.trimIndent()
    }
}

val LocalKdfTheme = compositionLocalOf { KdfThemeManager.allThemes[0] }
val LocalFontSizeScale = compositionLocalOf { 1.0f }
val LocalCustomFontColor = compositionLocalOf { Color(0xFFFFD700) }
val LocalBorderWidth = compositionLocalOf { 1.5.dp }
val LocalCustomBorderColor = compositionLocalOf { Color(0xFFFFD700) }

typealias KdfThemeColors = KdfThemePalette
typealias UiThemeController = KdfThemeManager

/**
 * Fondo visual global de KDF-Studio:
 * - NO cambia el color de la imagen de fondo (colorFilter = null).
 * - NO cambia el color ni la transparencia del velo transparente que está sobre la imagen de fondo
 *   cuando se cambia de tema.
 */
@Composable
fun KdfThemedAppBackground(
    modifier: Modifier = Modifier
) {
    val customUri = KdfThemeManager.customBackgroundImageUri

    Box(modifier = modifier.fillMaxSize()) {
        if (!customUri.isNullOrBlank()) {
            AsyncImage(
                model = customUri,
                contentDescription = "Imagen de Fondo KDF",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.kdf_lion_bg),
                contentDescription = "Imagen de Fondo Original Fija KDF",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                colorFilter = null // Sin filtro de color: la imagen nunca cambia de color al cambiar de tema
            )
        }

        // Velo transparente FIJO e INVARIABLE sobre la imagen de fondo (nunca cambia al cambiar de tema)
        val fixedInvariantOverlay = remember {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A0A12).copy(alpha = 0.70f),
                    Color(0xFF0A0A12).copy(alpha = 0.56f),
                    Color(0xFF0A0A12).copy(alpha = 0.62f),
                    Color(0xFF0A0A12).copy(alpha = 0.76f)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fixedInvariantOverlay)
        )
    }
}

@Composable
fun KDFStudioTheme(
    content: @Composable () -> Unit,
) {
    val activePalette = KdfThemeManager.currentTheme
    val fontSize = KdfThemeManager.fontSizeScale
    val fontColor = KdfThemeManager.effectiveFontColor
    val bWidth: Dp = KdfThemeManager.borderWidth
    val bColor = KdfThemeManager.effectiveBorderColor
    val dualTextBrush = KdfThemeManager.effectiveDualTextBrush

    val scaledTypography = remember(fontSize, activePalette.primary, activePalette.secondary) {
        Typography(
            headlineMedium = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (28 * fontSize).sp,
                lineHeight = (34 * fontSize).sp
            ),
            titleLarge = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                fontSize = (20 * fontSize).sp,
                lineHeight = (26 * fontSize).sp
            ),
            titleMedium = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = (16 * fontSize).sp,
                lineHeight = (22 * fontSize).sp
            ),
            titleSmall = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = (14 * fontSize).sp,
                lineHeight = (20 * fontSize).sp
            ),
            bodyLarge = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = (16 * fontSize).sp,
                lineHeight = (24 * fontSize).sp,
                letterSpacing = 0.5.sp
            ),
            bodyMedium = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = (14 * fontSize).sp,
                lineHeight = (20 * fontSize).sp
            ),
            bodySmall = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = (12 * fontSize).sp,
                lineHeight = (17 * fontSize).sp
            ),
            labelLarge = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Medium,
                fontSize = (13 * fontSize).sp,
                lineHeight = (18 * fontSize).sp
            ),
            labelMedium = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Medium,
                fontSize = (12 * fontSize).sp,
                lineHeight = (16 * fontSize).sp
            ),
            labelSmall = TextStyle(
                brush = dualTextBrush,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Medium,
                fontSize = (11 * fontSize).sp,
                lineHeight = (15 * fontSize).sp
            )
        )
    }

    val colorScheme = darkColorScheme(
        primary = activePalette.primary,
        onPrimary = Color.Black,
        primaryContainer = activePalette.surfaceElevated,
        onPrimaryContainer = activePalette.secondary,
        secondary = activePalette.secondary,
        onSecondary = Color.Black,
        secondaryContainer = activePalette.surface,
        onSecondaryContainer = fontColor,
        tertiary = activePalette.accent,
        background = KdfThemeManager.FIXED_BACKGROUND_COLOR,
        onBackground = fontColor,
        surface = activePalette.surface,
        onSurface = fontColor,
        surfaceVariant = activePalette.surfaceElevated,
        onSurfaceVariant = activePalette.secondary,
        outline = activePalette.primary,
        outlineVariant = activePalette.secondary
    )

    CompositionLocalProvider(
        LocalKdfTheme provides activePalette,
        LocalFontSizeScale provides fontSize,
        LocalCustomFontColor provides fontColor,
        LocalBorderWidth provides bWidth,
        LocalCustomBorderColor provides bColor
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}

// ==========================================
// KDF-TOOLS LAUNCH THEME & COMPATIBILITY
// ==========================================
enum class KdfLaunchTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val backgroundBase: Color,
    val surfaceBase: Color,
    val cardBase: Color,
    val borderGlow: Color
) {
    ORO_PLATA(
        id = "oro_plata",
        title = "KDF Oro Imperial & Plata",
        subtitle = "Dorado dominante con plata bruñida, negro obsidiana y destellos morado Mewtwo",
        primaryAccent = KdfGold,
        secondaryAccent = KdfSilver,
        tertiaryAccent = MewtwoPurpleBright,
        backgroundBase = KdfBlack,
        surfaceBase = KdfObsidian,
        cardBase = KdfCarbonSurface,
        borderGlow = KdfGoldDeep
    ),
    PLATA_ORO(
        id = "plata_oro",
        title = "KDF Plata Titanio & Oro",
        subtitle = "Acero plateado con corona dorada, negro profundo y energía psíquica morada",
        primaryAccent = KdfSilverBright,
        secondaryAccent = KdfGold,
        tertiaryAccent = MewtwoPurple,
        backgroundBase = Color(0xFF08090E),
        surfaceBase = Color(0xFF12141F),
        cardBase = Color(0xFF1A1D2D),
        borderGlow = KdfSilverMetallic
    ),
    MEWTWO_LUX(
        id = "mewtwo_lux",
        title = "KDF Launch Mewtwo Psíquico",
        subtitle = "Morado Mewtwo real con armadura dorada, plata cromada y blanco puro",
        primaryAccent = MewtwoPurpleBright,
        secondaryAccent = KdfGold,
        tertiaryAccent = KdfSilverBright,
        backgroundBase = Color(0xFF090514),
        surfaceBase = MewtwoPurpleDark,
        cardBase = Color(0xFF281646),
        borderGlow = MewtwoPurple
    ),
    ROYAL_CROWN(
        id = "royal_crown",
        title = "KDF A&O Crown Edition",
        subtitle = "Alto contraste negro carbono, oro puro 24K, platino y acentos blancos",
        primaryAccent = KdfGoldLight,
        secondaryAccent = KdfWhite,
        tertiaryAccent = MewtwoPurple,
        backgroundBase = Color(0xFF040406),
        surfaceBase = Color(0xFF0D0D12),
        cardBase = Color(0xFF161620),
        borderGlow = KdfGold
    )
}

data class KdfExtendedColors(
    val theme: KdfLaunchTheme,
    val gold: Color = KdfGold,
    val silver: Color = KdfSilver,
    val mewtwoPurple: Color = MewtwoPurpleBright,
    val pureWhite: Color = KdfWhite,
    val headerBrush: Brush,
    val cardBorderBrush: Brush,
    val accentBadgeBrush: Brush
)

val LocalKdfColors = androidx.compose.runtime.staticCompositionLocalOf {
    KdfExtendedColors(
        theme = KdfLaunchTheme.ORO_PLATA,
        headerBrush = Brush.horizontalGradient(listOf(KdfObsidian, MewtwoPurpleDark, KdfObsidian)),
        cardBorderBrush = Brush.linearGradient(listOf(KdfGold, KdfSilver, MewtwoPurple)),
        accentBadgeBrush = Brush.horizontalGradient(listOf(KdfGoldDeep, KdfGold))
    )
}

@Composable
fun MyApplicationTheme(
    kdfTheme: KdfLaunchTheme = KdfLaunchTheme.ORO_PLATA,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = kdfTheme.primaryAccent,
        onPrimary = KdfBlack,
        primaryContainer = MewtwoPurpleDeep,
        onPrimaryContainer = KdfWhite,
        secondary = kdfTheme.secondaryAccent,
        onSecondary = KdfBlack,
        secondaryContainer = KdfCardSurface,
        onSecondaryContainer = KdfSilverBright,
        tertiary = kdfTheme.tertiaryAccent,
        onTertiary = KdfWhite,
        background = kdfTheme.backgroundBase,
        onBackground = KdfWhite,
        surface = kdfTheme.surfaceBase,
        onSurface = KdfWhite,
        surfaceVariant = kdfTheme.cardBase,
        onSurfaceVariant = KdfSilver,
        outline = kdfTheme.borderGlow
    )

    val extendedColors = KdfExtendedColors(
        theme = kdfTheme,
        headerBrush = Brush.linearGradient(
            listOf(
                kdfTheme.backgroundBase,
                MewtwoPurpleDark,
                Color(0xFF1C1608),
                kdfTheme.backgroundBase
            )
        ),
        cardBorderBrush = Brush.linearGradient(
            listOf(
                kdfTheme.primaryAccent,
                kdfTheme.secondaryAccent,
                kdfTheme.tertiaryAccent,
                kdfTheme.primaryAccent.copy(alpha = 0.6f)
            )
        ),
        accentBadgeBrush = Brush.horizontalGradient(
            listOf(
                kdfTheme.primaryAccent,
                kdfTheme.secondaryAccent
            )
        )
    )

    CompositionLocalProvider(LocalKdfColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

