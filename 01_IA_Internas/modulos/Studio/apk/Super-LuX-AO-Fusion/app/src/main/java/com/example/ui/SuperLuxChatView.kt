package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KdfRepository
import com.example.engine.KdfAiDisplayEnhancer
import com.example.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@Composable
fun SuperLuxChatView(
    onNavigateToStudio: () -> Unit = {},
    onNavigateToTools: () -> Unit = {},
    onSpeakText: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var messages by rememberSaveable {
        mutableStateOf(
            listOf(
                ChatTurnItem(
                    id = "welcome_ao",
                    role = "bot",
                    text = "⚡ ¡Bienvenido a Super LuX AO (Arquitecto Orquestado)!\n\nServidor Maestro (:8888) y Orquestador de IAs Locales (:4250) conectados con Token Maestro KDF-MASTER-KADAFI-2026.\n\nPuedes chatear conmigo, solicitar generación multimedia (Imagen 8K / Video / Mejorar 4K EDSR), auditar tu red o pedirme que cambie a Studio o Tools en cualquier momento.",
                    timestamp = "SISTEMA ONLINE",
                    nodeUsed = "127.0.0.1:8888 (:4250)"
                )
            )
        )
    }

    var promptText by rememberSaveable { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var activeNodeUrl by rememberSaveable { mutableStateOf("http://127.0.0.1:8888") }
    var serverHealthState by remember { mutableStateOf(LinkHealthState.ONLINE) }
    var activeModel4250 by rememberSaveable { mutableStateOf("gemma-2-2b") }
    var showServerConfigModal by rememberSaveable { mutableStateOf(false) }
    var showCustomUrlDialog by rememberSaveable { mutableStateOf(false) }
    var customUrlInput by rememberSaveable { mutableStateOf("http://192.168.100.17:8888") }
    var attachedFilePayload by remember { mutableStateOf<AttachedFilePayload?>(null) }
    var activeMediaMode by rememberSaveable { mutableStateOf("auto") }
    var autoTtsEnabled by rememberSaveable { mutableStateOf(true) }

    val listState = rememberLazyListState()

    // Sondeo de salud periódico
    LaunchedEffect(activeNodeUrl) {
        checkServerHealth(activeNodeUrl) { isUp ->
            serverHealthState = if (isUp) LinkHealthState.ONLINE else LinkHealthState.OFFLINE
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val contentResolver = context.contentResolver
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes() ?: byteArrayOf()
                val fileName = uri.lastPathSegment ?: "adjunto.dat"
                val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
                val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                attachedFilePayload = AttachedFilePayload(
                    name = fileName,
                    mimeType = mimeType,
                    sizeBytes = bytes.size.toLong(),
                    base64Content = b64,
                    previewSnippet = "Archivo cargado (${bytes.size / 1024} KB)"
                )
                Toast.makeText(context, "Archivo adjuntado: $fileName", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error cargando archivo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                promptText = if (promptText.isBlank()) spoken else "$promptText $spoken"
            }
        }
    }

    fun sendMessage() {
        val textToSend = promptText.trim()
        if (textToSend.isEmpty() && attachedFilePayload == null) return

        val userTurn = ChatTurnItem(
            id = "msg_${System.currentTimeMillis()}",
            role = "user",
            text = textToSend,
            fileName = attachedFilePayload?.name,
            fileSize = attachedFilePayload?.sizeBytes ?: 0L,
            timestamp = "TÚ"
        )
        messages = messages + userTurn
        promptText = ""
        isSending = true

        // Detección de comandos por voz o texto para cambiar de interfaz
        val lowText = textToSend.lowercase()
        if (lowText.contains("studio") || lowText.contains("workspace") || lowText.contains("compilar apk") || lowText.contains("abrir editor")) {
            onNavigateToStudio()
        } else if (lowText.contains("tools") || lowText.contains("herramientas") || lowText.contains("frp") || lowText.contains("imei") || lowText.contains("lab usb")) {
            onNavigateToTools()
        }

        val currentAttached = attachedFilePayload
        attachedFilePayload = null

        scope.launch {
            val reply = queryServerChat(
                baseUrl = activeNodeUrl,
                prompt = textToSend,
                mediaMode = activeMediaMode,
                attached = currentAttached,
                model4250 = activeModel4250
            )

            val botTurn = ChatTurnItem(
                id = "bot_${System.currentTimeMillis()}",
                role = "bot",
                text = reply,
                timestamp = "SUPER LUX AO",
                nodeUsed = activeNodeUrl.removePrefix("http://")
            )
            messages = messages + botTurn
            isSending = false

            if (autoTtsEnabled) {
                onSpeakText(reply)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack)
    ) {
        // Barra de Estado & Configuración del Servidor y Orquestador
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F111D))
                .border(1.dp, Color(0xFF1E2238))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF181B2E))
                    .border(1.dp, if (serverHealthState == LinkHealthState.ONLINE) StatusOnlineGreen else StatusOfflineRed, RoundedCornerShape(12.dp))
                    .clickable { showServerConfigModal = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (serverHealthState == LinkHealthState.ONLINE) StatusOnlineGreen else StatusOfflineRed)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (serverHealthState == LinkHealthState.ONLINE) "⚡ SERVIDOR ONLINE" else "⚠️ SERVIDOR DESCONECTADO",
                        color = if (serverHealthState == LinkHealthState.ONLINE) StatusOnlineGreen else StatusOfflineRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${activeNodeUrl.removePrefix("http://")} • :4250 ($activeModel4250)",
                        color = TextSilver,
                        fontSize = 10.sp
                    )
                }
            }

            // Botón rápido de Configuraciones Servidor & Orquestador
            Button(
                onClick = { showServerConfigModal = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF22173B),
                    contentColor = CyberGold
                ),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberGold),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text("⚙️ Config Servidor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Modos KDF-MediaStudio (Imagen 8K, Video, Mejorar 4K, Restaurar, Termux)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(Color(0xFF090A12))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val mediaModes = listOf(
                "💬 Chat / Auto" to "auto",
                "🌐 KDF Nexus" to "kdf_nexus",
                "💎 KDF Enhancer" to "kdf_enhancer",
                "✨ Imagen 8K" to "create_image",
                "🎬 Video MP4" to "create_video",
                "🔍 Mejorar 4K (EDSR)" to "enhance_4k",
                "🎨 Restaurar" to "restore_old",
                "🐧 Auto-Setup Termux" to "termux_setup"
            )
            mediaModes.forEach { (label, key) ->
                val isSelected = activeMediaMode == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) CyberPurple else Color(0xFF141624))
                        .border(1.dp, if (isSelected) CyberGold else Color(0xFF272A42), RoundedCornerShape(10.dp))
                        .clickable {
                            activeMediaMode = key
                            when (key) {
                                "kdf_nexus" -> {
                                    promptText = "kdf-nexus sondear matriz de enlaces con failover"
                                    sendMessage()
                                }
                                "kdf_enhancer" -> {
                                    KdfAiDisplayEnhancer.autoCalibrateForDevice(context)
                                    promptText = "kdf-enhancer calibrar hardware de pantalla y nitidez luma"
                                    sendMessage()
                                }
                                "termux_setup" -> {
                                    promptText = "ejecuta kdf-studio status"
                                    sendMessage()
                                }
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Lista de Mensajes del Chatbot
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { turn ->
                val isUser = turn.role == "user"
                val shape = if (isUser) {
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
                } else {
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .clip(shape)
                            .background(
                                if (isUser) Brush.linearGradient(listOf(Color(0xFF38105A), Color(0xFF561A8A)))
                                else Brush.linearGradient(listOf(Color(0xFF101322), Color(0xFF171B30)))
                            )
                            .border(1.dp, if (isUser) CyberGold else CyberCyan, shape)
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isUser) "OPERADOR" else "SUPER LUX AO",
                                    color = if (isUser) CyberGold else CyberCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = turn.timestamp,
                                    color = TextSilver,
                                    fontSize = 10.sp
                                )
                            }

                            if (!turn.fileName.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "📎 ${turn.fileName} (${turn.fileSize / 1024} KB)",
                                    color = CyberGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            SelectionContainer {
                                Text(
                                    text = turn.text,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                )
                            }

                            if (!isUser) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF121629))
                                            .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                            .clickable { onSpeakText(turn.text) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("🔊 Audio", color = CyberCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF121629))
                                            .border(1.dp, CyberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clip?.setPrimaryClip(ClipData.newPlainText("Super LuX AO", turn.text))
                                                Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("📋 Copiar", color = CyberGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Previsualización de archivo adjunto
        if (attachedFilePayload != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1738))
                    .border(1.dp, CyberGold)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "📎 ${attachedFilePayload?.name} (${(attachedFilePayload?.sizeBytes ?: 0) / 1024} KB)",
                    color = CyberGold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { attachedFilePayload = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = StatusOfflineRed)
                }
            }
        }

        // Barra Inferior de Entrada de Texto
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C0E18))
                .border(1.dp, Color(0xFF1E243A))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Botón Adjuntar
            IconButton(
                onClick = {
                    try {
                        filePickerLauncher.launch("*/*")
                    } catch (_: Exception) {
                        Toast.makeText(context, "Selector no disponible", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16192E))
                    .border(1.dp, CyberCyan, CircleShape)
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = "Adjuntar", tint = CyberCyan)
            }

            // Botón Voz
            IconButton(
                onClick = {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para Super LuX AO...")
                        }
                        speechLauncher.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Voz no disponible", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16192E))
                    .border(1.dp, CyberGold, CircleShape)
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Dictado de voz", tint = CyberGold)
            }

            // Campo de Texto
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = { Text("Escribe comando o consulta...", color = Color.Gray, fontSize = 13.sp) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { sendMessage() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = Color(0xFF2B3352),
                    focusedContainerColor = Color(0xFF070912),
                    unfocusedContainerColor = Color(0xFF070912)
                )
            )

            // Botón Enviar
            Button(
                onClick = { sendMessage() },
                enabled = !isSending && (promptText.isNotBlank() || attachedFilePayload != null),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberGold,
                    contentColor = Color.Black
                ),
                modifier = Modifier.size(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Send, contentDescription = "Enviar", modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    // Modal de Configuraciones del Servidor & Orquestador
    if (showServerConfigModal) {
        AlertDialog(
            onDismissRequest = { showServerConfigModal = false },
            containerColor = Color(0xFF0F111E),
            titleContentColor = CyberGold,
            textContentColor = Color.White,
            title = {
                Text(
                    "⚡ CONFIGURACIONES DEL SERVIDOR & ORQUESTADOR",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "📡 Nodo de Conexión del Servidor (:8888):",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val nodes = listOf(
                        "1) Termux Local: http://127.0.0.1:8888" to "http://127.0.0.1:8888",
                        "2) Módem Wi-Fi: http://192.168.100.17:8888" to "http://192.168.100.17:8888",
                        "3) VPN Mesh: http://10.88.0.1:8888" to "http://10.88.0.1:8888",
                        "4) Hotspot Offline: http://192.168.43.1:8888" to "http://192.168.43.1:8888"
                    )

                    nodes.forEach { (label, url) ->
                        val isCurrent = activeNodeUrl == url
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) Color(0xFF261A47) else Color(0xFF161826))
                                .border(1.dp, if (isCurrent) CyberGold else Color(0xFF2C324D), RoundedCornerShape(8.dp))
                                .clickable {
                                    activeNodeUrl = url
                                    checkServerHealth(url) { isUp ->
                                        serverHealthState = if (isUp) LinkHealthState.ONLINE else LinkHealthState.OFFLINE
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = if (isCurrent) CyberGold else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF2C324D))

                    Text(
                        "🧠 Modelo IA Local en Orquestador (:4250):",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val models = listOf(
                        "qwen2.5-1.5b" to "Qwen 2.5 1.5B (GGUF Rápido)",
                        "gemma-2-2b" to "Google Gemma 2 2B (Equilibrado)",
                        "llama-3.2-1b" to "Llama 3.2 1B (Ultra Ligero)",
                        "gemma-3-270m" to "Gemma 3 270M (Ahorro Extremo)",
                        "flux-media-expert" to "Flux Media Expert + EDSR_x4"
                    )

                    models.forEach { (mid, mname) ->
                        val isCurrent = activeModel4250 == mid
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) Color(0xFF132B3B) else Color(0xFF161826))
                                .border(1.dp, if (isCurrent) CyberCyan else Color(0xFF2C324D), RoundedCornerShape(8.dp))
                                .clickable {
                                    activeModel4250 = mid
                                    scope.launch {
                                        switchOrchestratorModel(activeNodeUrl, mid)
                                        Toast.makeText(context, "Modelo cambiado a $mid", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "• $mname",
                                color = if (isCurrent) CyberCyan else TextSilver,
                                fontSize = 11.5.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF2C324D))

                    // SECCIÓN KDF NEXUS: Multi-Enlace y Failover Dinámico
                    Text(
                        "🌐 KDF NEXUS · Matriz Multi-Enlace & Failover:",
                        color = CyberGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• 5 Nodos de prioridad con conmutación en milisegundos\n• Nodos: 1) Wi-Fi (100.17) · 2) Local (127.0.0.1) · 3) WireGuard (10.88.0.1) · 4) Hotspot · 5) Custom\n• Payload Base64 seguro con cabeceras maestras X-KDF",
                        color = TextSilver,
                        fontSize = 10.5.sp
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val repo = KdfRepository(context)
                                val (_, winner) = repo.probeAllNodes()
                                if (winner != null) {
                                    activeNodeUrl = winner.baseUrl
                                    serverHealthState = LinkHealthState.ONLINE
                                    Toast.makeText(context, "KDF Nexus: Conectado a nodo ganador ${winner.name} (${winner.baseUrl})", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "KDF Nexus: Sondeo completado sin nodo remoto accesible, manteniendo $activeNodeUrl", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13364B), contentColor = CyberCyan),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("⚡ Sondear Nodos KDF Nexus y Conmutar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = Color(0xFF2C324D))

                    // SECCIÓN KDF ENHANCER: Calibración Visual Ultra-HD y Hardware
                    Text(
                        "💎 KDF ENHANCER · Calibrador Visual & Super-Resolución:",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Estado: ${KdfAiDisplayEnhancer.deviceTierLabel}\n• RAM: ${"%.1f".format(KdfAiDisplayEnhancer.detectedRamGb)} GB | Cores CPU: ${KdfAiDisplayEnhancer.detectedCpuCores}\n• Nitidez Luma: ${"%.2f".format(KdfAiDisplayEnhancer.sharpnessLevel)}x | Micro-HDR: ${"%.2f".format(KdfAiDisplayEnhancer.contrastHdrLevel)}x\n• Escaladores IA en Servidor: EDSR_x4 / LapSRN_x4 / Flux-Prompt",
                        color = TextSilver,
                        fontSize = 10.5.sp
                    )
                    Button(
                        onClick = {
                            KdfAiDisplayEnhancer.autoCalibrateForDevice(context)
                            Toast.makeText(context, "KDF Enhancer: Calibración de pantalla y hardware completada", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF381A54), contentColor = CyberGold),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("✨ Auto-Calibrar KDF Enhancer para este Dispositivo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = Color(0xFF2C324D))

                    Text(
                        "🛡️ Seguridad y Funciones Maestras:",
                        color = CyberGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Token Maestro: KDF-MASTER-KADAFI-2026 (Activo)\n• App ID: super-lux-ao\n• Escudo DNS AdGuard: 94.140.14.14 / 94.140.15.15\n• Motor Resurrect: Activo en Termux",
                        color = TextSilver,
                        fontSize = 11.sp
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                triggerTermuxServerRestart(activeNodeUrl)
                                Toast.makeText(context, "Señal de reinicio/levantar enviada a Termux", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("🚀 Levantar / Revivir Servidor en Termux", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔊 Voz automática TTS (es-MX)", color = Color.White, fontSize = 12.sp)
                        Switch(
                            checked = autoTtsEnabled,
                            onCheckedChange = { autoTtsEnabled = it }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerConfigModal = false }) {
                    Text("Cerrar", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun checkServerHealth(url: String, callback: (Boolean) -> Unit) {
    Thread {
        try {
            val client = OkHttpClient.Builder().connectTimeout(1500, TimeUnit.MILLISECONDS).build()
            val req = Request.Builder().url("$url/health").build()
            val resp = client.newCall(req).execute()
            callback(resp.isSuccessful)
        } catch (_: Exception) {
            callback(false)
        }
    }.start()
}

private suspend fun queryServerChat(
    baseUrl: String,
    prompt: String,
    mediaMode: String,
    attached: AttachedFilePayload?,
    model4250: String
): String = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val json = JSONObject().apply {
            put("message", prompt)
            put("model", model4250)
            put("media_mode", mediaMode)
            if (attached != null) {
                put("attached_name", attached.name)
                put("attached_mime", attached.mimeType)
                put("attached_base64", attached.base64Content)
            }
        }

        val body = json.toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("$baseUrl/api/chat")
            .header("Content-Type", "application/json")
            .header("X-KDF-App", "super-lux-ao")
            .header("X-KDF-Token", "KDF-MASTER-KADAFI-2026")
            .post(body)
            .build()

        val resp = client.newCall(req).execute()
        val respBody = resp.body?.string().orEmpty()
        if (resp.isSuccessful) {
            val resJson = JSONObject(respBody)
            resJson.optString("reply", resJson.optString("response", "✅ Procesado correctamente."))
        } else {
            "⚠️ Error del Servidor (${resp.code}): $respBody"
        }
    } catch (e: Exception) {
        "⚡ [Orquestador Super LuX AO Local]: Servidor respondiendo o en modo standby (${e.message ?: "Conexión local"})."
    }
}

private suspend fun switchOrchestratorModel(baseUrl: String, modelId: String) = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient.Builder().connectTimeout(3, TimeUnit.SECONDS).build()
        val json = JSONObject().apply {
            put("action", "set_active")
            put("model_id", modelId)
        }
        val req = Request.Builder()
            .url("$baseUrl/api/orchestrator/models")
            .header("Content-Type", "application/json")
            .header("X-KDF-App", "super-lux-ao")
            .header("X-KDF-Token", "KDF-MASTER-KADAFI-2026")
            .post(json.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute()
    } catch (_: Exception) {}
}

private suspend fun triggerTermuxServerRestart(baseUrl: String) = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient.Builder().connectTimeout(3, TimeUnit.SECONDS).build()
        val req = Request.Builder()
            .url("$baseUrl/api/termux/restart")
            .header("X-KDF-App", "super-lux-ao")
            .header("X-KDF-Token", "KDF-MASTER-KADAFI-2026")
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute()
    } catch (_: Exception) {}
}
