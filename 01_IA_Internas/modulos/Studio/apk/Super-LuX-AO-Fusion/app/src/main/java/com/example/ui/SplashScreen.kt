package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.KdfCustomIcons
import com.example.ui.components.KdfCustomMetallicIcon
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.KdfThemeManager
import com.example.ui.theme.KdfThemedAppBackground
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.SilverPlata
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay

/**
 * Animación de inicio de KDF STUDIO con una duración exacta de 5 segundos (5000 ms),
 * utilizando el Logo Oficial de la aplicación (R.drawable.img_kdf_logo) y sincronizada
 * con el estilo de paleta metálica CSS activa (Negro y Oro Metálico / Blanco y Plata Metálico / Tema).
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var logs by remember {
        mutableStateOf(
            listOf("[0.0s] Inicializando Núcleo Autónomo KDF STUDIO...")
        )
    }
    var progress by remember { mutableFloatStateOf(0f) }
    var elapsedSeconds by remember { mutableFloatStateOf(0.0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_logo_anim")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )
    val orbitalRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_ring"
    )

    // Duración exacta de 5 segundos (5000 ms = 50 pasos de 100 ms)
    LaunchedEffect(Unit) {
        val totalSteps = 50
        for (step in 1..totalSteps) {
            delay(100L)
            progress = step / totalSteps.toFloat()
            elapsedSeconds = step * 0.1f

            when (step) {
                10 -> logs = logs + "[1.0s] Aplicando Paleta Estilo Metálico CSS (${KdfThemeManager.cssPaletteMode.displayName})..."
                20 -> logs = logs + "[2.0s] Levantando Servidor IA Offline en 2º Plano (127.0.0.1:8080)..."
                30 -> logs = logs + "[3.0s] Activando Super-Resolución IA para Dispositivos de Gama Baja..."
                40 -> logs = logs + "[4.0s] Verificando Motor de Proyectos .ZIP / .APK y Auto-Reparación..."
                49 -> logs = logs + "[5.0s] Sistema KDF STUDIO 100% Operativo."
            }
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkObsidian)
            .systemBarsPadding()
    ) {
        // Imagen de fondo sincronizada con la paleta metálica CSS
        KdfThemedAppBackground(modifier = Modifier.fillMaxSize())

        // Botón rápido para saltar animación de arranque si el usuario desea entrar de inmediato
        OutlinedButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MetallicGold),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text("Entrar Ahora →", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }

        // Contenido central con el Logo de la Aplicación y anillos orbitales metálicos
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                // Anillo orbital metálico exterior giratorio (5 segundos por revolución)
                val primaryColor = MetallicGold
                val secondaryColor = SilverPlata
                val borderBrush = KdfThemeManager.effectiveBorderBrush

                Canvas(
                    modifier = Modifier
                        .size(224.dp)
                        .rotate(orbitalRotation)
                ) {
                    drawArc(
                        brush = borderBrush,
                        startAngle = 0f,
                        sweepAngle = 290f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.25f),
                        radius = size.minDimension / 2.15f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = secondaryColor,
                        radius = 5.dp.toPx(),
                        center = Offset(size.width / 2f, 4.dp.toPx())
                    )
                }

                // Medallón central con el Logo de la Aplicación
                Box(
                    modifier = Modifier
                        .size(182.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .border(2.5.dp, KdfThemeManager.effectiveBorderColor, CircleShape)
                        .background(SurfaceCard),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kdf_logo),
                        contentDescription = "Logo Oficial de la Aplicación KDF STUDIO",
                        colorFilter = KdfThemeManager.effectiveLogoColorFilter,
                        modifier = Modifier
                            .size(170.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KdfCustomMetallicIcon(
                    icon = KdfCustomIcons.StudioForgeEmblem,
                    size = 34.dp,
                    iconSize = 20.dp
                )
                Text(
                    text = "KDF STUDIO",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    ),
                    color = MetallicGold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "META-DEVOS · ESTILO METÁLICO CSS · NÚCLEO AUTÓNOMO",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                color = SilverPlata
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Barra de progreso de 5.0 segundos
            Column(
                modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MetallicGold,
                    trackColor = SurfaceCard
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Iniciando con Logo Oficial: ${"%.1f".format(elapsedSeconds)}s / 5.0s (${(progress * 100).toInt()}%)",
                    color = TextWhite,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Terminal inferior con logs de inicio de subsistemas durante los 5 segundos
        Surface(
            color = SurfaceCard.copy(alpha = 0.94f),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            border = androidx.compose.foundation.BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KdfCustomMetallicIcon(
                        icon = KdfCustomIcons.CyberTerminalEmblem,
                        size = 24.dp,
                        iconSize = 14.dp
                    )
                    Text(
                        text = "SECUENCIA DE ARRANQUE KDF (5.0 SEGUNDOS)",
                        color = MetallicGold,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                logs.forEach { logLine ->
                    Text(
                        text = logLine,
                        color = NeonGreen,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
