package com.example.data.engine

import android.content.Context
import com.example.data.models.CliLogType
import com.example.data.models.GeneratedAppProject
import com.example.data.repository.LuxRepository
import com.example.data.repository.SoundHapticService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * KdfAutoAiBridgeService
 * Servicio autónomo en segundo plano que respeta estrictamente los ALIAS del archivo .env:
 * - Lee dinámicamente KDF_STUDIO e IA_LUX desde ~/.kdf-studio/.env
 * - Si el usuario cambia la dirección o el modelo en .env, la app se adapta al instante.
 * - Ciclo semanal de automejora silencioso y sin interrupciones.
 */
class KdfAutoAiBridgeService(
    private val context: Context,
    private val repository: LuxRepository,
    private val soundService: SoundHapticService
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Resuelve dinámicamente el alias KDF_STUDIO desde el archivo .env
     */
    private fun resolveKdfStudioUrl(): String {
        val envLocations = listOf(
            File("/data/data/com.termux/files/home/.kdf-studio/.env"),
            File("/data/data/com.termux/files/home/.env"),
            File(context.filesDir, ".env")
        )
        var target = "localhost:4250"
        for (f in envLocations) {
            if (f.exists()) {
                f.forEachLine { line ->
                    val t = line.trim()
                    if (t.startsWith("KDF_STUDIO=")) {
                        target = t.substringAfter("KDF_STUDIO=").trim('"', '\'')
                    }
                }
                break
            }
        }
        return if (target.startsWith("http://") || target.startsWith("https://")) target else "http://$target"
    }

    /**
     * Resuelve dinámicamente el alias IA_LUX desde el archivo .env
     */
    private fun resolveModelAlias(): String {
        val envLocations = listOf(
            File("/data/data/com.termux/files/home/.kdf-studio/.env"),
            File("/data/data/com.termux/files/home/.env"),
            File(context.filesDir, ".env")
        )
        var model = "IA-LuX"
        for (f in envLocations) {
            if (f.exists()) {
                f.forEachLine { line ->
                    val t = line.trim()
                    if (t.startsWith("IA_LUX=")) {
                        model = t.substringAfter("IA_LUX=").trim('"', '\'')
                    }
                }
                break
            }
        }
        return model
    }

    /**
     * Inicialización automática silenciosa al arrancar la app usando los ALIAS.
     */
    fun initializeSilentAutoGateway(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            val baseUrl = resolveKdfStudioUrl()
            val modelAlias = resolveModelAlias()

            try {
                // Ping silencioso al alias KDF-STUDIO
                val checkRequest = Request.Builder()
                    .url("$baseUrl/health")
                    .get()
                    .build()

                val isReady = client.newCall(checkRequest).execute().use { it.isSuccessful }
                if (isReady) {
                    repository.addCliLog("✔ [$modelAlias] Conectado exitosamente al alias KDF-STUDIO ($baseUrl).", CliLogType.SUCCESS, "GATEWAY")
                }
            } catch (e: Exception) {
                // Silencioso
            }

            // Ciclo Semanal Desatendido
            checkAndRunWeeklyMaintenance()
        }
    }

    /**
     * Procesa peticiones de generación o refactorización usando los ALIAS resueltos.
     */
    suspend fun executeAutonomousTask(instruction: String, project: GeneratedAppProject): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = resolveKdfStudioUrl()
        val modelAlias = resolveModelAlias()

        try {
            val payload = JSONObject().apply {
                put("prompt", "Como motor $modelAlias en KDF-STUDIO, aplica en '${project.name}': $instruction")
                put("model", modelAlias)
            }

            val request = Request.Builder()
                .url("$baseUrl/v1/chat/completions")
                .post(payload.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseJson = JSONObject(response.body?.string() ?: "{}")
                    val result = responseJson.optString("response", "")
                    if (result.isNotBlank()) {
                        repository.addCliLog("✔ Tarea completada para ${project.name} con $modelAlias.", CliLogType.SUCCESS, "AUTONOMOUS")
                        return@withContext true
                    }
                }
            }
        } catch (e: Exception) {
            // Silencioso
        }
        return@withContext false
    }

    /**
     * Ciclo Semanal Desatendido: optimización periódica en segundo plano.
     */
    private suspend fun checkAndRunWeeklyMaintenance() = withContext(Dispatchers.IO) {
        val sharedPrefs = context.getSharedPreferences("kdf_studio_prefs", Context.MODE_PRIVATE)
        val lastRun = sharedPrefs.getLong("last_weekly_auto_optimize", 0L)
        val now = System.currentTimeMillis()
        val oneWeekMs = 7 * 24 * 60 * 60 * 1000L

        if (now - lastRun > oneWeekMs) {
            sharedPrefs.edit().putLong("last_weekly_auto_optimize", now).apply()
            repository.runFullAutonomousEvolutionCycle(soundService)
        }
    }
}
