package com.kdf.studio.services

import com.kdf.studio.ai.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAiEngine @Inject constructor() {
    val modelAlias = "Infinity Auto · registro de modelos local"

    suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.IO) {
        GeminiClient.predict(prompt, useCloud = false)
    }
}
