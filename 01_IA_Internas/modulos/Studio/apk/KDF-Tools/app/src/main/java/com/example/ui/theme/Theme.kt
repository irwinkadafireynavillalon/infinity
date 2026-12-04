package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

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

val LocalKdfColors = staticCompositionLocalOf {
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
            typography = Typography,
            content = content
        )
    }
}
