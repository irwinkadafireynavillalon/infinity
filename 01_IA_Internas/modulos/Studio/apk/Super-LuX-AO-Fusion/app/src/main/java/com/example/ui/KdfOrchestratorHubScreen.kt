package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.KdfOrchestratorClient
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Panel compacto e interactivo del Orquestador Maestro KDF-Studio (:8888 y Puerto IA :4250).
 * Se muestra tanto en la pantalla principal como en el Chatbot y en su propio módulo dedicado.
 */
@Composable
fun KdfOrchestratorMasterPanel(
    onOpenFullOrchestrator: (() -> Unit)? = null,
    onOpenChat: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTool by remember { mutableStateOf("android-cli") }
    var func3Command by remember { mutableStateOf("aapt2 compile --dir res -o build/resources.ap_") }
    var func4Command by remember { mutableStateOf("gh auth status && gcloud config list") }
    var func2Prompt by remember { mutableStateOf("Optimizar pipeline AAPT2/Java 8 y conexión multi-enlace :8888") }
    var func1OrderId by remember { mutableStateOf("ORD-KDF-2026-001") }
    var directChatPrompt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 0. MÓDULO DE INICIO DE SESIÓN Y VINCULACIÓN DE CUENTA GOOGLE (:8888 /api/v1/auth/google-link)
        GoogleAccountLinkCard()

        // 1. TARJETA DE IDENTIDAD EXCLUSIVA KADAFI & ENCABEZADOS OBLIGATORIOS
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
            border = BorderStroke(1.5.dp, MetallicGold),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "KDF-Studio · Edición Privada Exclusiva de Kadafi",
                                color = MetallicGold,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Prohibida para el público · Orquestador :8888 · IA Local :4250",
                                color = NeonGreen,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        color = NeonGreen.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonGreen)
                    ) {
                        Text(
                            ":8888 ACTIVO",
                            color = NeonGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                SelectionContainer {
                    Surface(
                        color = DarkObsidian,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "HEADERS HTTP OBLIGATORIOS & PARÁMETROS KDF-STUDIO:",
                                color = MetallicGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "• X-KDF-App: ${KdfOrchestratorClient.appIdHeader}\n" +
                                    "• X-KDF-Token: ${KdfOrchestratorClient.masterTokenHeader}\n" +
                                    "• Enlace Activo (:8888): ${KdfOrchestratorClient.activeBaseUrl}\n" +
                                    "• DNS AdGuard Sin Anuncios: ${KdfOrchestratorClient.dnsPrimary} / ${KdfOrchestratorClient.dnsSecondary}\n" +
                                    "• Puerto Interno IAs Locales: ${KdfOrchestratorClient.internalAiPort} (Activo: ${KdfOrchestratorClient.activeLocalModelId})",
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Selector Rápido de los 4 Enlaces por IP Numérica en Orden de Prioridad (:8888)
                Text(
                    "Enlaces por IP Numérica al Puerto 8888 (Sin localhost / 0.0.0.0):",
                    color = SilverPlata,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KdfOrchestratorClient.strictPriorityEndpoints.forEach { (label, url, _) ->
                        val isSelected = KdfOrchestratorClient.activeBaseUrl == url
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                KdfOrchestratorClient.activeBaseUrl = url
                                KdfOrchestratorClient.lastConnectionStatus = "Enlace activo fijado: $url"
                                KdfOrchestratorClient.saveConfig(context)
                                Toast.makeText(context, "Conectado a $url", Toast.LENGTH_SHORT).show()
                            },
                            label = {
                                Text(
                                    "$label ($url)",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MetallicGold.copy(alpha = 0.25f),
                                selectedLabelColor = MetallicGold
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.autoDetectBestEndpoint(context)
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_autodetect_8888"),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Router, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-Detectar :8888", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }

                    if (onOpenChat != null) {
                        OutlinedButton(
                            onClick = onOpenChat,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, NeonGreen),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chatbot Orquestador", color = NeonGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (onOpenFullOrchestrator != null) {
                        OutlinedButton(
                            onClick = onOpenFullOrchestrator,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("5 Funciones :8888", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 2. PANEL DE MODELOS DE IA LOCALES EN PUERTO INTERNO 4250 (/api/orchestrator/models)
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Modelos de IA Locales · Puerto Interno 4250",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "GET / POST /api/orchestrator/models -> set_active | remove",
                            color = SilverPlata,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.getLocalModelsPort4250()
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        border = BorderStroke(1.dp, NeonGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("GET /models", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                KdfOrchestratorClient.localModelsPort4250.forEach { model ->
                    val isActive = KdfOrchestratorClient.activeLocalModelId == model.modelId
                    Surface(
                        color = if (isActive) SurfaceCardElevated else DarkObsidian.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            if (isActive) 1.5.dp else 0.8.dp,
                            if (isActive) NeonGreen else SilverPlata.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        model.modelId,
                                        color = if (isActive) NeonGreen else MetallicGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "(${model.paramsSize})",
                                        color = SilverPlata,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    if (isActive) "ACTIVO EN PUERTO 4250" else if (model.isInstalled) "Disponible en Orquestador" else "Descargado / Quitado de RAM",
                                    color = if (isActive) NeonGreen else SilverPlata,
                                    fontSize = 10.sp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val res = KdfOrchestratorClient.manageLocalModelsPort4250(
                                                context = context,
                                                action = "set_active",
                                                modelId = model.modelId
                                            )
                                            Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isActive) NeonGreen else MetallicGold,
                                        contentColor = Color.Black
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(if (isActive) "Activo" else "Activar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val nextAction = if (model.isInstalled) "remove" else "install"
                                            val res = KdfOrchestratorClient.manageLocalModelsPort4250(
                                                context = context,
                                                action = nextAction,
                                                modelId = model.modelId
                                            )
                                            Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    border = BorderStroke(1.dp, if (model.isInstalled) NeonRed else NeonGreen),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(
                                        if (model.isInstalled) "Quitar" else "Cargar",
                                        color = if (model.isInstalled) NeonRed else NeonGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Instrucción rápida directa al Orquestador POST /api/orchestrator/chat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = directChatPrompt,
                        onValueChange = { directChatPrompt = it },
                        label = { Text("POST /api/orchestrator/chat (Instrucción de Kadafi)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val promptToSend = directChatPrompt.ifBlank { "Estado del Orquestador y modelo activo en puerto 4250" }
                            scope.launch {
                                val res = KdfOrchestratorClient.sendOrchestratorChat(context, promptToSend)
                                directChatPrompt = ""
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar al Orquestador", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 3. LAS 5 FUNCIONES DEL SERVIDOR (:8888)
        // FUNCIÓN 3: Suite de Ingeniería y Librerías CLI exclusiva de KDF-Studio
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Función 3 · Suite de Ingeniería & Librerías CLI (/api/v1/func3/studio-cli)",
                    color = MetallicGold,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KdfOrchestratorClient.func3CliTools.forEach { tool ->
                        val selected = selectedTool == tool
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTool = tool },
                            label = { Text(tool, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MetallicGold.copy(alpha = 0.25f),
                                selectedLabelColor = MetallicGold
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = func3Command,
                        onValueChange = { func3Command = it },
                        label = { Text("Comando ($selectedTool)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.callFunc3StudioCli(selectedTool, func3Command)
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Text("Ejecutar CLI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // FUNCIÓN 4: Administración de Cuentas GitHub, Google Cloud y 5 Cuentas IA
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, SilverPlata.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Función 4 · Cuentas GitHub, SSH, GCP & 5 Cuentas AI Studio",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "GET & POST /api/v1/func4/accounts (git / gh / gcloud)",
                            color = SilverPlata,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.getFunc4AccountsStatus()
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        border = BorderStroke(1.dp, NeonGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Ver Cuentas", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = func4Command,
                        onValueChange = { func4Command = it },
                        label = { Text("Comando git / gh / gcloud") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.runFunc4AccountCommand(func4Command)
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Text("Run Func 4", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // FUNCIÓN 2, FUNCIÓN 1 y FUNCIÓN 5 + ESCUDO ADGUARD DNS 94.140.14.14
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Funciones 1, 2 y 5 · IA Ilimitada Kadafi, Catálogo, Pagos & AdGuard DNS",
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )

                // Función 2: POST /api/v1/func2/ai-service
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = func2Prompt,
                        onValueChange = { func2Prompt = it },
                        label = { Text("Función 2 (code_engineering · IA Ilimitada)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.callFunc2AiService(func2Prompt, "code_engineering")
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                    ) {
                        Text("Func 2 IA", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Función 1 y 5 + AdGuard DNS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.getFunc1Catalog()
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, MetallicGold),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("Func1 Catálogo", color = MetallicGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.confirmFunc1Payment(func1OrderId)
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, MetallicGold),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("Confirmar Pago", color = MetallicGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.getFunc5Status()
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, SilverPlata),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("Func5 Status", color = TextWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.getAdGuardDnsStatus()
                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, NeonGreen),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("AdGuard DNS", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Consola de Salida en Vivo del Orquestador (:8888)
                SelectionContainer {
                    Surface(
                        color = DarkObsidian,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "SALIDA EN VIVO DEL ORQUESTADOR (${KdfOrchestratorClient.activeBaseUrl}):",
                                color = MetallicGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                KdfOrchestratorClient.lastFunctionOutput,
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KdfOrchestratorHubScreen(
    onNavigateToChat: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            KdfOrchestratorMasterPanel(
                onOpenChat = onNavigateToChat
            )
        }
    }
}
