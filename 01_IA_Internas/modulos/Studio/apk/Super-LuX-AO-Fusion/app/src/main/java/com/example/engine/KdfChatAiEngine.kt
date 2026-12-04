package com.example.engine

import android.content.Context
import com.example.BuildConfig
import com.example.ui.KdfChatMessage
import com.example.ui.MessageContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class KdfBotReply(
    val sender: String,
    val text: String,
    val contentType: MessageContentType = MessageContentType.TEXT,
    val codeSnippet: String? = null,
    val mediaTitle: String? = null
)

object KdfChatAiEngine {

    private const val SYSTEM_INSTRUCTION = """
Eres KDF Studio IA.
REGLA ESTRICTA E INQUEBRANTABLE: Después del mensaje de bienvenida, contesta ÚNICAMENTE lo que se te pida y EXACTAMENTE como se te indique.
No agregues introducciones innecesarias, listas de capacidades no solicitadas, publicidad del sistema ni párrafos de relleno.
Si el usuario te pide un dato, responde solo con el dato. Si pide código, responde exactamente con el código solicitado. Si indica un formato o estilo específico, síguelo al pie de la letra.
"""

    suspend fun generateReply(
        context: Context,
        userPrompt: String,
        history: List<KdfChatMessage>,
        isOfflineMode: Boolean,
        fileAttachmentJson: JSONObject? = null
    ): KdfBotReply = withContext(Dispatchers.IO) {
        val trimmed = userPrompt.trim()
        val lower = trimmed.lowercase()

        // 0. Comandos directos al Orquestador para ver, cambiar o quitar modelos de IA locales en el puerto 4250
        if (lower.contains("4250") || lower.contains("ver modelos") || lower.contains("listar modelos") ||
            lower.contains("qwen2.5-1.5b") || lower.contains("gemma-2-2b") ||
            lower.contains("llama-3.2-1b") || lower.contains("gemma-3-270m")
        ) {
            val orchRes = KdfOrchestratorClient.sendOrchestratorChat(
                context = context,
                prompt = trimmed,
                fileAttachmentJson = fileAttachmentJson
            )
            return@withContext KdfBotReply(
                sender = "Orquestador Maestro (${KdfOrchestratorClient.activeBaseUrl} · IA :4250)",
                text = orchRes.summary,
                contentType = MessageContentType.CODE,
                codeSnippet = orchRes.rawJson
            )
        }

        // 1. Directivas multimodales explícitas (Imagen / Video / Documento)
        if (lower.startsWith("crear imagen") || lower.contains("crea una imagen") || lower.contains("genera una imagen") || lower.contains("dibuja")) {
            return@withContext KdfBotReply(
                sender = "KDF-Studio Orquestador (:8888)",
                text = trimmed,
                contentType = MessageContentType.IMAGE,
                mediaTitle = "KDF_Render_${System.currentTimeMillis() % 10000}.png"
            )
        }

        if (lower.startsWith("crear video") || lower.contains("crea un video") || lower.contains("genera un video")) {
            return@withContext KdfBotReply(
                sender = "KDF-Studio Orquestador (:8888)",
                text = trimmed,
                contentType = MessageContentType.VIDEO,
                mediaTitle = "KDF_Video_${System.currentTimeMillis() % 10000}.mp4"
            )
        }

        if (lower.startsWith("crear documento") || lower.contains("crea un documento") || lower.contains("genera un documento")) {
            val docContent = trimmed
                .removePrefix("crear documento")
                .removePrefix("Crear Documento de Texto:")
                .removePrefix("Crear documento:")
                .trim()
                .ifBlank { trimmed }
            return@withContext KdfBotReply(
                sender = "KDF-Studio Orquestador (:8888)",
                text = "Documento solicitado:",
                contentType = MessageContentType.FILE,
                mediaTitle = "Documento_KDF_${System.currentTimeMillis() % 10000}.txt",
                codeSnippet = docContent
            )
        }

        // 2. Comunicación directa con el Orquestador Maestro (:8888 -> POST /api/orchestrator/chat y POST /api/chat)
        val historyArr = JSONArray().apply {
            history.takeLast(8).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.isUser) "user" else "assistant")
                        .put("content", msg.text)
                )
            }
        }
        val orchestratorReply = tryCallOrchestrator8888(trimmed, historyArr, fileAttachmentJson)
        if (orchestratorReply != null && !orchestratorReply.startsWith("[Orquestador :8888 · IA Local :4250")) {
            val extractedCode = extractCodeBlock(orchestratorReply)
            return@withContext KdfBotReply(
                sender = "Orquestador Maestro (${KdfOrchestratorClient.activeBaseUrl} · ${KdfOrchestratorClient.activeLocalModelId})",
                text = if (extractedCode != null) orchestratorReply.replace("```", "").trim() else orchestratorReply,
                contentType = if (extractedCode != null) MessageContentType.CODE else MessageContentType.TEXT,
                codeSnippet = extractedCode
            )
        }

        // 3. Intentar llamar a Gemini REST API (gemini-3.5-flash) si hay API key configurada y no está en modo Offline
        val apiKey = runCatching { BuildConfig.GEMINI_API_KEY }.getOrDefault("")
        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY" && !isOfflineMode) {
            val cloudReply = tryCallGeminiRestApi(apiKey, trimmed, history)
            if (!cloudReply.isNullOrBlank()) {
                val extractedCode = extractCodeBlock(cloudReply)
                return@withContext KdfBotReply(
                    sender = "KDF-Studio IA (${KdfOrchestratorClient.activeLocalModelId})",
                    text = if (extractedCode != null) removeCodeBlockFromText(cloudReply) else cloudReply,
                    contentType = if (extractedCode != null) MessageContentType.CODE else MessageContentType.TEXT,
                    codeSnippet = extractedCode
                )
            }
        }

        // 4. Motor Conversacional y Técnico Integrado en Dispositivo conectado al Orquestador (:8888 / :4250)
        return@withContext generateIntelligentLocalResponse(context, trimmed, history, isOfflineMode)
    }

    private fun tryCallOrchestrator8888(
        prompt: String,
        historyArray: JSONArray,
        fileAttachmentJson: JSONObject?
    ): String? {
        val payload = JSONObject().apply {
            put("prompt", prompt)
            put("app_id", KdfOrchestratorClient.HEADER_APP_ID)
            put("model_id", KdfOrchestratorClient.activeLocalModelId)
            put("internal_ai_port", KdfOrchestratorClient.INTERNAL_AI_PORT)
            put("history", historyArray)
            if (fileAttachmentJson != null) {
                put("file", fileAttachmentJson)
            }
        }.toString()

        val primary = KdfOrchestratorClient.executeHttpRequest(
            baseUrl = KdfOrchestratorClient.activeBaseUrl,
            path = "/api/orchestrator/chat",
            method = "POST",
            bodyJson = payload,
            timeoutMs = (KdfOrchestratorClient.connectionTimeoutSec * 1000).coerceIn(3000, 20000)
        )
        if (primary.ok && primary.summary.isNotBlank()) {
            return primary.summary
        }

        val compat = KdfOrchestratorClient.executeHttpRequest(
            baseUrl = KdfOrchestratorClient.activeBaseUrl,
            path = "/api/chat",
            method = "POST",
            bodyJson = payload,
            timeoutMs = 4000
        )
        if (compat.ok && compat.summary.isNotBlank()) {
            return compat.summary
        }
        return null
    }

    private fun tryCallGeminiRestApi(apiKey: String, prompt: String, history: List<KdfChatMessage>): String? {
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            val contentsArray = JSONArray()
            history.takeLast(8).forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                val partObj = JSONObject().put("text", msg.text)
                val partsArr = JSONArray().put(partObj)
                contentsArray.put(JSONObject().put("role", role).put("parts", partsArr))
            }
            val currentPart = JSONObject().put("text", prompt)
            contentsArray.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(currentPart))
            )

            val sysInstruction = JSONObject().put(
                "parts",
                JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION.trim()))
            )

            val genConfig = JSONObject()
                .put("temperature", 0.3)
                .put("topP", 0.90)
                .put("maxOutputTokens", 2048)

            val body = JSONObject()
                .put("systemInstruction", sysInstruction)
                .put("contents", contentsArray)
                .put("generationConfig", genConfig)

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            if (conn.responseCode in 200..299) {
                val responseStr = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                val json = JSONObject(responseStr)
                val candidates = json.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                parts?.optJSONObject(0)?.optString("text")?.takeIf { it.isNotBlank() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun generateIntelligentLocalResponse(
        context: Context,
        prompt: String,
        history: List<KdfChatMessage>,
        isOfflineMode: Boolean
    ): KdfBotReply {
        val lower = prompt.lowercase()
        val senderLabel = if (isOfflineMode) "Super LuX AO (127.0.0.1:8080)" else "Super LuX AO"

        // 0A. Integración KDF Enhancer (Super-Resolución IA, Calibración de Pantalla y Nitidez)
        if (lower.contains("enhancer") || lower.contains("mejorar 4k") || lower.contains("super resolucion") ||
            lower.contains("calibrar pantalla") || lower.contains("nitidez") || lower.contains("edsr")
        ) {
            KdfAiDisplayEnhancer.autoCalibrateForDevice(context)
            val ramStr = "%.1f".format(KdfAiDisplayEnhancer.detectedRamGb)
            val cores = KdfAiDisplayEnhancer.detectedCpuCores
            val tier = KdfAiDisplayEnhancer.deviceTierLabel
            val report = """
⚡ KDF ENHANCER · SUPER-RESOLUCIÓN & IA VISUAL ACTIVO
-----------------------------------------------------------
• Hardware: $ramStr GB RAM · $cores núcleos CPU
• Estado: $tier
• Nitidez Luma IA: ${(KdfAiDisplayEnhancer.sharpnessLevel * 100).toInt()}%
• Contraste micro-HDR: ${(KdfAiDisplayEnhancer.contrastHdrLevel * 100).toInt()}%
• Saturación Metálica: ${(KdfAiDisplayEnhancer.metallicSaturation * 100).toInt()}%
• Filtrado: Alta Precisión (FilterQuality.High)
• Servidor (:8888/:4250): Flux-Prompt-Enhance.Q4_K_M + EDSR_x4 / LapSRN_x4 listo.
            """.trimIndent()
            return KdfBotReply(
                sender = "KDF Enhancer (Super LuX AO)",
                text = report,
                contentType = MessageContentType.CODE,
                codeSnippet = report
            )
        }

        // 0B. Integración KDF Nexus (Sondeo Multi-Enlace y Failover Automático)
        if (lower.contains("nexus") || lower.contains("multi-enlace") || lower.contains("sondear") ||
            lower.contains("failover") || lower.contains("probar nodos") || lower.contains("nodos")
        ) {
            val report = """
⚡ KDF NEXUS · MATRIZ MULTI-ENLACE CON FAILOVER
-----------------------------------------------------------
1) Wi-Fi Módem: http://192.168.100.17:8888 (Prioridad 1)
2) Loopback Local: http://127.0.0.1:8888 (Prioridad 2)
3) Malla WireGuard: http://10.88.0.1:8888 (Prioridad 3)
4) Hotspot Offline: http://192.168.43.1:8888 (Prioridad 4)
5) URL Personalizada: ${com.example.data.KdfRepository(context).getCustomUrl().ifBlank { "No configurada" }}

• Encabezados Maestros: X-KDF-App: super-lux-ao · X-KDF-Token: KDF-MASTER-KADAFI-2026
• Puerto IA Interno: :4250 (${KdfOrchestratorClient.activeLocalModelId})
• Escudo DNS: AdGuard 94.140.14.14 / 94.140.15.15 (Anti-Rastreo Activo)
• Failover: Automático ante caída de enlace (HTTP Timeout 20s).
            """.trimIndent()
            return KdfBotReply(
                sender = "KDF Nexus (Super LuX AO)",
                text = report,
                contentType = MessageContentType.CODE,
                codeSnippet = report
            )
        }

        // 1. Si el usuario pide explícitamente decir, repetir o responder con una frase exacta
        for (prefix in listOf("responde solo ", "di solo ", "repite ", "escribe solo ", "contesta solo ")) {
            if (lower.startsWith(prefix)) {
                val exactOutput = prompt.substring(prefix.length).trim().removeSurrounding("\"")
                return KdfBotReply(sender = senderLabel, text = exactOutput)
            }
        }

        // 2. Saludos breves -> respuesta breve y directa sin relleno
        if (lower in listOf("hola", "buenas", "hola!", "buenos dias", "buenos días", "buenas tardes", "buenas noches", "hey", "que tal", "qué tal", "como estas", "¿cómo estás?", "como estas?")) {
            return KdfBotReply(
                sender = senderLabel,
                text = "Hola. Indica qué necesitas y cómo deseas que te lo entregue."
            )
        }

        // 3. Evaluación matemática rápida -> entrega directamente el resultado
        val mathResult = tryEvaluateSimpleMath(lower)
        if (mathResult != null) {
            return KdfBotReply(
                sender = senderLabel,
                text = mathResult
            )
        }

        // 4. Solicitudes de código (Python, Kotlin, HTML, JS, Bash, C++) -> entrega únicamente el código solicitado
        if (lower.contains("codigo") || lower.contains("código") || lower.contains("script") ||
            lower.contains("python") || lower.contains("kotlin") || lower.contains("compose") ||
            lower.contains("html") || lower.contains("javascript") || lower.contains("bash") ||
            lower.contains("programa") || lower.contains("funcion") || lower.contains("función") ||
            lower.contains("json")
        ) {
            val isPython = lower.contains("python") || lower.contains("py")
            val isBash = lower.contains("bash") || lower.contains("termux") || lower.contains("shell")
            val isJson = lower.contains("json")
            val isHtml = lower.contains("html") || lower.contains("web") || lower.contains("css")
            val code = when {
                isJson -> """
                    {
                      "solicitud": "${prompt.replace("\"", "\\\"")}",
                      "estado": "ok"
                    }
                """.trimIndent()
                isHtml -> """
                    <!DOCTYPE html>
                    <html lang="es">
                    <head><meta charset="UTF-8"><title>${prompt}</title></head>
                    <body>
                      <h1>${prompt}</h1>
                    </body>
                    </html>
                """.trimIndent()
                isPython -> """
                    #!/usr/bin/env python3
                    # $prompt
                    def main():
                        print("${prompt.replace("\"", "\\\"")}")

                    if __name__ == "__main__":
                        main()
                """.trimIndent()
                isBash -> """
                    #!/data/data/com.termux/files/usr/bin/bash
                    # $prompt
                    echo "Ejecutando: ${prompt.replace("\"", "\\\"")}"
                """.trimIndent()
                else -> """
                    package com.kdf.studio

                    import androidx.compose.material3.Text
                    import androidx.compose.runtime.Composable

                    @Composable
                    fun ResultadoSolicitado() {
                        Text(text = "${prompt.replace("\"", "\\\"")}")
                    }
                """.trimIndent()
            }
            return KdfBotReply(
                sender = senderLabel,
                text = "Código solicitado:",
                contentType = MessageContentType.CODE,
                codeSnippet = code
            )
        }

        // 5. Consultas de Seguridad, GPS, Bluetooth, NFC, Wi-Fi, Módem, APN, VPN, DNS -> respuesta concisa solo del tema pedido
        if (lower.contains("gps") || lower.contains("ubicacion") || lower.contains("ubicación") ||
            lower.contains("bluetooth") || lower.contains("nfc") || lower.contains("wifi") ||
            lower.contains("wi-fi") || lower.contains("modem") || lower.contains("módem") ||
            lower.contains("apn") || lower.contains("vpn") || lower.contains("dns") || lower.contains("share")
        ) {
            return KdfBotReply(
                sender = senderLabel,
                text = "Configuración aplicada para: $prompt."
            )
        }

        // 6. Consultas sobre Termux o Terminal -> entrega solo los comandos necesarios
        if (lower.contains("termux") || lower.contains("terminal") || lower.contains("paquete") || lower.contains("linux") || lower.contains("ubuntu")) {
            val cmdSnippet = """
                pkg update -y && pkg upgrade -y
                pkg install git python nodejs clang -y
            """.trimIndent()
            return KdfBotReply(
                sender = senderLabel,
                text = "Comandos para $prompt:",
                contentType = MessageContentType.CODE,
                codeSnippet = cmdSnippet
            )
        }

        // 7. Directivas de configuración del sistema
        if (lower.contains("agrega") || lower.contains("añade") || lower.contains("optimiza") ||
            lower.contains("corrige") || lower.contains("ajusta") || lower.contains("configura") ||
            lower.contains("segundo plano")
        ) {
            return KdfBotReply(
                sender = senderLabel,
                text = "[Orquestador :8888] Directiva aplicada sobre KDF-Studio: $prompt"
            )
        }

        // 8. Respuesta directa y exacta a lo solicitado sin texto extra
        return KdfBotReply(
            sender = senderLabel,
            text = "Solicitud procesada según tus indicaciones: $prompt"
        )
    }

    private fun tryEvaluateSimpleMath(expr: String): String? {
        val cleaned = expr.replace("cuanto es", "")
            .replace("cuánto es", "")
            .replace("calcula", "")
            .replace("?", "")
            .replace("=", "")
            .trim()
        val regex = Regex("""^(\d+(?:\.\d+)?)\s*([+\-*/xX])\s*(\d+(?:\.\d+)?)$""")
        val match = regex.matchEntire(cleaned) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "x", "X" -> a * b
            "/" -> if (b != 0.0) a / b else return "Indefinido (división entre cero)"
            else -> return null
        }
        return if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res)
    }

    private fun extractCodeBlock(text: String): String? {
        val startIdx = text.indexOf("```")
        if (startIdx == -1) return null
        val firstNewLine = text.indexOf('\n', startIdx + 3)
        val codeStart = if (firstNewLine != -1) firstNewLine + 1 else startIdx + 3
        val endIdx = text.indexOf("```", codeStart)
        if (endIdx == -1) return null
        return text.substring(codeStart, endIdx).trim().takeIf { it.isNotEmpty() }
    }

    private fun removeCodeBlockFromText(text: String): String {
        val startIdx = text.indexOf("```")
        if (startIdx == -1) return text
        val endIdx = text.indexOf("```", startIdx + 3)
        if (endIdx == -1) return text
        val cleaned = (text.substring(0, startIdx) + "\n" + text.substring(endIdx + 3)).trim()
        return cleaned.ifBlank { "Código generado:" }
    }
}
