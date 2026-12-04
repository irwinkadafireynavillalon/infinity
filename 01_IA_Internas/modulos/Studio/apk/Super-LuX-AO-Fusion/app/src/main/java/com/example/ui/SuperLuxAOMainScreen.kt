package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Super LuX AO — Pantalla Principal Integrada
 *
 * Estructura solicitada:
 * - La interfaz principal es el CHATBOT (Super LuX AO).
 * - SOLO HABRÁ 3 BOTONES ARRIBA:
 *   1. [ Studio ] (Izquierda) -> Abre la interfaz con las funciones de KDF-Studio (remix-kdf-studio.zip),
 *                                respetando su interfaz y funciones.
 *   2. [ ⚡ Super LuX AO ] (En medio) -> Lleva directamente al Chatbot y a las configuraciones del servidor,
 *                                        conectando el Servidor (:8888) y el Orquestador (:4250).
 *   3. [ Tools ] (Derecha) -> Lleva a la aplicación KDF-Tools (kdf-tools.zip), respetando su interfaz y funciones.
 */
@Composable
fun SuperLuxAOMainScreen(
    onSpeakText: (String) -> Unit = {}
) {
    // 0 = Studio, 1 = Super LuX AO (Chatbot principal por defecto), 2 = Tools
    var selectedTopTab by rememberSaveable { mutableIntStateOf(1) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack),
        containerColor = CyberDeepBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090A14))
                    .statusBarsPadding()
            ) {
                // Barra Superior con EXACTAMENTE 3 BOTONES
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // BOTÓN 1: STUDIO (Izquierda)
                    Top3TabButton(
                        text = "Studio",
                        isSelected = selectedTopTab == 0,
                        activeColor = CyberGold,
                        activeBorder = CyberPurple,
                        onClick = { selectedTopTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("top_btn_studio")
                    )

                    // BOTÓN 2: SUPER LUX AO (En medio - Joya Central / Chatbot)
                    Top3TabButton(
                        text = "⚡ Super LuX AO",
                        isSelected = selectedTopTab == 1,
                        activeColor = CyberCyan,
                        activeBorder = CyberCyan,
                        onClick = { selectedTopTab = 1 },
                        modifier = Modifier
                            .weight(1.35f)
                            .height(42.dp)
                            .testTag("top_btn_superlux_ao")
                    )

                    // BOTÓN 3: TOOLS (Derecha)
                    Top3TabButton(
                        text = "Tools",
                        isSelected = selectedTopTab == 2,
                        activeColor = StatusOnlineGreen,
                        activeBorder = StatusOnlineGreen,
                        onClick = { selectedTopTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("top_btn_tools")
                    )
                }

                // Línea divisoria luminosa 3D
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = when (selectedTopTab) {
                                    0 -> listOf(CyberGold, CyberPurple, Color(0xFF1E2235))
                                    1 -> listOf(CyberPurple, CyberCyan, CyberGold)
                                    else -> listOf(Color(0xFF1E2235), StatusOnlineGreen, CyberCyan)
                                }
                            )
                        )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = selectedTopTab, label = "TopTabCrossfade") { tab ->
                when (tab) {
                    // INTERFAZ 1: KDF-STUDIO (Funciones completas del zip remix-kdf-studio)
                    0 -> {
                        MainScreen()
                    }

                    // INTERFAZ 2: SUPER LUX AO (Chatbot Principal + Configuración Servidor :8888 y Orquestador :4250)
                    1 -> {
                        SuperLuxChatView(
                            onNavigateToStudio = { selectedTopTab = 0 },
                            onNavigateToTools = { selectedTopTab = 2 },
                            onSpeakText = onSpeakText
                        )
                    }

                    // INTERFAZ 3: KDF-TOOLS (Aplicación completa de kdf-tools.zip)
                    2 -> {
                        KdfToolsView(
                            onSpeakText = onSpeakText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Botón ovalado 3D Cyberpunk para la barra de 3 botones
 */
@Composable
private fun Top3TabButton(
    text: String,
    isSelected: Boolean,
    activeColor: Color,
    activeBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)

    val backgroundBrush = if (isSelected) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF282E4F),
                Color(0xFF15182C)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF101220),
                Color(0xFF090A12)
            )
        )
    }

    val borderColor = if (isSelected) activeBorder else Color(0xFF23273D)

    Box(
        modifier = modifier
            .shadow(if (isSelected) 8.dp else 2.dp, shape, ambientColor = activeBorder, spotColor = activeBorder)
            .clip(shape)
            .background(Color(0xFF05060C))
            .clickable(onClick = onClick)
            .padding(bottom = if (isSelected) 3.dp else 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(backgroundBrush)
                .border(if (isSelected) 1.8.dp else 1.dp, borderColor, shape)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isSelected) activeColor else TextSilver,
                fontSize = if (text.contains("Super LuX")) 12.5.sp else 12.sp,
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                fontFamily = FontFamily.Default,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
