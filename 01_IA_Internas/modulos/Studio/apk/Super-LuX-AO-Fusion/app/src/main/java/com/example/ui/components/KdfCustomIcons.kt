package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KdfCssPaletteMode
import com.example.ui.theme.KdfThemeManager

/**
 * Catálogo de Iconos Personalizados 3D Estilo ROYCE / TRILUS para KDF STUDIO.
 * Diseñados tomando como referencia directa las imágenes de Modo Oscuro (Negro Ónix + Oro 24K + Detalles Platino)
 * y Modo Claro (Blanco Perla + Plata Cepillada + Bisel Oro Champán) con transparencia ajustable.
 */
object KdfCustomIcons {

    /**
     * 1. Chat Principal (Estilo ROYCE: Doble Burbuja 3D Superpuesta con Ojos Lumínicos)
     */
    val NeuralChatEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "NeuralChatEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Burbuja superior principal
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 10.5f)
                curveTo(4f, 6.6f, 7.4f, 3.5f, 11.5f, 3.5f)
                curveTo(15.6f, 3.5f, 19f, 6.6f, 19f, 10.5f)
                curveTo(19f, 11.8f, 18.6f, 13.0f, 17.9f, 14.0f)
                lineTo(14.5f, 14.0f)
                curveTo(11.5f, 14.0f, 9.2f, 15.8f, 9.2f, 17.2f)
                lineTo(6.8f, 17.2f)
                lineTo(3.8f, 18.5f)
                lineTo(4.9f, 15.2f)
                curveTo(4.3f, 13.8f, 4f, 12.2f, 4f, 10.5f)
                close()
            }
            // Ojos de la burbuja principal (estilo ROYCE)
            path(fill = SolidColor(Color.White)) {
                moveTo(8.2f, 8.8f)
                lineTo(10.0f, 8.8f)
                lineTo(10.0f, 10.6f)
                lineTo(8.2f, 10.6f)
                close()
                moveTo(12.6f, 8.8f)
                lineTo(14.4f, 8.8f)
                lineTo(14.4f, 10.6f)
                lineTo(12.6f, 10.6f)
                close()
            }
            // Burbuja inferior derecha superpuesta
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.2f, 16.0f)
                curveTo(10.2f, 13.5f, 12.6f, 11.5f, 15.5f, 11.5f)
                curveTo(18.4f, 11.5f, 20.8f, 13.5f, 20.8f, 16.0f)
                curveTo(20.8f, 17.1f, 20.3f, 18.1f, 19.5f, 18.9f)
                lineTo(20.5f, 21.0f)
                lineTo(17.8f, 20.1f)
                curveTo(17.1f, 20.4f, 16.3f, 20.5f, 15.5f, 20.5f)
                curveTo(12.6f, 20.5f, 10.2f, 18.5f, 10.2f, 16.0f)
                close()
            }
            // Ojos de la burbuja inferior
            path(fill = SolidColor(Color.White)) {
                moveTo(13.4f, 15.3f)
                lineTo(14.8f, 15.3f)
                lineTo(14.8f, 16.7f)
                lineTo(13.4f, 16.7f)
                close()
                moveTo(16.4f, 15.3f)
                lineTo(17.8f, 15.3f)
                lineTo(17.8f, 16.7f)
                lineTo(16.4f, 16.7f)
                close()
            }
        }.build()
    }

    /**
     * 2. KDF STUDIO IA (Estilo ROYCE: Androide / Robot Cibernético Esculpido 3D)
     */
    val StudioForgeEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "StudioForgeEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Cabeza domo del robot ROYCE
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 8.5f)
                curveTo(8f, 5.5f, 9.8f, 3.8f, 12f, 3.8f)
                curveTo(14.2f, 3.8f, 16f, 5.5f, 16f, 8.5f)
                lineTo(8f, 8.5f)
                close()
            }
            // Ojos luminosos del robot
            path(fill = SolidColor(Color.White)) {
                moveTo(9.8f, 6.0f); lineTo(11.1f, 6.0f); lineTo(11.1f, 7.2f); lineTo(9.8f, 7.2f); close()
                moveTo(12.9f, 6.0f); lineTo(14.2f, 6.0f); lineTo(14.2f, 7.2f); lineTo(12.9f, 7.2f); close()
            }
            // Torso blindado y brazos articulados 3D
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Torso
                moveTo(8f, 10.2f)
                lineTo(16f, 10.2f)
                lineTo(15.2f, 16.5f)
                lineTo(8.8f, 16.5f)
                close()
                // Brazos laterales
                moveTo(5.5f, 10.5f); lineTo(5.5f, 15.2f)
                moveTo(18.5f, 10.5f); lineTo(18.5f, 15.2f)
                // Base / Piernas
                moveTo(9.8f, 16.8f); lineTo(9.8f, 20.2f)
                moveTo(14.2f, 16.8f); lineTo(14.2f, 20.2f)
                moveTo(8.2f, 20.2f); lineTo(15.8f, 20.2f)
            }
            // Núcleo energético en el pecho
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 11.8f)
                lineTo(13.6f, 13.4f)
                lineTo(12f, 15.0f)
                lineTo(10.4f, 13.4f)
                close()
            }
        }.build()
    }

    /**
     * 3. Terminal & Termux (Estilo ROYCE: Rombos Superpuestos 3D en Capas + Prompt)
     */
    val CyberTerminalEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "CyberTerminalEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Rombo superior 3D (estilo icono inferior izquierdo de ROYCE)
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(20.2f, 8.2f)
                lineTo(12f, 13.2f)
                lineTo(3.8f, 8.2f)
                close()
            }
            // Segunda capa 3D entrelazada
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.8f, 12.2f)
                lineTo(12f, 17.2f)
                lineTo(20.2f, 12.2f)
                moveTo(3.8f, 15.8f)
                lineTo(12f, 20.8f)
                lineTo(20.2f, 15.8f)
            }
            // Símbolo de terminal ">_" en el centro del rombo superior
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.8f)
                lineTo(11.8f, 8.2f)
                lineTo(9.5f, 9.6f)
                moveTo(12.6f, 9.6f)
                lineTo(14.8f, 9.6f)
            }
        }.build()
    }

    /**
     * 4. App System (Estilo TRILUS / ROYCE: Globo Meridiano 3D + Nodos de Sistema)
     */
    val AppSystemMatrixEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppSystemMatrixEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Esfera exterior
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f
            ) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
            }
            // Meridianos y paralelos (estilo globo TRILUS)
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f
            ) {
                moveTo(12f, 3f)
                curveTo(15.5f, 6.5f, 15.5f, 17.5f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(8.5f, 6.5f, 8.5f, 17.5f, 12f, 21f)
                moveTo(3.5f, 9.2f); lineTo(20.5f, 9.2f)
                moveTo(3.5f, 14.8f); lineTo(20.5f, 14.8f)
                moveTo(12f, 3f); lineTo(12f, 21f)
            }
        }.build()
    }

    /**
     * 5. Seguridad (Estilo TRILUS: Escudo Imperial Biselado con Insignia Interior)
     */
    val TacticalShieldEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "TacticalShieldEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Escudo exterior estilo TRILUS
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(19.8f, 5.8f)
                lineTo(19.8f, 11.5f)
                curveTo(19.8f, 16.4f, 16.4f, 20.0f, 12f, 21.6f)
                curveTo(7.6f, 20.0f, 4.2f, 16.4f, 4.2f, 11.5f)
                lineTo(4.2f, 5.8f)
                close()
            }
            // Escudo interior / insignia de protección
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6.2f)
                lineTo(16.2f, 8.2f)
                lineTo(16.2f, 11.5f)
                curveTo(16.2f, 14.3f, 14.4f, 16.6f, 12f, 17.8f)
                curveTo(9.6f, 16.6f, 7.8f, 14.3f, 7.8f, 11.5f)
                lineTo(7.8f, 8.2f)
                close()
                // Check / Pulso interior
                moveTo(9.8f, 11.8f)
                lineTo(11.4f, 13.4f)
                lineTo(14.5f, 10.2f)
            }
        }.build()
    }

    /**
     * 6. Archivos & Bóveda (Estilo ROYCE: Sobre / Maletín Metálico "M" Esculpido 3D)
     */
    val VaultFolderEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultFolderEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Marco rectangular redondeado tipo sobre/bóveda ROYCE
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.2f, 5.5f)
                lineTo(20.8f, 5.5f)
                lineTo(20.8f, 18.8f)
                lineTo(3.2f, 18.8f)
                close()
            }
            // Pliegue "M" metálico de doble trazo (como el icono inferior derecho de ROYCE)
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.2f, 16.5f)
                lineTo(5.2f, 8.0f)
                lineTo(12f, 13.2f)
                lineTo(18.8f, 8.0f)
                lineTo(18.8f, 16.5f)
            }
        }.build()
    }

    /**
     * 7. Ajustes KDF (Estilo ROYCE: Corona Horológica 3D con Engranaje Imperial y Agujas)
     */
    val MetallicCoreSettingsEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "MetallicCoreSettingsEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Corona dentada exterior estilo reloj ROYCE
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.2f, 2.5f); lineTo(13.8f, 2.5f); lineTo(14.6f, 4.4f)
                lineTo(17.2f, 5.4f); lineTo(19.0f, 4.4f); lineTo(20.8f, 6.8f)
                lineTo(19.6f, 8.8f); lineTo(20.4f, 11.2f); lineTo(22.0f, 12.0f)
                lineTo(20.4f, 14.6f); lineTo(19.8f, 17.2f); lineTo(20.6f, 18.8f)
                lineTo(18.2f, 20.6f); lineTo(16.4f, 19.4f); lineTo(13.8f, 20.4f)
                lineTo(13.0f, 21.6f); lineTo(10.2f, 21.6f); lineTo(9.4f, 19.8f)
                lineTo(6.8f, 18.8f); lineTo(5.0f, 19.8f); lineTo(3.2f, 17.2f)
                lineTo(4.4f, 15.2f); lineTo(3.6f, 12.8f); lineTo(2.0f, 12.0f)
                lineTo(3.6f, 9.4f); lineTo(4.4f, 6.8f); lineTo(3.4f, 5.2f)
                lineTo(5.8f, 3.4f); lineTo(7.6f, 4.6f); lineTo(9.6f, 3.8f)
                close()
            }
            // Esfera central y agujas de precisión
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 6.8f)
                curveTo(14.87f, 6.8f, 17.2f, 9.13f, 17.2f, 12f)
                curveTo(17.2f, 14.87f, 14.87f, 17.2f, 12f, 17.2f)
                curveTo(9.13f, 17.2f, 6.8f, 14.87f, 6.8f, 12f)
                curveTo(6.8f, 9.13f, 9.13f, 6.8f, 12f, 6.8f)
                close()
                // Agujas tipo reloj ROYCE
                moveTo(9.5f, 10.2f); lineTo(12f, 12f); lineTo(15.2f, 9.5f)
            }
        }.build()
    }

    /**
     * 8. Insignia de Verificación 3D (Reemplaza ✔)
     */
    val VerifiedCrestEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "VerifiedCrestEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.2f)
                lineTo(20f, 6.5f)
                lineTo(20f, 17.5f)
                lineTo(12f, 21.8f)
                lineTo(4f, 17.5f)
                lineTo(4f, 6.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 12.2f)
                lineTo(10.8f, 15f)
                lineTo(16.2f, 9.5f)
            }
        }.build()
    }

    /**
     * 9. Paquete ZIP / Cubo 3D (Reemplaza 📦)
     */
    val ZipCubeEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "ZipCubeEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(20.5f, 7f)
                lineTo(20.5f, 17f)
                lineTo(12f, 21.5f)
                lineTo(3.5f, 17f)
                lineTo(3.5f, 7f)
                close()
                moveTo(3.5f, 7f)
                lineTo(12f, 11.5f)
                lineTo(20.5f, 7f)
                moveTo(12f, 11.5f)
                lineTo(12f, 21.5f)
            }
        }.build()
    }

    /**
     * 10. Pulso Autónomo 3D (Reemplaza ⚡)
     */
    val AutonomousPulseEmblem: ImageVector by lazy {
        ImageVector.Builder(
            name = "AutonomousPulseEmblem",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.5f, 2f)
                lineTo(5.5f, 13f)
                lineTo(11.5f, 13f)
                lineTo(10.5f, 22f)
                lineTo(18.5f, 11f)
                lineTo(12.5f, 11f)
                close()
            }
        }.build()
    }
}

