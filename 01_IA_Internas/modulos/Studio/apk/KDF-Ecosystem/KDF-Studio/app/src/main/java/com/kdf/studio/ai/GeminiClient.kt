package com.kdf.studio.ai

import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Cliente Android del cerebro único de Infinity.
 *
 * La APK no mantiene un segundo orquestador ni guarda tokens maestros:
 * conversa con el servidor principal de Infinity en el puerto 4445.
 */
object GeminiClient {
    @Volatile
    var infinityBaseUrl: String = "http://127.0.0.1:4445"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    fun chatWithOrchestrator(prompt: String, useCloud: Boolean = false): String {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return ""

        val provider = if (useCloud) "chatgpt_account" else "local"
        val payload = mapOf(
            "model" to "auto",
            "provider" to provider,
            "stream" to false,
            "messages" to listOf(mapOf("role" to "user", "content" to cleanPrompt))
        )
        val request = Request.Builder()
            .url("${infinityBaseUrl.trimEnd('/')}/chat")
            .header("Accept", "application/json")
            .post(gson.toJson(payload).toRequestBody(mediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = try {
                    val json = gson.fromJson(responseText, Map::class.java)
                    json["detail"]?.toString() ?: responseText
                } catch (_: Exception) {
                    responseText
                }
                throw IOException("Infinity HTTP ${response.code}: ${detail.take(1200)}")
            }

            val root = gson.fromJson(responseText, Map::class.java)
            val choices = root["choices"] as? List<*>
            val firstChoice = choices?.firstOrNull() as? Map<*, *>
            val message = firstChoice?.get("message") as? Map<*, *>
            val content = message?.get("content")?.toString()?.trim()
            if (content.isNullOrEmpty()) {
                throw IOException("Infinity respondió, pero no devolvió contenido de asistente.")
            }
            return content
        }
    }

    fun predict(prompt: String, useCloud: Boolean = false): String =
        chatWithOrchestrator(prompt, useCloud)
}
