package com.kdf.studio.ai

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.Gson
import java.util.concurrent.TimeUnit

object GeminiClient {
    // KDF-Studio se conecta ÚNICAMENTE al Servidor y Orquestador en el puerto 8888 (IP numérica directa)
    var kdfServerEndpoint: String = "http://127.0.0.1:8888"
    const val FALLBACK_MODEM_ENDPOINT = "http://192.168.100.17:8888"
    const val FALLBACK_HOTSPOT_ENDPOINT = "http://192.168.43.1:8888"

    const val APP_ID = "kdf-studio"
    const val MASTER_TOKEN = "KDF-MASTER-KADAFI-2026"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private fun buildMasterRequest(path: String, jsonBody: String? = null): Request {
        val builder = Request.Builder()
            .url("$kdfServerEndpoint$path")
            .addHeader("Content-Type", "application/json")
            .addHeader("X-KDF-App", APP_ID)
            .addHeader("X-KDF-Token", MASTER_TOKEN)

        if (jsonBody != null) {
            builder.post(jsonBody.toRequestBody(mediaType))
        } else {
            builder.get()
        }
        return builder.build()
    }

    /**
     * Chatbot Directo con el Orquestador Maestro (Exclusivo de KDF-Studio y KDF-Tools Completa).
     * El Orquestador se encarga de hablar con las IAs locales en el puerto interno :4250.
     */
    fun chatWithOrchestrator(prompt: String): String {
        val payload = mapOf(
            "prompt" to prompt,
            "app_id" to APP_ID
        )
        val request = buildMasterRequest("/api/orchestrator/chat", gson.toJson(payload))
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (!response.isSuccessful) return "Error (${response.code}): $bodyStr"
            val jsonObject = gson.fromJson(bodyStr, Map::class.java)
            return jsonObject["response"]?.toString() ?: bodyStr
        }
    }

    /**
     * Función 3 (Exclusiva KDF-Studio): Ejecutar herramientas CLI (Android CLI, Google Studio, Claude CLI, Antigravity).
     */
    fun runStudioCli(tool: String, command: String): String {
        val payload = mapOf(
            "app_id" to APP_ID,
            "tool" to tool,
            "command" to command
        )
        val request = buildMasterRequest("/api/v1/func3/studio-cli", gson.toJson(payload))
        client.newCall(request).execute().use { response ->
            return response.body?.string() ?: ""
        }
    }

    /**
     * Función 4 (Exclusiva KDF-Studio / Kadafi): Administrar cuentas de GitHub, Google Cloud y AI Studio.
     */
    fun manageAccounts(action: String = "status", command: String = ""): String {
        val payload = mapOf(
            "action" to action,
            "command" to command
        )
        val request = buildMasterRequest("/api/v1/func4/accounts", gson.toJson(payload))
        client.newCall(request).execute().use { response ->
            return response.body?.string() ?: ""
        }
    }

    /**
     * Control de Modelos Internos (:4250) desde el Orquestador.
     */
    fun switchInternalModel(modelId: String): String {
        val payload = mapOf(
            "action" to "set_active",
            "model_id" to modelId
        )
        val request = buildMasterRequest("/api/orchestrator/models", gson.toJson(payload))
        client.newCall(request).execute().use { response ->
            return response.body?.string() ?: ""
        }
    }

    fun predict(prompt: String, useCloud: Boolean = false): String {
        return chatWithOrchestrator(prompt)
    }
}
