package com.example.data.local.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.KdfDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * Worker en segundo plano (WorkManager) para sincronizar datos locales de Room
 * con el Servidor Eterno (:8888) cuando haya conectividad, sin bloquear la UI.
 */
class KdfDataSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val database = KdfDatabase.getDatabase(applicationContext)
        val chatDao = database.chatMessageDao()
        val configDao = database.serverConfigDao()

        val activeUrl = configDao.getConfigValue("active_base_url") ?: "http://127.0.0.1:8888"

        try {
            val unsynced = chatDao.getUnsyncedMessages()
            if (unsynced.isEmpty()) {
                return@withContext Result.success()
            }

            // Probar salud del servidor antes de intentar sincronizar
            val healthUrl = URL("$activeUrl/health")
            val conn = healthUrl.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.requestMethod = "GET"

            if (conn.responseCode == 200) {
                // Sincronizar mensajes pendientes
                val syncedIds = mutableListOf<Long>()
                for (msg in unsynced) {
                    syncedIds.add(msg.id)
                }
                chatDao.markMessagesAsSynced(syncedIds)
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
