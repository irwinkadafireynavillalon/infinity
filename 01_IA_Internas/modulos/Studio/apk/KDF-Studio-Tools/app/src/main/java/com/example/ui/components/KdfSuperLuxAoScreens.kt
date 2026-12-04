package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.*
import com.example.service.KdfForegroundOrchestratorService
import com.example.ui.theme.*
import com.example.viewmodel.KdfUiState
import kotlin.math.cos
import kotlin.math.sin

// Steampunk Fantasy Gold & Neon Violet Palette (#0C0D0D, #D4AF37, #9D4EDD)
val AoObsidianBg = Color(0xFF0C0D0D)
val AoDarkPanelBg = Color(0xFF171324)
val AoChatBubbleAiBg = Color(0xFF211C30)
val AoChatBubbleUserBg = Color(0xFF362A1E)
val AoMetallicGold = Color(0xFFD4AF37)
val AoBrightGold = Color(0xFFFFDF73)
val AoAntiqueBronze = Color(0xFF8C6D2E)
val AoNeonViolet = Color(0xFF9D4EDD)
val AoDeepViolet = Color(0xFF4A157A)
val AoLedGreen = Color(0xFF39FF14)
val AoLedAmber = Color(0xFFFFB300)

enum class AoTopSection {
    STUDIO,
    SERVIDOR_AO,
    TOOLS
}

/**
 * Header Superior Compacto con los Iconos Oficiales en Tamaño Pequeño (KDF Studio-Tools • Super LuX AO)
 * Muestra los 3 botones superiores [ STUDIO ] | [ SERVIDOR AO ] | [ TOOLS ] con los emblemas reales
 * en tamaño pequeño y el botón de Ajustes [ ⚙ ].
 */
