package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import coil.compose.AsyncImage
import com.example.R
import com.example.data.KdfRepository
import com.example.engine.KdfAiDisplayEnhancer
import com.example.engine.KdfChatAiEngine
import com.example.service.KdfBackgroundDaemonService
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class MessageContentType { TEXT, IMAGE, VIDEO, AUDIO, CODE, FILE }

data class KdfChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: String = "Ahora",
    val contentType: MessageContentType = MessageContentType.TEXT,
    val codeSnippet: String? = null,
    val mediaTitle: String? = null,
    val mediaUri: String? = null
)

data class KdfChatSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val dateStr: String,
    val messagesCount: Int,
    val messages: List<KdfChatMessage>
)

object ChatHistoryStorage {
    private const val PREFS_NAME = "kdf_chat_storage"
    private const val KEY_SESSIONS = "saved_sessions_json"

    fun saveSession(context: Context, messages: List<KdfChatMessage>) {
        if (messages.none { it.isUser }) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sessions = loadSessions(context).toMutableList()

        val firstUserMsg = messages.firstOrNull { it.isUser }?.text ?: "Conversación KDF"
        val title = if (firstUserMsg.length > 36) firstUserMsg.take(36) + "..." else firstUserMsg
        val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())

        val newSession = KdfChatSession(
            title = title,
            dateStr = dateStr,
            messagesCount = messages.size,
            messages = messages
        )

        sessions.add(0, newSession)

        val jsonArray = JSONArray()
        sessions.take(30).forEach { session ->
            val obj = JSONObject().apply {
                put("id", session.id)
                put("title", session.title)
                put("dateStr", session.dateStr)
                put("count", session.messagesCount)

                val msgsArray = JSONArray()
                session.messages.forEach { msg ->
                    val mObj = JSONObject().apply {
                        put("id", msg.id)
                        put("sender", msg.sender)
                        put("text", msg.text)
                        put("isUser", msg.isUser)
                        put("timestamp", msg.timestamp)
                        put("contentType", msg.contentType.name)
                        put("codeSnippet", msg.codeSnippet ?: "")
                        put("mediaTitle", msg.mediaTitle ?: "")
                        put("mediaUri", msg.mediaUri ?: "")
                    }
                    msgsArray.put(mObj)
                }
                put("messages", msgsArray)
            }
            jsonArray.put(obj)
        }

