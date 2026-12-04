package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import com.example.model.AttachedFilePayload
import com.example.model.ChatTurnItem
import com.example.model.KdfEndpointNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import com.example.data.local.KdfDatabase
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.RepairOrderEntity
import com.example.data.local.entity.ServerConfigEntity
import com.example.data.local.entity.StudioProjectEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KdfRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Base de Datos Local Room & DAOs Oficiales
    val database: KdfDatabase = KdfDatabase.getDatabase(appContext)
    val chatMessageDao = database.chatMessageDao()
    val repairOrderDao = database.repairOrderDao()
    val serverConfigDao = database.serverConfigDao()
    val studioProjectDao = database.studioProjectDao()

    companion object {
        const val PREFS_NAME = "kdf_nexus_prefs"
        const val KEY_CUSTOM_URL = "custom_server_url"
        const val KEY_AUTO_TTS = "auto_tts_enabled"
        const val KEY_CHAT_HISTORY = "chat_history_json"
        const val HTTP_TIMEOUT_MS = 20_000
        const val HEALTH_TIMEOUT_MS = 2_200

        val DEFAULT_PRIORITY_NODES = listOf(
            KdfEndpointNode(
                id = "wifi_modem",
                priority = 1,
                name = "Wi-Fi Módem",
                baseUrl = "http://192.168.100.17:8888"
            ),
            KdfEndpointNode(
                id = "loopback_local",
                priority = 2,
                name = "Loopback Local",
                baseUrl = "http://127.0.0.1:8888"
            ),
            KdfEndpointNode(
                id = "vpn_wireguard",
                priority = 3,
                name = "Malla WireGuard",
                baseUrl = "http://10.88.0.1:8888"
            ),
            KdfEndpointNode(
                id = "hotspot_offline",
                priority = 4,
                name = "Hotspot Offline",
                baseUrl = "http://192.168.43.1:8888"
            )
        )

        fun cleanTextForSpeech(rawText: String): String {
            return rawText
                .replace(Regex("https?://\\S+"), " enlace ")
                .replace(Regex("[*#_`~>|\\[\\]]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }

    fun getCustomUrl(): String = prefs.getString(KEY_CUSTOM_URL, "") ?: ""

    fun setCustomUrl(rawUrl: String): String {
        val normalized = normalizeUrl(rawUrl)
        prefs.edit().putString(KEY_CUSTOM_URL, normalized).apply()
        return normalized
    }

    fun isAutoTtsEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TTS, false)

    fun setAutoTtsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_TTS, enabled).apply()
    }

    fun normalizeUrl(raw: String): String {
        var trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "http://$trimmed"
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1)
        }
        return trimmed
    }

    fun buildPriorityNodeList(): List<KdfEndpointNode> {
        val list = DEFAULT_PRIORITY_NODES.toMutableList()
        val custom = normalizeUrl(getCustomUrl())
        if (custom.isNotEmpty()) {
            list.add(
                KdfEndpointNode(
                    id = "custom_node",
                    priority = 5,
                    name = "URL Personalizada",
                    baseUrl = custom,
                    isCustom = true
                )
            )
        }
        return list
    }

    suspend fun probeAllNodes(): Pair<List<KdfEndpointNode>, KdfEndpointNode?> =
        withContext(Dispatchers.IO) {
            val candidates = buildPriorityNodeList()
            val updated = mutableListOf<KdfEndpointNode>()
            var winningNode: KdfEndpointNode? = null

            for (node in candidates) {
                val start = System.currentTimeMillis()
                val ok = checkHealthGet("${node.baseUrl}/health")
                val elapsed = System.currentTimeMillis() - start
                val probed = node.copy(
                    isReachable = ok,
                    latencyMs = if (ok) elapsed else null
                )
                updated.add(probed)
                if (ok && winningNode == null) {
                    winningNode = probed
                }
            }
            Pair(updated, winningNode)
        }

    private fun checkHealthGet(healthUrl: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(healthUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = HEALTH_TIMEOUT_MS
                readTimeout = HEALTH_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            code in 200..299
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendChatPostWithFailover(
        prompt: String,
        historyTurns: List<ChatTurnItem>,
        attachedFile: AttachedFilePayload?,
        preferredNode: KdfEndpointNode?
    ): Pair<String, KdfEndpointNode?> = withContext(Dispatchers.IO) {
        val payloadJson = buildChatPayloadJson(prompt, historyTurns, attachedFile)
        val payloadBytes = payloadJson.toString().toByteArray(StandardCharsets.UTF_8)

        val allNodes = buildPriorityNodeList()
        val orderedNodes = mutableListOf<KdfEndpointNode>()
        if (preferredNode != null) {
            orderedNodes.add(preferredNode)
        }
        for (node in allNodes) {
            if (orderedNodes.none { it.baseUrl == node.baseUrl }) {
                orderedNodes.add(node)
            }
        }

        var lastError = "Sin respuesta de los enlaces KDF"

        for (node in orderedNodes) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("${node.baseUrl}/api/chat")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = HTTP_TIMEOUT_MS
                    readTimeout = HTTP_TIMEOUT_MS
                    doInput = true
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }

                conn.outputStream.use { os ->
                    os.write(payloadBytes)
                    os.flush()
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val rawBody = stream?.use { s ->
                    BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8)).readText()
                } ?: ""

                if (code in 200..299) {
                    val parsedReply = extractBotReplyFromJson(rawBody)
                    return@withContext Pair(
                        parsedReply,
                        node.copy(isReachable = true)
                    )
                } else {
                    lastError = "HTTP $code en ${node.name} (${node.baseUrl})"
                }
            } catch (e: Exception) {
                lastError = "${e.javaClass.simpleName} en ${node.name} (${node.baseUrl})"
            } finally {
                conn?.disconnect()
            }
        }

        // Si ningún nodo local responde (por ejemplo en un entorno sin el daemon Termux en el puerto 8888),
        // devolvemos diagnóstico detallado del payload enviado + estado de los enlaces sondeados.
        val fileSummary = if (attachedFile != null) {
            "\n• Archivo Base64 preparado: `${attachedFile.name}` (${attachedFile.formattedSize()}, tipo `${attachedFile.type}`, longitud Base64: ${attachedFile.base64.length} chars)"
        } else {
            "\n• Archivo adjunto: `null`"
        }
        val historyPairsCount = buildHistoryJsonArray(historyTurns).length()
        val diagnosticResponse = buildString {
            append("⚠️ **Nodos `/api/chat` sin respuesta en puerto 8888**\n\n")
            append("Se intentó el envío HTTP POST (timeout 20s) en orden de prioridad:\n")
            orderedNodes.forEachIndexed { idx, n ->
                append("${idx + 1}. **${n.name}** → `${n.baseUrl}/api/chat`\n")
            }
            append("\n**Payload JSON estructurado:**")
            append("\n• `prompt`: \"${prompt.take(120)}\"")
            append("\n• `history`: $historyPairsCount pares `{\"user\", \"bot\"}`")
            append(fileSummary)
            append("\n\n**Último estado de red:** `$lastError`\n")
            append("💡 *Mantén presionado el indicador de estado en el header para configurar una IP/dominio de VPN WireGuard o levanta el orquestador KDF en Termux (`:8888`).*")
        }
        Pair(diagnosticResponse, null)
    }

    fun buildChatPayloadJson(
        prompt: String,
        historyTurns: List<ChatTurnItem>,
        attachedFile: AttachedFilePayload?
    ): JSONObject {
        val root = JSONObject()
        root.put("prompt", prompt)
        root.put("history", buildHistoryJsonArray(historyTurns))
        if (attachedFile != null) {
            val fileObj = JSONObject().apply {
                put("name", attachedFile.name)
                put("type", attachedFile.type)
                put("base64", attachedFile.base64)
                put("size", attachedFile.size)
            }
            root.put("file", fileObj)
        } else {
            root.put("file", JSONObject.NULL)
        }
        return root
    }

    private fun buildHistoryJsonArray(historyTurns: List<ChatTurnItem>): JSONArray {
        val arr = JSONArray()
        var pendingUser: String? = null
        for (turn in historyTurns) {
            if (turn.role == "user") {
                pendingUser = turn.text
            } else if (turn.role == "bot" && pendingUser != null) {
                val pair = JSONObject().apply {
                    put("user", pendingUser)
                    put("bot", turn.text)
                }
                arr.put(pair)
                pendingUser = null
            }
        }
        return arr
    }

    private fun extractBotReplyFromJson(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return "(Respuesta vacía del servidor KDF)"
        return try {
            val json = JSONObject(trimmed)
            when {
                json.has("response") -> json.optString("response")
                json.has("reply") -> json.optString("reply")
                json.has("message") -> json.optString("message")
                json.has("text") -> json.optString("text")
                json.has("output") -> json.optString("output")
                json.has("content") -> json.optString("content")
                else -> json.toString(2)
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    suspend fun encodeUriToBase64Attachment(uri: Uri): Result<AttachedFilePayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver: ContentResolver = appContext.contentResolver
                val name = queryFileName(resolver, uri)
                val mimeType = resolver.getType(uri)?.takeIf { it.isNotBlank() }
                    ?: guessMimeType(name)

                val bytes = resolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val data = ByteArray(8192)
                    var nRead: Int
                    while (input.read(data, 0, data.size).also { nRead = it } != -1) {
                        buffer.write(data, 0, nRead)
                    }
                    buffer.flush()
                    buffer.toByteArray()
                } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado")

                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                AttachedFilePayload(
                    name = name,
                    type = mimeType,
                    base64 = encoded,
                    size = bytes.size.toLong()
                )
            }
        }

    private fun queryFileName(resolver: ContentResolver, uri: Uri): String {
        if (uri.scheme == "content") {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val displayName = cursor.getString(idx)
                        if (!displayName.isNullOrBlank()) return displayName
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "adjunto_kdf.bin"
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
            return when (ext) {
                "py", "js", "ts", "java", "kt", "sh", "c", "cpp", "rs", "go", "json", "xml", "md", "yaml", "yml" ->
                    "text/plain"
                "pdf" -> "application/pdf"
                else -> "application/octet-stream"
            }
        }
        return "application/octet-stream"
    }

    fun loadChatHistory(): List<ChatTurnItem> {
        val raw = prefs.getString(KEY_CHAT_HISTORY, "") ?: ""
        if (raw.isNotBlank()) {
            try {
                val arr = JSONArray(raw)
                val loaded = mutableListOf<ChatTurnItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    loaded.add(
                        ChatTurnItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            role = obj.optString("role", "bot"),
                            text = obj.optString("text", ""),
                            fileName = obj.optString("fileName", "").takeIf { it.isNotEmpty() },
                            fileType = obj.optString("fileType", "").takeIf { it.isNotEmpty() },
                            fileSize = obj.optLong("fileSize", 0L),
                            timestamp = obj.optString("timestamp", nowTime()),
                            nodeUsed = obj.optString("nodeUsed", "").takeIf { it.isNotEmpty() }
                        )
                    )
                }
                if (loaded.isNotEmpty()) return loaded
            } catch (_: Exception) {
            }
        }
        val initial = listOf(createWelcomeTurn())
        saveChatHistory(initial)
        return initial
    }

    fun saveChatHistory(messages: List<ChatTurnItem>) {
        val arr = JSONArray()
        for (msg in messages) {
            val obj = JSONObject().apply {
                put("id", msg.id)
                put("role", msg.role)
                put("text", msg.text)
                put("fileName", msg.fileName ?: "")
                put("fileType", msg.fileType ?: "")
                put("fileSize", msg.fileSize)
                put("timestamp", msg.timestamp)
                put("nodeUsed", msg.nodeUsed ?: "")
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CHAT_HISTORY, arr.toString()).apply()
    }

    fun clearChatHistory(): List<ChatTurnItem> {
        prefs.edit().remove(KEY_CHAT_HISTORY).apply()
        val fresh = listOf(createWelcomeTurn())
        saveChatHistory(fresh)
        return fresh
    }

    private fun createWelcomeTurn(): ChatTurnItem {
        return ChatTurnItem(
            id = "welcome_turn",
            role = "bot",
            text = "⚡ **Núcleo KDF Nexus v1.0.0 Inicializado.**\n\n" +
                "Arquitectura Multi-Enlace configurada en orden de prioridad:\n" +
                "1. **Wi-Fi Módem**: `http://192.168.100.17:8888/health`\n" +
                "2. **Loopback Local**: `http://127.0.0.1:8888/health`\n" +
                "3. **Malla WireGuard**: `http://10.88.0.1:8888/health`\n" +
                "4. **Hotspot Offline**: `http://192.168.43.1:8888/health`\n" +
                "5. **URL Personalizada** en `SharedPreferences`\n\n" +
                "• **Mantén presionado** el indicador de estado superior para ingresar cualquier IP o dominio de VPN.\n" +
                "• Usa **📎** para adjuntar fotos, videos, PDFs o código en Base64 y **🎤** para dictado por voz (`es-MX`).",
            timestamp = nowTime(),
            nodeUsed = "KDF Core"
        )
    }

    fun nowTime(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
}
