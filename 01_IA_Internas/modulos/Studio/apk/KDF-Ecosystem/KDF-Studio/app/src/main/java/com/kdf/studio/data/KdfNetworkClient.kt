package com.kdf.studio.data

import com.google.gson.Gson
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Canales en tiempo real del mismo servidor Infinity (4445).
 * No abre un backend ni un orquestador paralelo dentro de Studio.
 */
@Singleton
class KdfNetworkClient @Inject constructor() {
    val client = HttpClient(CIO) {
        install(WebSockets)
    }

    @Volatile
    var baseUrl: String = "http://127.0.0.1:4445"

    private val gson = Gson()

    private fun websocketUrl(path: String): String {
        val root = baseUrl.trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return root + path
    }

    fun taskSnapshots(): Flow<String> = flow {
        client.webSocket(urlString = websocketUrl("/ws/tasks")) {
            for (frame in incoming) {
                if (frame is Frame.Text) emit(frame.readText())
            }
        }
    }

    suspend fun transcribeAudio(
        audio: ByteArray,
        extension: String = "wav",
        language: String = "es"
    ): String {
        require(audio.isNotEmpty()) { "El audio está vacío." }
        val safeExtension = extension.lowercase().removePrefix(".")
            .takeIf { it in setOf("webm", "wav", "m4a", "mp3", "ogg", "mp4") } ?: "wav"

        return client.webSocket(urlString = websocketUrl("/ws/voice")) {
            send(Frame.Text(gson.toJson(mapOf(
                "type" to "config",
                "extension" to safeExtension,
                "language" to language.take(12)
            ))))
            send(Frame.Binary(true, audio))
            send(Frame.Text(gson.toJson(mapOf("type" to "finish"))))

            var transcript: String? = null
            for (frame in incoming) {
                if (frame !is Frame.Text) continue
                val event = gson.fromJson(frame.readText(), Map::class.java)
                when (event["type"]?.toString()) {
                    "transcription" -> {
                        val result = event["result"] as? Map<*, *>
                        transcript = result?.get("texto")?.toString()
                            ?: result?.get("text")?.toString()
                        break
                    }
                    "error" -> throw IllegalStateException(
                        event["detail"]?.toString() ?: "Infinity no pudo transcribir el audio."
                    )
                }
            }
            transcript?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("El WebSocket cerró sin entregar una transcripción.")
        }
    }

    fun close() {
        client.close()
    }
}