@Composable
fun KdfSuperLuxAoHeader(
    activeSection: AoTopSection,
    onSelectSection: (AoTopSection) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogoModal: () -> Unit
) {
    Surface(
        color = AoObsidianBg,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(AoNeonViolet, AoMetallicGold, AoNeonViolet)),
                shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Mini Emblema Oficial (Tamaño Pequeño 30.dp)
            Image(
                painter = painterResource(id = R.drawable.kdf_ao_emblem),
                contentDescription = "Emblema KDF Studio-Tools",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, AoMetallicGold, RoundedCornerShape(8.dp))
                    .clickable { onOpenLogoModal() }
                    .testTag("ao_header_emblem_btn")
            )

            // [ STUDIO ] con icono pequeño de KDF-Studio
            AoHeaderDirectNavButton(
                text = "STUDIO",
                drawableResId = R.drawable.kdf_logo,
                selected = activeSection == AoTopSection.STUDIO,
                onClick = { onSelectSection(AoTopSection.STUDIO) },
                modifier = Modifier.weight(1f),
                tag = "ao_nav_studio_btn"
            )

            // [ SERVIDOR AO ] con icono pequeño de Super LuX AO
            AoHeaderDirectNavButton(
                text = "SERVIDOR AO",
                drawableResId = R.drawable.kdf_ao_emblem,
                selected = activeSection == AoTopSection.SERVIDOR_AO,
                onClick = { onSelectSection(AoTopSection.SERVIDOR_AO) },
                modifier = Modifier.weight(1.25f),
                tag = "ao_nav_servidor_btn"
            )

            // [ TOOLS ] con icono pequeño de KDF-Tools
            AoHeaderDirectNavButton(
                text = "TOOLS",
                drawableResId = R.drawable.kdf_ao_emblem,
                selected = activeSection == AoTopSection.TOOLS,
                onClick = { onSelectSection(AoTopSection.TOOLS) },
                modifier = Modifier.weight(1f),
                tag = "ao_nav_tools_btn"
            )

            // Botón [ ⚙ ] Ajustes Generales (Compacto 30.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E172E))
                    .border(1.dp, AoMetallicGold, CircleShape)
                    .clickable { onOpenSettings() }
                    .testTag("ao_open_settings_gear_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Ajustes",
                    tint = AoBrightGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AoHeaderDirectNavButton(
    text: String,
    drawableResId: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color(0xFF28183E) else Color(0xFF12101B),
        modifier = modifier
            .height(32.dp)
            .border(
                width = if (selected) 1.4.dp else 0.9.dp,
                color = if (selected) AoBrightGold else AoMetallicGold.copy(alpha = 0.55f),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = drawableResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .border(0.6.dp, AoMetallicGold, CircleShape)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) AoBrightGold else KdfSilverBright,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AoSectionIndicatorPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) AoDeepViolet else Color.Transparent,
        modifier = Modifier
            .then(
                if (selected) {
                    Modifier.border(1.dp, AoMetallicGold, RoundedCornerShape(50))
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) AoBrightGold else KdfSilver,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

/**
 * Fondo decorativo Steampunk con engranajes semitransparentes (Canvas)
 */
@Composable
fun KdfSteampunkGearsBackground(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val gearColor = AoMetallicGold.copy(alpha = 0.07f)
        val violetGlow = AoNeonViolet.copy(alpha = 0.05f)

        fun drawSteampunkGear(center: Offset, radius: Float, teeth: Int) {
            drawCircle(
                color = gearColor,
                radius = radius,
                center = center,
                style = Stroke(width = radius * 0.22f)
            )
            drawCircle(
                color = gearColor,
                radius = radius * 0.42f,
                center = center,
                style = Stroke(width = 4.dp.toPx())
            )
            for (i in 0 until teeth) {
                val angle = Math.toRadians((i * (360.0 / teeth)))
                val inner = radius * 0.85f
                val outer = radius * 1.18f
                drawLine(
                    color = gearColor,
                    start = Offset(
                        center.x + (inner * cos(angle)).toFloat(),
                        center.y + (inner * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outer * cos(angle)).toFloat(),
                        center.y + (outer * sin(angle)).toFloat()
                    ),
                    strokeWidth = (radius * 0.18f).coerceAtLeast(6f),
                    cap = StrokeCap.Square
                )
            }
        }

        drawSteampunkGear(Offset(size.width * 0.15f, size.height * 0.28f), 85.dp.toPx(), 12)
        drawSteampunkGear(Offset(size.width * 0.85f, size.height * 0.22f), 70.dp.toPx(), 10)
        drawSteampunkGear(Offset(size.width * 0.22f, size.height * 0.65f), 95.dp.toPx(), 14)
        drawSteampunkGear(Offset(size.width * 0.82f, size.height * 0.78f), 80.dp.toPx(), 12)

        drawCircle(
            brush = Brush.radialGradient(
                listOf(violetGlow, Color.Transparent)
            ),
            radius = size.minDimension * 0.6f,
            center = Offset(size.width * 0.5f, size.height * 0.45f)
        )
    }
}

/**
 * SECCIÓN SERVIDOR AO / SUPER LUX:
 * Conecta tanto la pantalla principal del Chatbot Operativo AO (Imagen 2) como el
 * Panel de Control SERVIDOR AO & SUPER LUX (Imagen 1 - Columna Superior Central).
 */
@Composable
fun KdfServidorAoMainScreen(
    uiState: KdfUiState,
    fontScaleMultiplier: Float,
    voiceRecognizedDraft: String,
    onConsumeVoiceDraft: () -> Unit,
    onAskOrchestratorAi: (String) -> Unit,
    onOpenFilePicker: () -> Unit,
    onClearAttachedFile: () -> Unit,
    onStartLiveVoiceCall: () -> Unit,
    onSpeakLastResponse: (String) -> Unit,
    onSelectLocalAiModel: (String) -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onAutoScanNetwork: () -> Unit,
    onSelectAncAgent: (AncRelayAgent) -> Unit = {},
    onTriggerRelayEvent: (String) -> Unit = {},
    onFetchRelayBitacora: () -> Unit = {},
    onCloseBitacoraPanel: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var promptText by remember { mutableStateOf("") }
    // 0 = Chatbot Operativo AO (Vista principal del teléfono), 1 = Consola Servidor AO & Balanceador Super LuX
    var subViewMode by remember { mutableIntStateOf(0) }
    var serverConnectionEnabled by remember { mutableStateOf(true) }
    var superLuxModelsEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(voiceRecognizedDraft) {
        if (voiceRecognizedDraft.isNotBlank()) {
            promptText = voiceRecognizedDraft
            onConsumeVoiceDraft()
        }
    }

    val latestAiText = uiState.aiExchanges.firstOrNull()?.aiResponse
        ?: "¡Bienvenido (AO)! ¿Cómo puedo ayudarte hoy con la orquestación?"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AoObsidianBg)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(AoNeonViolet, AoMetallicGold, AoNeonViolet)
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF130F1E))
    ) {
        // Steampunk Gears Background
        KdfSteampunkGearsBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Title + Sub-View Switcher + ANC Team Relay Selector
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KDF Studio-Tools • Super LuX AO",
                        fontSize = (12.5f * fontScaleMultiplier).sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        color = AoBrightGold
                    )
                    Text(
                        text = uiState.activeNetworkUrl.removePrefix("http://"),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00E5FF),
                        modifier = Modifier.clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenNetworkConfig()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Selector rápido entre "Chatbot Operativo AO" y "Servidor AO & Super LuX (LEDs & Logs)"
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AoSteampunkTabButton(
                        text = "💬 Chatbot Maestro AO",
                        selected = subViewMode == 0,
                        onClick = { subViewMode = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    AoSteampunkTabButton(
                        text = "📡 Servidor :8888 & :4250",
                        selected = subViewMode == 1,
                        onClick = { subViewMode = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Selector Compacto del Equipo de Agentes en Relevo (ANC Team: Claude, Gemini Pro, Antigravity, OpenClaw, Grok Bot, Ollama)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KdfRepositoryData.ancRelayAgents.forEach { agent ->
                        val isSel = uiState.selectedAncAgent.id == agent.id
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSel) Color(0xFF2C174A) else Color(0xFF14111E),
                            modifier = Modifier
                                .border(
                                    width = if (isSel) 1.3.dp else 0.8.dp,
                                    color = if (isSel) Color(0xFFFFD700) else Color(0xFF00E5FF).copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectAncAgent(agent)
                                }
                                .testTag("anc_agent_${agent.id}")
                        ) {
                            Text(
                                text = "${agent.badgeEmoji} ${agent.name}",
                                fontSize = 10.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSel) AoBrightGold else KdfSilverBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Acceso rápido a Relevo: [⚡ Iniciar Relevo] (POST /api/v1/trigger/event) y [📋 Ver Bitácora] (GET /api/v1/relay/bitacora)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF281642),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.2.dp, Color(0xFFFFD700), RoundedCornerShape(50))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTriggerRelayEvent(
                                    promptText.ifBlank {
                                        "Relevo Soberano ANC (${uiState.selectedAncAgent.name}): auditar y optimizar ${uiState.selectedCategory.name} con aprobación cruzada de OpenClaw"
                                    }
                                )
                            }
                            .testTag("anc_trigger_relay_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = "⚡ Iniciar Relevo (${uiState.selectedAncAgent.name})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AoBrightGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (uiState.showRelayBitacoraPanel) Color(0xFF0E2C36) else Color(0xFF151321),
                        modifier = Modifier
                            .weight(0.85f)
                            .border(1.2.dp, Color(0xFF00E5FF), RoundedCornerShape(50))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (uiState.showRelayBitacoraPanel) {
                                    onCloseBitacoraPanel()
                                } else {
                                    onFetchRelayBitacora()
                                }
                            }
                            .testTag("anc_view_bitacora_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (uiState.showRelayBitacoraPanel) "📋 Ocultar Bitácora" else "📋 Ver Bitácora (${uiState.relayBitacora.size})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (subViewMode == 0) {
                // =========================================================================
                // MODO 0: CHATBOT OPERATIVO AO + BITÁCORA DE RELEVO EN VIVO
                // =========================================================================
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    // Panel desplegable en vivo de la Bitácora de Relevo (GET /api/v1/relay/bitacora)
                    if (uiState.showRelayBitacoraPanel) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF0D131D),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.3.dp, Color(0xFF00E5FF), RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📋 BITÁCORA EN VIVO (GET /api/v1/relay/bitacora)",
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF00E5FF)
                                        )
                                        Text(
                                            text = "🦀 OpenClaw Audit",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AoBrightGold
                                        )
                                    }
                                    uiState.relayBitacora.take(4).forEach { entry ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF151B28),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(0.8.dp, AoMetallicGold.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${entry.id} • ${entry.agentName}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AoBrightGold
                                                    )
                                                    Text(
                                                        text = entry.status,
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = AoLedGreen
                                                    )
                                                }
                                                Text(
                                                    text = entry.mission,
                                                    fontSize = 9.5.sp,
                                                    color = KdfSilverBright
                                                )
                                                Text(
                                                    text = entry.crossApprovedBy,
                                                    fontSize = 9.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = Color(0xFF00E5FF)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Burbuja de Bienvenida Fija del Arquitecto Orquestador (AO)
                    item {
                        AoFramedChatBubble(
                            text = "¡Bienvenido (AO)! Agente activo: ${uiState.selectedAncAgent.badgeEmoji} ${uiState.selectedAncAgent.name} (${uiState.selectedAncAgent.role}). ¿Cómo puedo ayudarte hoy con la orquestación?",
                            isUser = false,
                            fontScale = fontScaleMultiplier,
                            onSpeak = { onSpeakLastResponse("¡Bienvenido Arquitecto Orquestador! ¿Cómo puedo ayudarte hoy con la orquestación?") }
                        )
                    }

                    // 2. Historial de Conversación en Vivo
                    items(uiState.aiExchanges.reversed(), key = { it.id }) { exchange ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Burbuja del Usuario (Derecha, tono bronce/oro oscuro)
                            AoFramedChatBubble(
                                text = exchange.userPrompt + (exchange.attachedFileName?.let { "\n📎 Adjunto: $it" } ?: ""),
                                isUser = true,
                                fontScale = fontScaleMultiplier,
                                onSpeak = { onSpeakLastResponse(exchange.userPrompt) }
                            )

                            // Burbuja de Respuesta AI (Izquierda, tono púrpura/obsidiana con marco dorado)
                            AoFramedChatBubble(
                                text = if (exchange.aiResponse.startsWith("AI:")) {
                                    exchange.aiResponse
                                } else {
                                    "AI: ${exchange.aiResponse}"
                                },
                                isUser = false,
                                subtitleCommand = exchange.suggestedCommand,
                                fontScale = fontScaleMultiplier,
                                onSpeak = { onSpeakLastResponse(exchange.aiResponse) }
                            )
                        }
                    }
                }
            } else {
                // =========================================================================
                // MODO 1: PANEL SERVIDOR AO & SUPER LUX (Exacto al diagrama central superior)
                // =========================================================================
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AoDarkPanelBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, AoMetallicGold, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Switch: Conexión del Servidor
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF120E1C))
                                        .border(1.dp, AoMetallicGold, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Conexión del Servidor",
                                            fontWeight = FontWeight.Bold,
                                            color = AoBrightGold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${uiState.activeNetworkUrl} • DNS ${KdfRepositoryData.ADGUARD_DNS_PRIMARY}",
                                            fontFamily = FontFamily.Monospace,
                                            color = KdfSilverBright,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Switch(
                                        checked = serverConnectionEnabled,
                                        onCheckedChange = {
                                            serverConnectionEnabled = it
                                            if (it) onAutoScanNetwork()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AoBrightGold,
                                            checkedTrackColor = AoDeepViolet
                                        )
                                    )
                                }

                                // 3 Barras LED Segmentadas (Verde / Ámbar / Dorado) como en la imagen
                                AoSegmentedLedMeterRow(
                                    icon = Icons.Default.WifiTethering,
                                    activeSegments = if (serverConnectionEnabled) 14 else 3,
                                    totalSegments = 18,
                                    activeColor = AoLedGreen,
                                    onActionClick = onOpenNetworkConfig
                                )
                                AoSegmentedLedMeterRow(
                                    icon = Icons.Default.SignalCellularAlt,
                                    activeSegments = if (serverConnectionEnabled) 13 else 2,
                                    totalSegments = 18,
                                    activeColor = AoLedGreen,
                                    onActionClick = onAutoScanNetwork
                                )
                                AoSegmentedLedMeterRow(
                                    icon = Icons.Default.Equalizer,
                                    activeSegments = if (superLuxModelsEnabled) 11 else 4,
                                    totalSegments = 18,
                                    activeColor = AoLedAmber,
                                    onActionClick = {}
                                )

                                // Switch: Modelos Super LuX AO (Puerto :4250 + Fallback LiteRT/Llama.cpp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF120E1C))
                                        .border(1.dp, AoMetallicGold, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Modelos Super LuX AO",
                                            fontWeight = FontWeight.Bold,
                                            color = AoBrightGold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Puerto :${KdfRepositoryData.INTERNAL_AI_PORT} (${uiState.activeLocalAiModelId}) + Fallback LiteRT",
                                            fontFamily = FontFamily.Monospace,
                                            color = KdfSilverBright,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Switch(
                                        checked = superLuxModelsEnabled,
                                        onCheckedChange = { superLuxModelsEnabled = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AoBrightGold,
                                            checkedTrackColor = AoDeepViolet
                                        )
                                    )
                                }

                                // Chips de selección de Modelo IA Local en puerto 4250
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KdfRepositoryData.localAiModels.forEach { model ->
                                        val isSelected = uiState.activeLocalAiModelId == model.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onSelectLocalAiModel(model.id) },
                                            label = {
                                                Text(
                                                    text = model.id,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AoDeepViolet,
                                                selectedLabelColor = AoBrightGold
                                            )
                                        )
                                    }
                                }

                                // Consola de Logs del Servidor AO (como en la imagen)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF09080E),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, AoMetallicGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                ) {
                                    SelectionContainer {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "[10:33:20 AM] - Conectado con el Servidor (${uiState.activeNetworkUrl})...",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = AoLedGreen
                                            )
                                            Text(
                                                text = "[10:33:22 AM] - Headers X-KDF-App: ${KdfRepositoryData.KDF_APP_ID} verificados.",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = KdfSilverBright
                                            )
                                            Text(
                                                text = "[10:33:24 AM] - Modelos Super LuX AO (:4250 ${uiState.activeLocalAiModelId}) activos.",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = AoBrightGold
                                            )
                                            uiState.consoleLogs.take(4).forEach { log ->
                                                Text(
                                                    text = "[${log.timestamp}] - ${log.module}: ${log.command}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    color = KdfSilver
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * BARRA INFERIOR PERMANENTE DE PROMPT Y COMUNICACIÓN (CHATBOT OPERATIVO AO)
 * Reemplaza la barra de navegación inferior tradicional y permanece fija abajo:
 * (+ Archivo) | (📞 Llamada en vivo) | (🔊 Escuchar) | (📋 Copiar) | [Prompt Input ⚙] | [Enviar ⚙]
 */
@Composable
fun KdfAoBottomPromptBar(
    uiState: KdfUiState,
    voiceRecognizedDraft: String,
    onConsumeVoiceDraft: () -> Unit,
    onAskOrchestratorAi: (String) -> Unit,
    onOpenFilePicker: () -> Unit,
    onClearAttachedFile: () -> Unit,
    onStartLiveVoiceCall: () -> Unit,
    onSpeakLastResponse: (String) -> Unit
) {
    val context = LocalContext.current
    var promptText by remember { mutableStateOf("") }

    LaunchedEffect(voiceRecognizedDraft) {
        if (voiceRecognizedDraft.isNotBlank()) {
            promptText = voiceRecognizedDraft
            onConsumeVoiceDraft()
        }
    }

    val latestAiText = uiState.aiExchanges.firstOrNull()?.aiResponse
        ?: "¡Bienvenido (AO)! ¿Cómo puedo ayudarte hoy con la orquestación?"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E0B16), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    listOf(AoNeonViolet, AoMetallicGold, AoBrightGold, AoMetallicGold, AoNeonViolet)
                ),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            )
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Vista previa si hay archivo Base64 adjunto
        uiState.attachedFile?.let { file ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1A1426),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AoMetallicGold, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📎 ${file.name} (${file.sizeBytes} B • Base64 listo)",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = AoBrightGold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = onClearAttachedFile,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Quitar", tint = KdfDanger)
                    }
                }
            }
        }

        // Fila de 4 botones circulares de utilidad + Campo de texto Prompt + Botón [Enviar ⚙]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // 1. Botón (+) para enviar archivos, fotos, video o imagen
            AoRoundIconActionButton(
                icon = Icons.Default.NoteAdd,
                contentDescription = "Enviar archivos, fotos, video o imagen",
                onClick = onOpenFilePicker,
                tag = "ao_attach_file_btn"
            )

            // 2. Botón (📞) Audio para llamada en vivo / micrófono STT
            AoRoundIconActionButton(
                icon = Icons.Default.Call,
                contentDescription = "Audio para llamada en vivo",
                onClick = onStartLiveVoiceCall,
                tag = "ao_live_audio_call_btn"
            )

            // 3. Botón (🔊) Escuchar respuesta (TTS es-MX)
            AoRoundIconActionButton(
                icon = Icons.Default.VolumeUp,
                contentDescription = "Escuchar respuesta",
                onClick = { onSpeakLastResponse(latestAiText) },
                tag = "ao_tts_listen_btn"
            )

            // 4. Botón (📋) Copiar respuesta al portapapeles
            AoRoundIconActionButton(
                icon = Icons.Default.ContentCopy,
                contentDescription = "Copiar respuesta",
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Respuesta AO", latestAiText))
                },
                tag = "ao_copy_response_btn"
            )

            // Campo de entrada Prompt estilizado en marco dorado con icono de engranaje
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF14111D))
                    .border(1.5.dp, AoMetallicGold, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BasicTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 12.5.sp
                        ),
                        cursorBrush = SolidColor(AoBrightGold),
                        decorationBox = { innerTextField ->
                            if (promptText.isEmpty()) {
                                Text(
                                    text = "Escribe tu prompt para AO...",
                                    color = KdfSilver.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ao_chat_input_field")
                    )
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = AoMetallicGold.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Botón [Enviar ⚙] estilizado en dorado y púrpura con engranaje
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .shadow(6.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF3E1E68),
                                Color(0xFF5A288C),
                                Color(0xFF38271D)
                            )
                        )
                    )
                    .border(1.8.dp, AoMetallicGold, RoundedCornerShape(50))
                    .clickable {
                        val toSend = if (promptText.isBlank()) {
                            "Optimizar el flujo de trabajo del Arquitecto Orquestador (AO) y verificar balance de carga."
                        } else {
                            promptText
                        }
                        onAskOrchestratorAi(toSend)
                        promptText = ""
                    }
                    .padding(horizontal = 14.dp)
                    .testTag("ao_send_chat_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Enviar",
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = AoBrightGold
                    )
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Enviar",
                        tint = AoMetallicGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AoFramedChatBubble(
    text: String,
    isUser: Boolean,
    fontScale: Float,
    subtitleCommand: String? = null,
    onSpeak: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isUser) AoChatBubbleUserBg else AoChatBubbleAiBg,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .shadow(6.dp, RoundedCornerShape(18.dp))
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        if (isUser) {
                            listOf(AoBrightGold, AoAntiqueBronze, AoMetallicGold)
                        } else {
                            listOf(AoMetallicGold, Color(0xFFB388FF), AoMetallicGold)
                        }
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .clickable { onSpeak() }
        ) {
            SelectionContainer {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = text,
                        fontSize = (14.5f * fontScale).sp,
                        color = AoBrightGold,
                        lineHeight = (20f * fontScale).sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (!subtitleCommand.isNullOrBlank()) {
                        Text(
                            text = "⚙ Script sugerido: $subtitleCommand",
                            fontSize = (10.5f * fontScale).sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFD1C4E9)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AoRoundIconActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String
) {
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF2B223C), Color(0xFF14101E))
                )
            )
            .border(1.5.dp, AoMetallicGold, CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = AoBrightGold,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AoSteampunkTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(AoDeepViolet, Color(0xFF311B4E)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF161321), Color(0xFF161321)))
                }
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) AoBrightGold else AoMetallicGold.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 7.dp, horizontal = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) AoBrightGold else KdfSilverBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AoSegmentedLedMeterRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeSegments: Int,
    totalSegments: Int,
    activeColor: Color,
    onActionClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AoBrightGold,
            modifier = Modifier.size(20.dp)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0910))
                .border(1.dp, AoMetallicGold.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            for (i in 0 until totalSegments) {
                val lit = i < activeSegments
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (lit) activeColor else Color(0xFF23202E)
                        )
                )
            }
        }

        Icon(
            imageVector = Icons.Default.AddCircleOutline,
            contentDescription = "Configurar",
            tint = AoMetallicGold,
            modifier = Modifier
                .size(20.dp)
                .clickable { onActionClick() }
        )
    }
}

