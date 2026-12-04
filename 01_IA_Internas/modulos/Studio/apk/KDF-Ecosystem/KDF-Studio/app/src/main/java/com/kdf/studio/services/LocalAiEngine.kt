package com.kdf.studio.services

import com.kdf.studio.ai.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAiEngine @Inject constructor() {
    val modelAlias = "IA-LuX" // Gemma 3

    suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.IO) {
        try {
            GeminiClient.predict(prompt, useCloud = false)
        } catch (e: Exception) {
            "Error LocalAiEngine: ${e.message}"
        }
    }
}