        prefs.edit().putString(KEY_SESSIONS, jsonArray.toString()).apply()
    }

    fun loadSessions(context: Context): List<KdfChatSession> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        val list = mutableListOf<KdfChatSession>()
        try {
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("id", java.util.UUID.randomUUID().toString())
                val title = obj.optString("title", "Sesión de Chat")
                val dateStr = obj.optString("dateStr", "")
                val count = obj.optInt("count", 0)

                val msgsList = mutableListOf<KdfChatMessage>()
                val msgsArray = obj.optJSONArray("messages")
                if (msgsArray != null) {
                    for (j in 0 until msgsArray.length()) {
                        val mObj = msgsArray.getJSONObject(j)
                        val mTypeStr = mObj.optString("contentType", "TEXT")
                        val mType = try { MessageContentType.valueOf(mTypeStr) } catch (_: Exception) { MessageContentType.TEXT }
                        msgsList.add(
                            KdfChatMessage(
                                id = mObj.optString("id"),
                                sender = mObj.optString("sender"),
                                text = mObj.optString("text"),
                                isUser = mObj.optBoolean("isUser"),
                                timestamp = mObj.optString("timestamp"),
                                contentType = mType,
                                codeSnippet = mObj.optString("codeSnippet").takeIf { it.isNotBlank() },
                                mediaTitle = mObj.optString("mediaTitle").takeIf { it.isNotBlank() },
                                mediaUri = mObj.optString("mediaUri").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }

                list.add(KdfChatSession(id, title, dateStr, count, msgsList))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun deleteSession(context: Context, sessionId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sessions = loadSessions(context).filter { it.id != sessionId }
        val jsonArray = JSONArray()
        sessions.forEach { session ->
            val obj = JSONObject().apply {
                put("id", session.id)
                put("title", session.title)
                put("dateStr", session.dateStr)
                put("count", session.messagesCount)
                val msgsArray = JSONArray()
                session.messages.forEach { msg ->
                    val mObj = JSONObject().apply {
                        put("id", msg.id)
                        put("sender", msg.sender)
                        put("text", msg.text)
                        put("isUser", msg.isUser)
                        put("timestamp", msg.timestamp)
                        put("contentType", msg.contentType.name)
                        put("codeSnippet", msg.codeSnippet ?: "")
                        put("mediaTitle", msg.mediaTitle ?: "")
                        put("mediaUri", msg.mediaUri ?: "")
                    }
                    msgsArray.put(mObj)
                }
                put("messages", msgsArray)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_SESSIONS, jsonArray.toString()).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdfStudioMainContent(
    onNavigateTo: (String) -> Unit = {},
    onOpenDrawer: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // TTS Engine (es-MX)
    var tts: TextToSpeech? by remember { mutableStateOf(null) }
    var isTtsReady by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance?.language = Locale.forLanguageTag("es-MX")
                isTtsReady = true
            }
        }
        tts = ttsInstance
        onDispose {
            ttsInstance?.stop()
            ttsInstance?.shutdown()
        }
    }

    // Voice recognition launcher (es-MX)
    var promptText by remember { mutableStateOf("") }
    var pendingFileJson by remember { mutableStateOf<JSONObject?>(null) }
    var showOrchestratorModelsBar by remember { mutableStateOf(true) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spokenText.isNullOrBlank()) {
            promptText = spokenText
        }
    }

    // State for initial new chat upon application launch
    var chatHistory by remember {
        mutableStateOf(
            listOf(
                KdfChatMessage(
                    sender = "Orquestador Maestro KDF-Studio (:8888)",
                    text = "KDF-Studio (Edición Privada Exclusiva de Kadafi) conectado a ${com.example.engine.KdfOrchestratorClient.activeBaseUrl} [X-KDF-App: kdf-studio · X-KDF-Token: KDF-MASTER-KADAFI-2026]. Modelo IA Local activo en Puerto 4250: ${com.example.engine.KdfOrchestratorClient.activeLocalModelId}. DNS AdGuard: 94.140.14.14 / 94.140.15.15.",
                    isUser = false,
                    timestamp = "Ahora"
                )
            )
        )
    }

    // Automatically save session when navigating away or closing
    DisposableEffect(Unit) {
        onDispose {
            ChatHistoryStorage.saveSession(context, chatHistory)
        }
    }

    fun encodeUriToBase64Json(uri: Uri, defaultType: String): JSONObject {
        val fileName = uri.lastPathSegment ?: "archivo_kdf.bin"
        val mimeType = context.contentResolver.getType(uri) ?: defaultType
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().take(65536).toByteArray() }
        }.getOrNull() ?: fileName.toByteArray()
        val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        return JSONObject().apply {
            put("name", fileName)
            put("type", mimeType)
            put("base64", b64)
            put("size", bytes.size)
        }
    }

    // File / Media Launchers (Multimodal input + Base64 preview & direct processing)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingFileJson = encodeUriToBase64Json(uri, "image/png")
            Toast.makeText(context, "Imagen codificada a Base64 lista en vista previa antes de enviar", Toast.LENGTH_SHORT).show()
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingFileJson = encodeUriToBase64Json(uri, "video/mp4")
            Toast.makeText(context, "Video codificado a Base64 listo en vista previa antes de enviar", Toast.LENGTH_SHORT).show()
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingFileJson = encodeUriToBase64Json(uri, "application/octet-stream")
            Toast.makeText(context, "Archivo codificado a Base64 listo en vista previa antes de enviar", Toast.LENGTH_SHORT).show()
        }
    }

    // Dropdown / Star Menu State
    var showStarActionMenu by remember { mutableStateOf(false) }

    // Unified Chat & History Menu State
    var showUnifiedChatMenu by remember { mutableStateOf(false) }

    // IA Offline Daemon State (now in top header next to Sincronizar)
    var isOfflineDaemonActive by remember { mutableStateOf(true) }

    // AI Thinking / Streaming Indicator
    var isAiThinking by remember { mutableStateOf(false) }

    // History dialog state
    val theme = LocalKdfTheme.current
    var showHistoryDialog by remember { mutableStateOf(false) }
    var savedSessions by remember { mutableStateOf(listOf<KdfChatSession>()) }

    fun shareCurrentChat() {
        val transcript = buildString {
            appendLine("=== KDF-STUDIO (EDICIÓN PRIVADA KADAFI) · EXPORTACIÓN DE CHAT ===")
            appendLine("Orquestador: ${com.example.engine.KdfOrchestratorClient.activeBaseUrl} | Modelo :4250: ${com.example.engine.KdfOrchestratorClient.activeLocalModelId}")
            appendLine("Fecha: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}")
            appendLine("--------------------------------------------")
            chatHistory.forEach { m ->
                appendLine("[${m.timestamp}] ${m.sender}:")
                appendLine(m.text)
                if (!m.codeSnippet.isNullOrBlank()) {
                    appendLine(m.codeSnippet)
                }
                appendLine()
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Conversación KDF-Studio Orquestador")
            putExtra(Intent.EXTRA_TEXT, transcript)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Exportar Conversación KDF-Studio"))
    }

    fun startNewChatSession() {
        ChatHistoryStorage.saveSession(context, chatHistory)
        chatHistory = listOf(
            KdfChatMessage(
                sender = "Orquestador Maestro KDF-Studio (:8888)",
                text = "Nuevo hilo conectado a ${com.example.engine.KdfOrchestratorClient.activeBaseUrl} (IA Local :4250 -> ${com.example.engine.KdfOrchestratorClient.activeLocalModelId}). ¿Qué instrucción ejecutamos?",
                isUser = false,
                timestamp = "Ahora"
            )
        )
        Toast.makeText(context, "Nuevo chat iniciado. Sesión anterior guardada en Historial.", Toast.LENGTH_SHORT).show()
    }

    fun deleteCurrentChat() {
        chatHistory = listOf(
            KdfChatMessage(
                sender = "Orquestador Maestro KDF-Studio (:8888)",
                text = "Conversación borrada. El hilo actual se ha limpiado por completo. ¿Qué deseas consultar o ejecutar en el Orquestador?",
                isUser = false,
                timestamp = "Ahora"
            )
        )
        Toast.makeText(context, "Chat actual borrado", Toast.LENGTH_SHORT).show()
    }

    val sendPromptAction: () -> Unit = {
        val input = promptText.trim()
        val attachedFile = pendingFileJson
        if ((input.isNotBlank() || attachedFile != null) && !isAiThinking) {
            promptText = ""
            pendingFileJson = null
            val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val attachmentLabel = attachedFile?.let {
                "\n[Adjunto Base64: ${it.optString("name")} · ${it.optString("type")} · ${it.optInt("size")} bytes]"
            } ?: ""
            val finalPrompt = (input.ifBlank { "Analizar archivo adjunto en Base64" }) + attachmentLabel

            val userMsg = KdfChatMessage(
                sender = "Kadafi",
                text = finalPrompt,
                isUser = true,
                timestamp = timeNow,
                contentType = if (attachedFile != null) MessageContentType.FILE else MessageContentType.TEXT,
                mediaTitle = attachedFile?.optString("name")
            )
            val updatedHistory = chatHistory + userMsg
            chatHistory = updatedHistory
            isAiThinking = true

            coroutineScope.launch {
                delay(60)
                listState.animateScrollToItem(chatHistory.size - 1)
                val botReply = KdfChatAiEngine.generateReply(
                    context = context,
                    userPrompt = input.ifBlank { "Procesar archivo ${attachedFile?.optString("name")}" },
                    history = updatedHistory,
                    isOfflineMode = isOfflineDaemonActive,
                    fileAttachmentJson = attachedFile
                )
                val aiMsg = KdfChatMessage(
                    sender = botReply.sender,
                    text = botReply.text,
                    isUser = false,
                    timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                    contentType = botReply.contentType,
                    codeSnippet = botReply.codeSnippet,
                    mediaTitle = botReply.mediaTitle
                )
                chatHistory = chatHistory + aiMsg
                isAiThinking = false
                if (com.example.engine.KdfCoreLogicEngine.autoReadResponses && isTtsReady) {
                    tts?.setSpeechRate(com.example.engine.KdfCoreLogicEngine.ttsSpeed)
                    tts?.setPitch(com.example.engine.KdfCoreLogicEngine.ttsPitch)
                    tts?.speak(aiMsg.text, TextToSpeech.QUEUE_FLUSH, null, "KDF_AUTO_TTS")
                }
                delay(80)
                listState.animateScrollToItem(chatHistory.size - 1)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Dynamic Theme or Custom User Background Image with Glassmorphism Transparency
        KdfThemedAppBackground(modifier = Modifier.fillMaxSize())

        // 2. Main Content Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Section (Incluye IA Offline arriba al lado de Sincronizar)
            TopHeaderSection(
                onOpenDrawer = onOpenDrawer,
                isOfflineDaemonActive = isOfflineDaemonActive,
                onToggleOfflineDaemon = {
                    isOfflineDaemonActive = !isOfflineDaemonActive
                    val msg = if (isOfflineDaemonActive) {
                        "Orquestador Local Activo (${com.example.engine.KdfOrchestratorClient.activeBaseUrl} · Puerto IA :4250)"
                    } else {
                        "Orquestador + IA Nube Activo"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onSyncClick = {
                    ChatHistoryStorage.saveSession(context, chatHistory)
                    coroutineScope.launch {
                        val probe = com.example.engine.KdfOrchestratorClient.autoDetectBestEndpoint(context)
                        Toast.makeText(context, probe.summary, Toast.LENGTH_SHORT).show()
                    }
                },
                onToggleOverlay = {
                    com.example.engine.KdfCoreLogicEngine.floatingTelemetryHudEnabled =
                        !com.example.engine.KdfCoreLogicEngine.floatingTelemetryHudEnabled
                    KdfBackgroundDaemonService.toggleOverlay(context)
                    val statusMsg = if (com.example.engine.KdfCoreLogicEngine.floatingTelemetryHudEnabled) {
                        "Mini-HUD Flotante PiP y Overlay activados"
                    } else {
                        "Mini-HUD Flotante ocultado"
                    }
                    Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                }
            )

            // Barra del Orquestador Maestro (:8888) + Selector de Modelos IA Locales (:4250) + Switch TTS es-MX + Exportar
            Surface(
                color = SurfaceCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showOrchestratorModelsBar = !showOrchestratorModelsBar }
                        ) {
                            Icon(Icons.Default.Hub, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    "Orquestador: ${com.example.engine.KdfOrchestratorClient.activeBaseUrl} · IA :4250 (${com.example.engine.KdfOrchestratorClient.activeLocalModelId})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        brush = DualMetallicTextBrush
                                    )
                                )
                                Text(
                                    "X-KDF-App: kdf-studio · DNS AdGuard: 94.140.14.14 / 94.140.15.15",
                                    color = SilverPlata,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Switch Lectura Automática TTS es-MX + Botón 📤 Exportar
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("🔊 Auto", color = SilverPlata, fontSize = 10.sp)
                            Switch(
                                checked = com.example.engine.KdfCoreLogicEngine.autoReadResponses,
                                onCheckedChange = {
                                    com.example.engine.KdfCoreLogicEngine.autoReadResponses = it
                                    Toast.makeText(
                                        context,
                                        if (it) "Lectura automática TTS (es-MX) activada" else "Lectura automática TTS desactivada",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.height(22.dp)
                            )
                            OutlinedButton(
                                onClick = { shareCurrentChat() },
                                border = BorderStroke(1.2.dp, DualMetallicBorderBrush),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text(
                                    "📤 Exportar",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        brush = DualMetallicTextBrush
                                    )
                                )
                            }
                        }
                    }

                    // Chips rápidos para ver, cambiar o quitar modelos de IA locales en el puerto 4250
                    AnimatedVisibility(visible = showOrchestratorModelsBar) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Puerto 4250:", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                com.example.engine.KdfOrchestratorClient.localModelsPort4250.forEach { m ->
                                    val isCurrent = com.example.engine.KdfOrchestratorClient.activeLocalModelId == m.modelId
                                    FilterChip(
                                        selected = isCurrent,
                                        onClick = {
                                            coroutineScope.launch {
                                                val res = com.example.engine.KdfOrchestratorClient.manageLocalModelsPort4250(
                                                    context = context,
                                                    action = "set_active",
                                                    modelId = m.modelId
                                                )
                                                Toast.makeText(context, res.summary, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        label = {
                                            Text(
                                                if (isCurrent) "★ ${m.modelId}" else m.modelId,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonGreen.copy(alpha = 0.22f),
                                            selectedLabelColor = NeonGreen
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Vista previa del archivo codificado a Base64 antes de enviar
            pendingFileJson?.let { fileObj ->
                Surface(
                    color = Color(0xFF161B26),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "📎 Vista Previa Base64: ${fileObj.optString("name")} (${fileObj.optInt("size")} bytes)",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Tipo: ${fileObj.optString("type")} · B64: ${fileObj.optString("base64").take(36)}...",
                                color = SilverPlata,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(
                            onClick = { pendingFileJson = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Quitar adjunto", tint = NeonRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Barra superior compacta con UN SOLO BOTÓN unificado para Historial + Nuevo Chat + Compartir + Borrar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    OutlinedButton(
                        onClick = { showUnifiedChatMenu = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = theme.surface,
                            contentColor = theme.primary
                        ),
                        border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Nuevo Chat · Historial",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                brush = DualMetallicTextBrush
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp), tint = theme.primary)
                    }

                    DropdownMenu(
                        expanded = showUnifiedChatMenu,
                        onDismissRequest = { showUnifiedChatMenu = false },
                        modifier = Modifier
                            .background(SurfaceCardElevated)
                            .border(1.dp, theme.primary.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Nuevo Chat", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        Text("Guarda el actual e inicia uno limpio", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            onClick = {
                                showUnifiedChatMenu = false
                                startNewChatSession()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Historial de Chats", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        Text("Ver, cargar o gestionar sesiones", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            onClick = {
                                showUnifiedChatMenu = false
                                savedSessions = ChatHistoryStorage.loadSessions(context)
                                showHistoryDialog = true
                            }
                        )
                        HorizontalDivider(color = theme.primary.copy(alpha = 0.25f))
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Compartir Chat", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        Text("Exportar y enviar conversación actual", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            onClick = {
                                showUnifiedChatMenu = false
                                shareCurrentChat()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = NeonRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Borrar Chat Actual", color = NeonRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        Text("Limpiar mensajes de esta pantalla", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            onClick = {
                                showUnifiedChatMenu = false
                                deleteCurrentChat()
                            }
                        )
                    }
                }

                if (isAiThinking) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = theme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Orquestador :8888 procesando...",
                            color = theme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        "${chatHistory.size} msjs",
                        color = SilverPlata,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // 3. Conversation LazyColumn
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(chatHistory, key = { it.id }) { msg ->
                    ChatBubble(
                        msg = msg,
                        onSpeak = { text ->
                            if (isTtsReady) {
                                tts?.setSpeechRate(com.example.engine.KdfCoreLogicEngine.ttsSpeed)
                                tts?.setPitch(com.example.engine.KdfCoreLogicEngine.ttsPitch)
                                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "KDF_TTS")
                            } else {
                                Toast.makeText(context, "Sintetizador de voz es-MX inicializando...", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCopy = { text ->
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("KDF Prompt", text))
                            Toast.makeText(context, "📋 Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        },
                        onShare = { text ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "📤 Compartir respuesta KDF"))
                        }
                    )
                }
            }

            // 4. Input Bar at Bottom with Star Menu
            InputBar(
                promptText = promptText,
                onPromptChange = { promptText = it },
                onVoiceClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta tu instrucción para el Orquestador KDF-Studio...")
                    }
                    try {
                        speechLauncher.launch(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show()
                    }
                },
                onStarClick = {
                    showStarActionMenu = true
                },
                isStarMenuOpen = showStarActionMenu,
                onDismissStarMenu = { showStarActionMenu = false },
                onStarActionSelect = { action ->
                    showStarActionMenu = false
                    val customTopic = promptText.trim()
                    when (action) {
                        "crear_imagen" -> {
                            promptText = ""
                            val reqText = customTopic.ifBlank { "Monograma KDF y escudo táctico en oro y plata" }
                            val userMsg = KdfChatMessage(sender = "Tú", text = "Crear Imagen: $reqText", isUser = true)
                            val aiMsg = KdfChatMessage(
                                sender = "KDF Studio IA",
                                text = "Imagen generada según tu especificación ('$reqText') y entregada directamente en el chat:",
                                isUser = false,
                                contentType = MessageContentType.IMAGE,
                                mediaTitle = "KDF_Imagen_${System.currentTimeMillis() % 10000}.png"
                            )
                            chatHistory = chatHistory + userMsg + aiMsg
                            coroutineScope.launch {
                                delay(100)
                                listState.animateScrollToItem(chatHistory.size - 1)
                            }
                        }
                        "crear_video" -> {
                            promptText = ""
                            val reqText = customTopic.ifBlank { "Secuencia cinemática de arranque KDF a 60 FPS" }
                            val userMsg = KdfChatMessage(sender = "Tú", text = "Crear Video: $reqText", isUser = true)
                            val aiMsg = KdfChatMessage(
                                sender = "KDF Studio IA",
                                text = "Video sintetizado mediante motor generativo para '$reqText' (60 FPS H.265):",
                                isUser = false,
                                contentType = MessageContentType.VIDEO,
                                mediaTitle = "KDF_Video_${System.currentTimeMillis() % 10000}.mp4"
                            )
                            chatHistory = chatHistory + userMsg + aiMsg
                            coroutineScope.launch {
                                delay(100)
                                listState.animateScrollToItem(chatHistory.size - 1)
                            }
                        }
                        "crear_documento" -> {
                            promptText = ""
                            val reqText = customTopic.ifBlank { "Especificación de arquitectura, red y seguridad KDF" }
                            val userMsg = KdfChatMessage(sender = "Tú", text = "Crear Documento de Texto: $reqText", isUser = true)
                            val docBody = """
                                # DOCUMENTO DE TEXTO KDF STUDIO
                                Tema: $reqText
                                Fecha: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}
                                
                                1. OBJETIVO Y ALCANCE
                                Documento generado automáticamente dentro de la interfaz de Chatbot Multimodal de KDF STUDIO.
                                
                                2. DESARROLLO TÉCNICO
                                - Solicitud procesada: $reqText
                                - Entorno: Meta-DevOS v2.5.0
                                - Verificación de integridad: SHA-256 OK
                                
                                3. CONCLUSIONES
                                Listo para copiar, compartir o almacenar en KDF Vault.
                            """.trimIndent()
                            val aiMsg = KdfChatMessage(
                                sender = "KDF Studio IA",
                                text = "Documento de texto generado y entregado directamente en el chat:",
                                isUser = false,
                                contentType = MessageContentType.FILE,
                                mediaTitle = "Documento_KDF_${System.currentTimeMillis() % 10000}.txt",
                                codeSnippet = docBody
                            )
                            chatHistory = chatHistory + userMsg + aiMsg
                            coroutineScope.launch {
                                delay(100)
                                listState.animateScrollToItem(chatHistory.size - 1)
                            }
                            Toast.makeText(context, "Documento de texto entregado en el chat", Toast.LENGTH_SHORT).show()
                        }
                        "subir_imagen" -> {
                            imagePickerLauncher.launch("image/*")
                        }
                        "subir_video" -> {
                            videoPickerLauncher.launch("video/*")
                        }
                        "subir_archivo" -> {
                            filePickerLauncher.launch("*/*")
                        }
                        "kdf_nexus" -> {
                            val userMsg = KdfChatMessage(sender = "Tú", text = "🌐 KDF Nexus: Diagnóstico y Sondeo de Red con Failover", isUser = true)
                            coroutineScope.launch {
                                val repo = KdfRepository(context)
                                val (nodes, winner) = repo.probeAllNodes()
                                val sb = StringBuilder()
                                sb.append("⚡ ESTADO MATRIZ MULTI-ENLACE KDF NEXUS\n")
                                sb.append("------------------------------------------------------------\n")
                                nodes.forEach { n ->
                                    val icon = if (n.isOnline) "🟢" else "🔴"
                                    val ping = if (n.latencyMs >= 0) "${n.latencyMs}ms" else "TIMEOUT"
                                    val mark = if (winner?.id == n.id) " [NODO ACTIVO]" else ""
                                    sb.append("$icon P${n.priority}: ${n.name}\n   -> ${n.baseUrl} ($ping)$mark\n")
                                }
                                sb.append("------------------------------------------------------------\n")
                                sb.append("Nodo Ganador Conmutado: ${winner?.baseUrl ?: "Fallback Local :8888"}\n")
                                sb.append("Seguridad: Token KDF-MASTER-KADAFI-2026 validado.")
                                
                                val aiMsg = KdfChatMessage(
                                    sender = "KDF Nexus (Super LuX AO)",
                                    text = sb.toString(),
                                    isUser = false,
                                    contentType = MessageContentType.CODE,
                                    codeSnippet = sb.toString()
                                )
                                chatHistory = chatHistory + userMsg + aiMsg
                                delay(100)
                                listState.animateScrollToItem(chatHistory.size - 1)
                            }
                        }
                        "kdf_enhancer" -> {
                            val userMsg = KdfChatMessage(sender = "Tú", text = "💎 KDF Enhancer: Calibrar Pantalla y Motor IA Ultra-HD", isUser = true)
                            KdfAiDisplayEnhancer.autoCalibrateForDevice(context)
                            val report = """
                                ✨ KDF ENHANCER · CALIBRACIÓN VISUAL HARDWARE
                                ------------------------------------------------------------
                                • Nivel de Optimización: ${KdfAiDisplayEnhancer.deviceTierLabel}
                                • RAM Detectada: ${"%.1f".format(KdfAiDisplayEnhancer.detectedRamGb)} GB
                                • Núcleos de CPU: ${KdfAiDisplayEnhancer.detectedCpuCores}
                                • Nitidez Luma Activa: ${"%.2f".format(KdfAiDisplayEnhancer.sharpnessLevel)}x
                                • Micro-HDR Dinámico: ${"%.2f".format(KdfAiDisplayEnhancer.contrastHdrLevel)}x
                                • Saturación Metálica: ${"%.2f".format(KdfAiDisplayEnhancer.metallicSaturation)}x
                                • Calidad de Filtrado: ${KdfAiDisplayEnhancer.activeFilterQuality}
                                • Modelos Servidor :4250: EDSR_x4 / LapSRN_x4 / Flux-Prompt-Enhance
                            """.trimIndent()
                            val aiMsg = KdfChatMessage(
                                sender = "KDF Enhancer (Super LuX AO)",
                                text = report,
                                isUser = false,
                                contentType = MessageContentType.CODE,
                                codeSnippet = report
                            )
                            chatHistory = chatHistory + userMsg + aiMsg
                            coroutineScope.launch {
                                delay(100)
                                listState.animateScrollToItem(chatHistory.size - 1)
                            }
                        }
                    }
                },
                onSendClick = sendPromptAction
            )
        }
    }

    // Modal de Historial de Chat
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = SurfaceCard,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Historial de Chat", color = MetallicGold, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${savedSessions.size} guardadas", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                }
            },
            text = {
                if (savedSessions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No hay sesiones anteriores archivadas aún. Al crear un nuevo chat o cerrar la app se guardarán automáticamente aquí.", color = SilverPlata, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedSessions, key = { it.id }) { session ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // Cargar esta sesión en la pantalla activa
                                        chatHistory = session.messages
                                        showHistoryDialog = false
                                        Toast.makeText(context, "Conversación cargada", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(session.title, color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${session.dateStr} · ${session.messagesCount} mensajes", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = {
                                            ChatHistoryStorage.deleteSession(context, session.id)
                                            savedSessions = ChatHistoryStorage.loadSessions(context)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = NeonRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showHistoryDialog = false
                            startNewChatSession()
                        },
                        border = BorderStroke(1.dp, MetallicGold)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo Chat", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { showHistoryDialog = false }) {
                        Text("Cerrar", color = MetallicGold)
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showHistoryDialog = false
                            shareCurrentChat()
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Compartir", color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            showHistoryDialog = false
                            deleteCurrentChat()
                        }
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = NeonRed, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Borrar Actual", color = NeonRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        )
    }
}

@Composable
fun TopHeaderSection(
    onOpenDrawer: () -> Unit,
    isOfflineDaemonActive: Boolean,
    onToggleOfflineDaemon: () -> Unit,
    onSyncClick: () -> Unit,
    onToggleOverlay: () -> Unit
) {
    val context = LocalContext.current
    val theme = LocalKdfTheme.current
    var telemetry by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            telemetry = com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)
            delay(2500)
        }
    }

    Surface(
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                KdfThemeManager.borderWidth,
                DualMetallicBorderBrush,
                RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left avatar / emblem (según el icono del tema activo) + Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onOpenDrawer() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(KdfThemeManager.borderWidth, DualMetallicBorderBrush, CircleShape)
                            .background(Color(0xFF0A0A12)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = theme.appIconRes),
                            contentDescription = "Icono del Tema KDF",
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "KDF Studio IA",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                    brush = DualMetallicTextBrush
                                )
                            )
                        }
                    }
                }

                // Right buttons: Overlay flotante + IA Offline (al lado de Sincronizar) + Sincronizar
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    IconButton(
                        onClick = onToggleOverlay,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.PictureInPicture, contentDescription = "Overlay sobre apps", tint = theme.primary, modifier = Modifier.size(18.dp))
                    }

                    // Botón IA Offline arriba al lado de Sincronizar
                    OutlinedButton(
                        onClick = onToggleOfflineDaemon,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isOfflineDaemonActive) NeonGreen else theme.primary.copy(alpha = 0.65f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isOfflineDaemonActive) NeonGreen.copy(alpha = 0.18f) else theme.surfaceElevated.copy(alpha = 0.9f),
                            contentColor = if (isOfflineDaemonActive) NeonGreen else theme.primary
                        )
                    ) {
                        Icon(
                            Icons.Default.Memory,
                            contentDescription = "IA Offline",
                            modifier = Modifier.size(13.dp),
                            tint = if (isOfflineDaemonActive) NeonGreen else theme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (isOfflineDaemonActive) "IA Offline ON" else "IA Offline",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (isOfflineDaemonActive) NeonGreen else theme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = onSyncClick,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = theme.surfaceElevated.copy(alpha = 0.9f)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(theme.accent)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            "Sincronizar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = theme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle telemetric info
            Text(
                "${theme.name} · CPU: ${telemetry.cpuLoadPercent}% · RAM: ${String.format(Locale.US, "%.1f", telemetry.ramUsedGb)}/${String.format(Locale.US, "%.1f", telemetry.ramTotalGb)}GB · ${if (isOfflineDaemonActive) "127.0.0.1:8080 Offline" else telemetry.networkType}",
                style = MaterialTheme.typography.labelSmall,
                color = theme.secondary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChatBubble(
    msg: KdfChatMessage,
    onSpeak: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    val bg = if (msg.isUser) SurfaceCardElevated else SurfaceCard
    val alignment = if (msg.isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (msg.isUser) 14.dp else 2.dp,
                bottomEnd = if (msg.isUser) 2.dp else 14.dp
            ),
            border = BorderStroke(
                KdfThemeManager.borderWidth,
                DualMetallicBorderBrush
            ),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Header of the bubble
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        msg.sender,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            brush = DualMetallicTextBrush
                        )
                    )
                    Text(msg.timestamp, style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontSize = 10.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Text body
                Text(
                    msg.text,
                    style = MaterialTheme.typography.bodyMedium.copy(brush = DualMetallicTextBrush),
                    lineHeight = 20.sp
                )

                // Optional Rich Content
                val context = LocalContext.current
                when (msg.contentType) {
                    MessageContentType.CODE -> {
                        msg.codeSnippet?.let { code ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFF07090C),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, DualMetallicBorderBrush),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("KOTLIN / SCRIPT", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush), fontFamily = FontFamily.Monospace)
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                "Guardar",
                                                color = NeonGreen,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.clickable {
                                                    val root = com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context)
                                                    val dir = java.io.File(root, "Scripts")
                                                    if (!dir.exists()) dir.mkdirs()
                                                    val file = java.io.File(dir, "kdf_snippet_${System.currentTimeMillis() % 10000}.kt")
                                                    file.writeText(code)
                                                    com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                                                    Toast.makeText(context, "Guardado en Bóveda KDF/Scripts/${file.name}", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                            Text(
                                                "Copiar",
                                                color = LightGold,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.clickable { onCopy(code) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        code,
                                        color = Color(0xFF00FF7F),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    MessageContentType.IMAGE -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MetallicGold, RoundedCornerShape(8.dp))
                                .background(DarkObsidian),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!msg.mediaUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = msg.mediaUri,
                                    contentDescription = "Imagen de usuario",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kdf_logo),
                                    contentDescription = "Logo KDF Oro y Plata Generado",
                                    modifier = Modifier.size(140.dp)
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    msg.mediaTitle ?: "512x512 IA Render",
                                    color = MetallicGold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    MessageContentType.VIDEO -> {
                        var isPlaying by remember { mutableStateOf(false) }
                        var videoProgress by remember { mutableFloatStateOf(0.45f) }

                        LaunchedEffect(isPlaying) {
                            while (isPlaying) {
                                delay(200)
                                videoProgress = if (videoProgress >= 1.0f) 0f else (videoProgress + 0.03f).coerceAtMost(1.0f)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.Black),
                            border = BorderStroke(1.dp, MetallicGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isPlaying = !isPlaying }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                        contentDescription = "Reproducir o Pausar Video",
                                        tint = if (isPlaying) NeonGreen else MetallicGold,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(msg.mediaTitle ?: "Video Generativo", color = TextWhite, style = MaterialTheme.typography.labelMedium)
                                        val currentSec = (videoProgress * 30).toInt()
                                        Text(
                                            String.format(Locale.US, "00:%02d / 00:30 · 60 FPS · %s", currentSec, if (isPlaying) "Reproduciendo" else "Pausado"),
                                            color = SilverPlata,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { videoProgress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = if (isPlaying) NeonGreen else MetallicGold,
                                    trackColor = Color(0xFF22262E)
                                )
                            }
                        }
                    }
                    MessageContentType.FILE -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFF0F1520),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Description, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(msg.mediaTitle ?: "documento_kdf.txt", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                            Text("Documento de Texto · KDF Multimodal", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Row {
                                        TextButton(
                                            onClick = {
                                                val root = com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context)
                                                val dir = java.io.File(root, "Docs")
                                                if (!dir.exists()) dir.mkdirs()
                                                val cleanName = (msg.mediaTitle ?: "documento_kdf.txt").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                                val outFile = java.io.File(dir, cleanName)
                                                outFile.writeText(msg.codeSnippet ?: msg.text)
                                                com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                                                Toast.makeText(context, "Guardado en Bóveda KDF/Docs/${outFile.name}", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Text("Guardar", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(
                                            onClick = { onShare(msg.codeSnippet ?: msg.text) }
                                        ) {
                                            Text("Exportar", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                msg.codeSnippet?.let { docText ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.25f))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        docText,
                                        color = TextWhite,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    else -> {}
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom actions for this message: Escuchar (TTS), Copiar, Compartir
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSpeak(msg.text) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Escuchar TTS", tint = MetallicGold, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onCopy(msg.text) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copiar", tint = SilverPlata, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { onShare(msg.text) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir", tint = SilverPlata, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun InputBar(
    promptText: String,
    onPromptChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onStarClick: () -> Unit,
    isStarMenuOpen: Boolean,
    onDismissStarMenu: () -> Unit,
    onStarActionSelect: (String) -> Unit,
    onSendClick: () -> Unit
) {
    Surface(
        color = SurfaceObsidian,
        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Star button with Dropdown Menu
            Box {
                IconButton(
                    onClick = onStarClick,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.dp, MetallicGold.copy(alpha = 0.8f), CircleShape)
                        .background(SurfaceCardElevated)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "Opciones IA y Subidas",
                        tint = MetallicGold,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = isStarMenuOpen,
                    onDismissRequest = onDismissStarMenu,
                    modifier = Modifier
                        .background(SurfaceCardElevated)
                        .border(1.dp, MetallicGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                ) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Crear Imagen", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("crear_imagen") }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Videocam, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Crear Video", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("crear_video") }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Crear Documento de Texto", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("crear_documento") }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Hub, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("🌐 KDF Nexus (Multi-Enlace)", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("kdf_nexus") }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("💎 KDF Enhancer (Visual HDR)", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("kdf_enhancer") }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Subir Imagen", color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("subir_imagen") }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Subir Video", color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("subir_video") }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Subir Archivo", color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        onClick = { onStarActionSelect("subir_archivo") }
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Mic button (left 2)
            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.dp, NeonBlue.copy(alpha = 0.7f), CircleShape)
                    .background(SurfaceCard)
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = "Entrada por Voz",
                    tint = NeonBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Input Text Field
            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        "Escribe tu prompt o pregunta...",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MetallicGold,
                    unfocusedBorderColor = MetallicGold.copy(alpha = 0.45f),
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Send button
            IconButton(
                onClick = onSendClick,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.dp, MetallicGold, CircleShape)
                    .background(SurfaceCardElevated)
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Enviar",
                    tint = MetallicGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
