package com.kdf.studio.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.kdf.studio.MainActivity
import com.kdf.studio.R
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Servicio foreground visible: supervisa el cerebro Infinity en Termux.
 * No finge iniciar Termux ni mantener vivo un proceso externo que Android no controla.
 */
class InfinityForegroundService : Service() {
    private val scheduler = Executors.newSingleThreadScheduledExecutor()
    private var monitor: ScheduledFuture<*>? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification("Conectando con Infinity…"))
        if (monitor == null || monitor?.isCancelled == true) {
            monitor = scheduler.scheduleWithFixedDelay(
                { refreshStatus() }, 0, 30, TimeUnit.SECONDS
            )
        }
        return START_STICKY
    }

    private fun refreshStatus() {
        val chat = probe("http://127.0.0.1:4445/health")
        val inference = probe("http://127.0.0.1:4444/health")
        val summary = "Infinity: ${chat ?: "sin conexión"} · Inferencia: ${inference ?: "sin conexión"}"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification(summary))
    }

    private fun probe(address: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 1500
                readTimeout = 1500
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            json.optString("status").takeIf { it.isNotBlank() } ?: "activo"
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun notification(status: String): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Infinity · Orquestador")
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText(status))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Infinity · Servicio en segundo plano",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Estado del servidor Infinity y de su motor de inferencia local."
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        monitor?.cancel(true)
        scheduler.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "infinity_foreground_orchestrator"
        const val NOTIFICATION_ID = 4445
    }
}