/**
 * Medallón de Icono 3D Esculpido inspirado en las imágenes ROYCE / TRILUS:
 * - Modo Oscuro (`DARK_GOLD_METALLIC`):
 *   Marco exterior 3D en Oro 24K (#FFE885 -> #D4A72C -> #6B4C06) con detalles platino (#BCC4CE),
 *   cámara interior en Negro Ónix translúcido ajustable (`glassAlpha`) para dejar ver la imagen de fondo,
 *   y glifo central esculpido en relieve 3D Oro/Platino.
 * - Modo Claro (`LIGHT_SILVER_METALLIC`):
 *   Marco exterior 3D en Oro Champán y Plata Cepillada (#FFFFFF -> #DFC57A -> #B89230 -> #C8CFD8),
 *   cámara interior en Blanco Perla y Plata translúcida ajustable (`glassAlpha`) para dejar ver la imagen de fondo,
 *   y glifo central esculpido en relieve 3D Plata Esterlina / Cromo y Oro Champán.
 * - Modo Tema (`THEME_METALLIC`):
 *   Aplica el mismo relieve 3D metálico usando los colores propios del tema activo.
 */
@Composable
fun KdfCustomMetallicIcon(
    icon: ImageVector,
    contentDescription: String? = null,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    tint: Color = KdfThemeManager.effectivePrimaryMetallicColor,
    borderColor: Color = KdfThemeManager.effectiveBorderColor,
    modifier: Modifier = Modifier
) {
    val cssMode = KdfThemeManager.cssPaletteMode
    val glassAlpha = KdfThemeManager.glassAlpha.coerceIn(0.32f, 0.96f)

    // Colores del glifo 3D según Modo Oscuro (imagen 1) vs Modo Claro (imagen 2) vs Tema
    val glyphMainColor = when (cssMode) {
        KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFFF3D266) // Icono 3D Color Oro Principal (Modo Oscuro)
        KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFF7B8798) // Icono 3D Color Plata Principal (Modo Claro)
        KdfCssPaletteMode.THEME_METALLIC -> tint
    }
    val glyphHighlightColor = when (cssMode) {
        KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFFE6EEF8) // Toque de Color Plata en el relieve 3D (Modo Oscuro)
        KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFFD4AF37) // Toque de Color Oro en el relieve 3D (Modo Claro)
        KdfCssPaletteMode.THEME_METALLIC -> KdfThemeManager.effectiveAccentMetallicColor
    }
    val glyphShadowColor = when (cssMode) {
        KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFF0A0803).copy(alpha = 0.88f)
        KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFF3E4652).copy(alpha = 0.78f)
        KdfCssPaletteMode.THEME_METALLIC -> Color.Black.copy(alpha = 0.75f)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val corner = w * 0.27f

            // 1. Bisel Metálico Exterior 3D:
            // - Modo Oscuro: Oro 3D con un toque de Plata
            // - Modo Claro: Plata 3D con un toque de Oro
            val outerRimBrush = when (cssMode) {
                KdfCssPaletteMode.DARK_GOLD_METALLIC -> Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFEE99), // Oro 24K Luminoso
                        Color(0xFFD4AF37), // Oro Imperial
                        Color(0xFFE2E8F0), // Toque de Color Plata
                        Color(0xFF6B4C06), // Sombra Oro Profundo
                        Color(0xFFD4AF37)  // Oro Metálico
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
                KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF), // Plata Brillante
                        Color(0xFFCBD5E1), // Plata Metálica
                        Color(0xFFD4AF37), // Toque de Color Oro
                        Color(0xFF8E9AA8), // Sombra Plata Esterlina
                        Color(0xFFE6ECF4)  // Plata Pulida
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
                KdfCssPaletteMode.THEME_METALLIC -> Brush.linearGradient(
                    colors = listOf(
                        KdfThemeManager.effectiveAccentMetallicColor,
                        borderColor,
                        KdfThemeManager.effectiveSecondaryMetallicColor,
                        borderColor
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            }

            // Fondo del bisel exterior
            drawRoundRect(
                brush = outerRimBrush,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(corner, corner)
            )

            // 2. Cámara Interior Transparente:
            // - Modo Oscuro: Transparente oro y negro con un toque de plata
            // - Modo Claro: Transparente plata y blanco con un toque de oro
            val inset = (w * 0.095f).coerceAtLeast(2.2f)
            val innerW = w - inset * 2f
            val innerH = h - inset * 2f
            val innerCorner = (corner - inset * 0.7f).coerceAtLeast(4f)

            val innerChamberBrush = when (cssMode) {
                KdfCssPaletteMode.DARK_GOLD_METALLIC -> Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2B220E).copy(alpha = glassAlpha), // Oro oscuro translúcido
                        Color(0xFF08080B).copy(alpha = (glassAlpha + 0.06f).coerceAtMost(0.95f)), // Negro translúcido
                        Color(0xFF282D35).copy(alpha = (glassAlpha + 0.10f).coerceAtMost(0.97f))  // Toque de Plata translúcido
                    ),
                    center = Offset(w * 0.38f, h * 0.32f),
                    radius = w * 0.65f
                )
                KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = (glassAlpha + 0.08f).coerceAtMost(0.96f)), // Blanco translúcido
                        Color(0xFFE3E8F0).copy(alpha = glassAlpha), // Plata translúcido
                        Color(0xFFF3E4AE).copy(alpha = (glassAlpha + 0.06f).coerceAtMost(0.95f))  // Toque de Oro translúcido
                    ),
                    center = Offset(w * 0.38f, h * 0.32f),
                    radius = w * 0.65f
                )
                KdfCssPaletteMode.THEME_METALLIC -> Brush.radialGradient(
                    colors = listOf(
                        KdfThemeManager.effectiveSurfaceElevatedColor.copy(alpha = glassAlpha),
                        KdfThemeManager.effectiveSurfaceColor.copy(alpha = glassAlpha)
                    ),
                    center = Offset(w * 0.4f, h * 0.35f),
                    radius = w * 0.65f
                )
            }

            drawRoundRect(
                brush = innerChamberBrush,
                topLeft = Offset(inset, inset),
                size = Size(innerW, innerH),
                cornerRadius = CornerRadius(innerCorner, innerCorner)
            )

            // 3. Filete Metálico Interior (Toque de Plata en Modo Oscuro · Toque de Oro en Modo Claro)
            val innerRingColor = when (cssMode) {
                KdfCssPaletteMode.DARK_GOLD_METALLIC -> Color(0xFFE2E8F0).copy(alpha = 0.80f) // Toque Plata en icono 3D Oro
                KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> Color(0xFFD4AF37).copy(alpha = 0.85f) // Toque Oro en icono 3D Plata
                KdfCssPaletteMode.THEME_METALLIC -> borderColor.copy(alpha = 0.65f)
            }
            drawRoundRect(
                color = innerRingColor,
                topLeft = Offset(inset + 1.2f, inset + 1.2f),
                size = Size(innerW - 2.4f, innerH - 2.4f),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = 1.2f)
            )

            // 4. Brillo Especular Cristalino Superior (Efecto 3D Glass)
            val glossPath = Path().apply {
                moveTo(inset * 1.6f, h * 0.22f)
                quadraticTo(w * 0.5f, h * 0.09f, w - inset * 1.6f, h * 0.22f)
            }
            drawPath(
                path = glossPath,
                color = if (cssMode == KdfCssPaletteMode.LIGHT_SILVER_METALLIC) {
                    Color(0xFFFFEE99).copy(alpha = 0.80f) // Destello oro suave sobre plata 3D
                } else {
                    Color(0xFFE6EEF8).copy(alpha = 0.55f) // Destello plata sobre oro 3D
                },
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )
        }

        // Glifo 3D Multicapa: Capa 1 (Sombra/Relieve Inferior Derecho)
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glyphShadowColor,
            modifier = Modifier
                .size(iconSize)
                .offset(x = 1.1.dp, y = 1.1.dp)
        )

        // Glifo 3D Multicapa: Capa 2 (Toque de Plata en Modo Oscuro / Toque de Oro en Modo Claro)
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glyphHighlightColor.copy(alpha = 0.88f),
            modifier = Modifier
                .size(iconSize)
                .offset(x = (-0.8).dp, y = (-0.8).dp)
        )

        // Glifo 3D Multicapa: Capa 3 (Cuerpo Metálico Principal: Oro en Modo Oscuro / Plata en Modo Claro)
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = glyphMainColor,
            modifier = Modifier.size(iconSize)
        )
    }
}