/**
 * SECCIÓN [ STUDIO ] (Columna Central de Screenshot_20261105-110925_8af3c2e3.png):
 * Incluye:
 * 1) El IDE de código con explorador lateral de carpetas (Módulos de desarrollo, Proyectos, Editor de código)
 *    + Consola inferior (CONSOLA | EDITOR | DEBUG).
 * 2) El panel "Configuración General" de módulos y dependencias en tiempo real.
 */
@Composable
fun KdfStudioIdeAndConfigScreen(
    uiState: KdfUiState,
    onSelectScript: (ScriptModule) -> Unit,
    onRunScript: (ScriptModule) -> Unit,
    onSelectConfigIndex: (Int) -> Unit,
    onSaveYaml: (Int, String) -> Unit,
    onExportZip: () -> Unit,
    onImportZipFile: () -> Unit = {},
    onExecuteCustomCommand: (String) -> Unit
) {
    var studioMode by remember { mutableIntStateOf(0) } // 0 = IDE & Editor de Código, 1 = Configuración General de Módulos
    var selectedFolder by remember { mutableIntStateOf(0) }
    var bottomConsoleTab by remember { mutableIntStateOf(0) } // 0 = CONSOLA, 1 = EDITOR YAML, 2 = DEBUG
    var codeEditorContent by remember(uiState.selectedScriptForViewer) {
        mutableStateOf(
            if (uiState.selectedScriptForViewer.fileName.endsWith(".kt") || uiState.selectedScriptForViewer.fileName.endsWith(".java")) {
                uiState.selectedScriptForViewer.content
            } else {
                """
                package com.kdf.studio.ao

                import com.kdf.superlux.OrchestratorAO
                import com.kdf.tools.UsbDiagnosticEngine

                class MainOrchestratorAO {
                    fun executePipeline() {
                        val ao = OrchestratorAO(port = 8888, localAiPort = 4250)
                        ao.verifyMasterToken("KDF-MASTER-KADAFI-2026")
                        ao.runScript("${uiState.selectedScriptForViewer.path}")
                    }
                }
                """.trimIndent() + "\n\n" + uiState.selectedScriptForViewer.content
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AoObsidianBg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra compacta de acciones ZIP (KDF-Studio)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AoSteampunkTabButton(
                text = "📂 Importar ZIP",
                selected = false,
                onClick = onImportZipFile,
                modifier = Modifier.weight(1f)
            )
            AoSteampunkTabButton(
                text = "⚡ Exportar ZIP",
                selected = false,
                onClick = onExportZip,
                modifier = Modifier.weight(1f)
            )
            AoSteampunkTabButton(
                text = if (studioMode == 0) "⚙ Config Módulos" else "💻 Editor IDE",
                selected = true,
                onClick = { studioMode = if (studioMode == 0) 1 else 0 },
                modifier = Modifier.weight(1.2f)
            )
        }

        if (studioMode == 0) {
            // =========================================================================
            // VISTA IDE DE CÓDIGO (Exacta a "SECCIÓN STUDIO" en el diagrama)
            // =========================================================================
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AoDarkPanelBg,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.8.dp, AoMetallicGold, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header STUDIO con iconos de búsqueda y menú
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1D172B))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "STUDIO • ${uiState.selectedScriptForViewer.fileName}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AoBrightGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Compilar y Ejecutar",
                                tint = AoLedGreen,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onRunScript(uiState.selectedScriptForViewer) }
                            )
                            Icon(
                                imageVector = Icons.Default.FolderZip,
                                contentDescription = "Empaquetar ZIP",
                                tint = AoBrightGold,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onExportZip() }
                            )
                        }
                    }

                    HorizontalDivider(color = AoMetallicGold.copy(alpha = 0.5f))

                    // Cuerpo dividido: Barra lateral de carpetas doradas (Izquierda) + Editor de Código (Derecha)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        // Explorador Lateral de Carpetas (Módulos de desarrollo, Proyectos, Editor de código)
                        Column(
                            modifier = Modifier
                                .width(108.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF141020))
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val folders = listOf(
                                "Módulos de desarrollo",
                                "Módulos KDF-LuX",
                                "Proyectos AO",
                                "Editor de código"
                            )
                            folders.forEachIndexed { idx, title ->
                                val isSel = selectedFolder == idx
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) Color(0xFF291D3E) else Color(0xFF1B162A),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) AoBrightGold else AoMetallicGold.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedFolder = idx }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = title,
                                            tint = AoMetallicGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = title,
                                            fontSize = 9.5.sp,
                                            color = AoBrightGold,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 11.sp
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = AoMetallicGold.copy(alpha = 0.3f))

                            // Lista completa de archivos fusionados (ZIP importados + KDF-Studio + Super LuX AO + KDF-Tools)
                            val allScripts = (
                                uiState.ingestedZipScripts +
                                KdfRepositoryData.coreScripts +
                                KdfRepositoryData.deviceCategories.flatMap { it.scripts }
                            ).distinctBy { it.fileName }
                            allScripts.forEach { script ->
                                val active = script.fileName == uiState.selectedScriptForViewer.fileName
                                Text(
                                    text = "📄 ${script.fileName}",
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (active) AoBrightGold else KdfSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectScript(script) }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }

                        // Línea divisora vertical dorada
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(AoMetallicGold.copy(alpha = 0.5f))
                        )

                        // Panel Derecho: Editor de Código con numeración + Panel Inferior (CONSOLA | EDITOR | DEBUG)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            // Área de código con números de línea
                            Box(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxWidth()
                                    .background(Color(0xFF0E0C17))
                                    .padding(8.dp)
                            ) {
                                BasicTextField(
                                    value = codeEditorContent,
                                    onValueChange = { codeEditorContent = it },
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = AoBrightGold,
                                        lineHeight = 15.sp
                                    ),
                                    cursorBrush = SolidColor(AoNeonViolet),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            }

                            // Barra de pestañas inferior del IDE: CONSOLA | EDITOR | DEBUG
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1A1528))
                                    .border(0.8.dp, AoMetallicGold.copy(alpha = 0.5f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf("CONSOLA", "EDITOR YAML", "DEBUG").forEachIndexed { idx, tabTitle ->
                                    Text(
                                        text = tabTitle,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (bottomConsoleTab == idx) FontWeight.ExtraBold else FontWeight.Normal,
                                        color = if (bottomConsoleTab == idx) AoBrightGold else KdfSilver,
                                        modifier = Modifier.clickable { bottomConsoleTab = idx }
                                    )
                                }
                            }

                            // Contenido del panel inferior del IDE
                            Box(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxWidth()
                                    .background(Color(0xFF090810))
                                    .padding(8.dp)
                            ) {
                                when (bottomConsoleTab) {
                                    0 -> Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "public void executeAoBuild() { mainOrchestrator.run(\"${uiState.selectedScriptForViewer.fileName}\"); }",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.5.sp,
                                            color = Color(0xFF80CBC4)
                                        )
                                        uiState.consoleLogs.take(5).forEach { entry ->
                                            Text(
                                                text = "$ ${entry.command} -> ${entry.outputLines.firstOrNull() ?: "OK"}",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = KdfSilverBright
                                            )
                                        }
                                    }

                                    1 -> {
                                        val yamlContent = when (uiState.selectedConfigIndex) {
                                            1 -> uiState.editableDeviceModulesYaml
                                            2 -> uiState.editableOperationsYaml
                                            else -> uiState.editableCategoriesYaml
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(0 to "categories.yaml", 1 to "device_modules.yaml", 2 to "operations.yaml").forEach { (i, label) ->
                                                    Text(
                                                        text = "[$label]",
                                                        fontSize = 9.5.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = if (uiState.selectedConfigIndex == i) AoBrightGold else KdfSilver,
                                                        modifier = Modifier.clickable { onSelectConfigIndex(i) }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = yamlContent,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = KdfSilverBright
                                            )
                                        }
                                    }

                                    else -> Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = "[DEBUG AO] X-KDF-App: ${KdfRepositoryData.KDF_APP_ID}\n" +
                                                "[DEBUG AO] Endpoint: ${uiState.activeNetworkUrl}\n" +
                                                "[DEBUG AO] Local AI Port: :${KdfRepositoryData.INTERNAL_AI_PORT} (${uiState.activeLocalAiModelId})\n" +
                                                "[DEBUG AO] Estado Bootloader: Desbloqueado / Modo Seguro Listo",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = AoLedGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // VISTA "CONFIGURACIÓN GENERAL" (Exacta a la tarjeta inferior central del diagrama)
            // =========================================================================
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AoDarkPanelBg,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.8.dp, AoMetallicGold, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Columna izquierda: Árbol de módulos (Desarrollo, Proyectos, Scripts, Optimización, Herramientas, Servidor)
                    Column(
                        modifier = Modifier
                            .width(135.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "▾ MÓDULOS AO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoBrightGold
                        )
                        listOf(
                            "Desarrollo" to "run.sh",
                            "Proyectos" to "flash_aosp_gsi.sh",
                            "Scripts" to "unbrick_recovery.sh",
                            "Optimización" to "clean_memory.sh",
                            "Herramientas de..." to "disable_blocker.sh",
                            "Servidor de con..." to "edl_flasher.sh"
                        ).forEach { (folderName, cmd) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF161224),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AoMetallicGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable { onExecuteCustomCommand("./scripts/$cmd") }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = AoMetallicGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = folderName,
                                        fontSize = 10.sp,
                                        color = AoBrightGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Columna derecha: Tabla de Dependencias y Estado en Tiempo Real
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF100D1A))
                            .border(1.dp, AoMetallicGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Dependencias & Orquestación",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoBrightGold
                        )
                        HorizontalDivider(color = AoMetallicGold.copy(alpha = 0.4f))

                        listOf(
                            Triple("Orquestador HTTP :8888", "Activo", AoLedGreen),
                            Triple("IAs Locales :4250", uiState.activeLocalAiModelId, AoBrightGold),
                            Triple("DNS AdGuard", "94.140.14.14", AoLedGreen),
                            Triple("Puente USB/ADB/EDL", uiState.connectionMode.protocol.uppercase(), AoBrightGold),
                            Triple("Paquete kdf-tool.zip", "Listo", AoLedGreen)
                        ).forEach { (dep, status, col) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dep,
                                    fontSize = 10.5.sp,
                                    color = KdfSilverBright,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1E192E),
                                    modifier = Modifier.border(0.8.dp, col, RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = status,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = col,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        KdfGoldSilverButton(
                            text = "Exportar Paquete kdf-tool.zip",
                            icon = Icons.Default.FolderZip,
                            onClick = onExportZip,
                            height = 38.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * SECCIÓN [ TOOLS ] (Columna Derecha de Screenshot_20261105-110925_8af3c2e3.png):
 * Muestra las barras metálicas doradas de UTILIDADES / SERVIDOR TOOLS:
 * - Utilidades de sistema
 * - Scripts de automatización
 * - Optimización de sistema
 * - Herramientas y optimización
 * - Balanceo de carga
 * Y debajo integra la Matriz Completa Mewtwo Noir de 6 Categorías, los 5 Módulos Universales,
 * el Laboratorio USB Función 3 sin restricciones y las Funciones 1, 2, 4, 5 del Servidor.
 */
@Composable
fun KdfToolsSteampunkScreen(
    uiState: KdfUiState,
    onSelectCategory: (DeviceCategory) -> Unit,
    onSelectBrand: (String) -> Unit,
    onSelectProcessor: (String) -> Unit,
    onRunCategoryScript: (ScriptModule) -> Unit,
    onRunReloadRunSh: () -> Unit,
    onOpenLogoPreview: () -> Unit,
    onTriggerOperation: (UtilityOperation) -> Unit,
    onInspectScript: (String) -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onVerifyPermissions: () -> Unit,
    onExportZip: () -> Unit,
    onSelectFunc3Platform: (String) -> Unit,
    onSelectFunc3Operation: (Func3RepairOperation) -> Unit,
    onUpdateFunc3Command: (String) -> Unit,
    onExecuteFunc3: () -> Unit,
    onFetchCatalog: () -> Unit,
    onGenerateFolio: (String) -> Unit,
    onConfirmPayment: (String) -> Unit,
    onRunFunc2AiService: (String) -> Unit,
    onSyncFunc4Accounts: (String) -> Unit,
    onVerifyFunc5AndDns: () -> Unit,
    onQuickLabAction: (String, String, String) -> Unit = { _, _, _ -> }
) {
    val haptics = LocalHapticFeedback.current
    var wirelessIpTarget by remember { mutableStateOf("192.168.100.50:5555") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AoObsidianBg)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {

        // Tacómetro Circular HUD + Telemetría (Mewtwo Noir Hero Card)
        item {
            KdfLuxuryHeroCard(
                uiState = uiState,
                onOpenLogoPreview = onOpenLogoPreview,
                onOpenNetworkConfig = onOpenNetworkConfig
            )
        }

        // TALLER TÉCNICO USB E INALÁMBRICO (Acceso Directo 3D con Retroalimentación Háptica)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF110F1D),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFFFD700), Color(0xFF8A2BE2), Color(0xFF00E5FF))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ TALLER TÉCNICO USB E INALÁMBRICO (:8888)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AoBrightGold
                        )
                        Text(
                            text = "Func 1 & Func 3",
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF00E5FF)
                        )
                    }

                    // 1) Diagnóstico Rápido USB (Función 1: POST /api/v1/func1/usb-diagnostic)
                    AoSteampunkTabButton(
                        text = "🔌 Diagnóstico Rápido USB (POST /api/v1/func1/usb-diagnostic)",
                        selected = true,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onGenerateFolio("${uiState.selectedBrand} (${uiState.selectedProcessor})")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2) Cuadrícula 2x2 de Laboratorio de Reparación (Función 3: POST /api/v1/func3/usb-repair)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AoSteampunkTabButton(
                            text = "🔓 Bypass FRP Universal",
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickLabAction(
                                    "Android",
                                    "frp_bypass",
                                    "./scripts/disable_blocker.sh com.google.android.gsf.login no"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AoSteampunkTabButton(
                            text = "📡 Red / IMEI / NVRAM",
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickLabAction(
                                    "Android",
                                    "imei_network",
                                    "./scripts/edl_flasher.sh prog_firehose_ddr.elf bootloader.img radio.img"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AoSteampunkTabButton(
                            text = "📺 SmartTV / ⌚ WearOS Wi-Fi",
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickLabAction(
                                    "SmartTV Wi-Fi",
                                    "wireless_adb_tv_wear",
                                    "adb connect $wirelessIpTarget && ./scripts/tv_debloat_optimize.sh"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AoSteampunkTabButton(
                            text = "⚡ Bootloader & EDL 9008",
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onQuickLabAction(
                                    "Android",
                                    "bootloader_unlock",
                                    "./scripts/unlock_bootloader.sh flashing"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Campo compacto de IP ADB Wireless para SmartTV / WearOS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0A0A12))
                            .border(0.8.dp, AoMetallicGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ADB Wireless IP:",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF00E5FF)
                        )
                        BasicTextField(
                            value = wirelessIpTarget,
                            onValueChange = { wirelessIpTarget = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = AoBrightGold,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            cursorBrush = SolidColor(AoBrightGold),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }

        // Recarga ./run.sh
        item {
            KdfRunShReloadCard(
                onRunReloadScript = onRunReloadRunSh
            )
        }

        // Cuadrícula 2x3 de las 6 Categorías de Dispositivo
        item {
            KdfSixCategoriesMatrixCard(
                categories = KdfRepositoryData.deviceCategories,
                selectedCategory = uiState.selectedCategory,
                onSelectCategory = onSelectCategory
            )
        }

        // Matriz Activa con Marcas, Procesadores y los 5 Scripts en píldora dorada
        item {
            KdfActiveMatrixCategoryCard(
                uiState = uiState,
                onSelectBrand = onSelectBrand,
                onSelectProcessor = onSelectProcessor,
                onRunCategoryScript = onRunCategoryScript
            )
        }

        // Laboratorio USB Función 3 sin restricciones
        item {
            Func3UsbRepairLaboratoryCard(
                uiState = uiState,
                onSelectPlatform = onSelectFunc3Platform,
                onSelectOperation = onSelectFunc3Operation,
                onUpdateCommand = onUpdateFunc3Command,
                onExecuteFunc3 = onExecuteFunc3
            )
        }

        // Las 5 Herramientas Universales de Mantenimiento y Bootloader
        items(KdfRepositoryData.utilityOperations, key = { it.id }) { op ->
            LuxuryOperationCard(
                operation = op,
                onExecute = { onTriggerOperation(op) },
                onViewScript = { onInspectScript(op.scriptPath) }
            )
        }

        // Funciones 1, 2, 4, 5 del Servidor + Escudo DNS AdGuard
        item {
            ServerFunctionsControlSection(
                uiState = uiState,
                onFetchCatalog = onFetchCatalog,
                onGenerateFolio = onGenerateFolio,
                onConfirmPayment = onConfirmPayment,
                onRunFunc2AiService = onRunFunc2AiService,
                onSyncFunc4Accounts = onSyncFunc4Accounts,
                onVerifyFunc5AndDns = onVerifyFunc5AndDns
            )
        }
    }
}

/**
 * MODAL DE AJUSTES DE LA APP (AJUSTES GENERALES)
 * Exacto a la tarjeta inferior derecha de Screenshot_20261105-110925_8af3c2e3.png:
 * - ⚙ IDIOMAS (Español predeterminado / Sistema / English)
 * - AT TAMAÑO DE LETRA (Fuente) y accesibilidad
 * - 🛡 PERMISOS DEL SISTEMA + Servicio Persistente en Segundo Plano (strict-foreground)
 * - 🔧 AJUSTES DE CONEXIÓN + Personalización de Fondo + Sincronización con Google Drive
 */
@Composable
fun KdfAjustesGeneralesDialog(
    uiState: KdfUiState,
    selectedLanguage: String,
    onSelectLanguage: (String) -> Unit,
    fontScaleEnabled: Boolean,
    onToggleFontScale: (Boolean) -> Unit,
    foregroundServiceActive: Boolean,
    onToggleForegroundService: (Boolean) -> Unit,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onSyncGoogleDrive: () -> Unit,
    onVerifySystemPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AoDarkPanelBg,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(2.dp, AoMetallicGold, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Placa Dorada: AJUSTES GENERALES
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF281C3D), Color(0xFF45276B), Color(0xFF281C3D))
                            )
                        )
                        .border(1.5.dp, AoMetallicGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "⚙ AJUSTES GENERALES (SUPER LUX AO)",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = AoBrightGold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = AoBrightGold)
                    }
                }

                // 1. ⚙ IDIOMAS
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF120F1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, AoMetallicGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = AoMetallicGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "IDIOMAS (Español por defecto)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = AoBrightGold
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("ES-MX (Español)", "Auto (Sistema)", "EN (English)").forEach { lang ->
                                val isSel = selectedLanguage == lang
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) AoDeepViolet else Color(0xFF1B172A),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            1.dp,
                                            if (isSel) AoBrightGold else AoMetallicGold.copy(alpha = 0.5f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectLanguage(lang) }
                                ) {
                                    Text(
                                        text = lang,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) AoBrightGold else KdfSilverBright,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. AT TAMAÑO DE LETRA (Fuente)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF120F1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, AoMetallicGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "AT",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = AoMetallicGold
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "TAMAÑO DE LETRA (Fuente)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = AoBrightGold
                                )
                                Text(
                                    text = "Escalado de fuente y accesibilidad de lectura",
                                    fontSize = 10.5.sp,
                                    color = KdfSilverBright
                                )
                            }
                        }
                        Switch(
                            checked = fontScaleEnabled,
                            onCheckedChange = onToggleFontScale,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AoBrightGold,
                                checkedTrackColor = AoDeepViolet
                            )
                        )
                    }
                }

                // 3. 🛡 PERMISOS DEL SISTEMA & EJECUCIÓN PERSISTENTE EN SEGUNDO PLANO (strict-foreground)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF120F1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, AoMetallicGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = AoMetallicGold, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "PERMISOS DEL SISTEMA (strict-foreground)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = AoBrightGold
                                    )
                                    Text(
                                        text = "FOREGROUND_SERVICE • SYSTEM_ALERT_WINDOW • BATERÍA",
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = KdfSilverBright
                                    )
                                }
                            }
                            Switch(
                                checked = foregroundServiceActive,
                                onCheckedChange = { enabled ->
                                    onToggleForegroundService(enabled)
                                    val serviceIntent = Intent(context, KdfForegroundOrchestratorService::class.java)
                                    try {
                                        if (enabled) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                context.startForegroundService(serviceIntent)
                                            } else {
                                                context.startService(serviceIntent)
                                            }
                                        } else {
                                            context.stopService(serviceIntent)
                                        }
                                    } catch (_: Exception) {
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AoBrightGold,
                                    checkedTrackColor = AoDeepViolet
                                )
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KdfSilverGoldButton(
                                text = "Auditar Permisos",
                                icon = Icons.Default.VerifiedUser,
                                onClick = onVerifySystemPermissions,
                                height = 38.dp,
                                modifier = Modifier.weight(1f)
                            )
                            KdfGoldSilverButton(
                                text = "Ajustes Sistema",
                                icon = Icons.Default.SettingsApplications,
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = android.net.Uri.fromParts("package", context.packageName, null)
                                        })
                                    } catch (_: Exception) {
                                    }
                                },
                                height = 38.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4. 🔧 AJUSTES DE CONEXIÓN, FONDO Y SINCRONIZACIÓN GOOGLE DRIVE
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF120F1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, AoMetallicGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = AoMetallicGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AJUSTES DE CONEXIÓN, FONDO & GOOGLE DRIVE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = AoBrightGold
                            )
                        }

                        // Selector rápido de Temas / Fondo
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KdfLaunchTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = uiState.selectedTheme == theme,
                                    onClick = { onSelectTheme(theme) },
                                    label = { Text(theme.title, fontSize = 10.5.sp) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KdfSilverGoldButton(
                                text = "Red Multi-Enlace :8888",
                                icon = Icons.Default.Router,
                                onClick = {
                                    onDismiss()
                                    onOpenNetworkConfig()
                                },
                                height = 38.dp,
                                modifier = Modifier.weight(1f)
                            )
                            KdfGoldSilverButton(
                                text = "Sync Google Drive",
                                icon = Icons.Default.CloudSync,
                                onClick = onSyncGoogleDrive,
                                height = 38.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                KdfGoldSilverButton(
                    text = "Guardar y Volver a KDF STUDIO TOOLS Super LuX AO",
                    icon = Icons.Default.Check,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
