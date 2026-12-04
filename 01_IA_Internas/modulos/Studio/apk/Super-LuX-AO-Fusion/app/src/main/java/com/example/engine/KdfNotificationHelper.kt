package com.example.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class KdfNotificationItem(
    val id: Int,
    val title: String,
    val message: String,
    val category: String,
    val timestamp: String
)

object KdfNotificationHelper {
    private const val CHANNEL_SECURITY = "kdf_channel_security"
    private const val CHANNEL_COMPILER = "kdf_channel_compiler"
    private const val CHANNEL_SYSTEM = "kdf_channel_system"

    var notificationsEnabled by mutableStateOf(true)
    var securityAlertsEnabled by mutableStateOf(true)
    var compilerNotificationsEnabled by mutableStateOf(true)
    var aiNotificationsEnabled by mutableStateOf(true)
    var soundAndVibrationEnabled by mutableStateOf(true)
    var persistentMonitorEnabled by mutableStateOf(true)
    var floatingEdgeButtonEnabled by mutableStateOf(true)

    val notificationHistory = mutableStateListOf(
        KdfNotificationItem(
            id = 1001,
            title = "Red APN / VPN / DNS Lista",
            message = "Perfil APN KDF Móvil y Nodo México (12ms) sincronizados.",
            category = "Seguridad & Red",
            timestamp = "Hace 2 min"
        ),
        KdfNotificationItem(
            id = 1002,
            title = "Núcleo Autónomo Activo",
            message = "Monitoreo en segundo plano y motor 127.0.0.1:8080 operativos.",
            category = "Sistema IA",
            timestamp = "Hace 5 min"
        )
    )

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val importance = if (soundAndVibrationEnabled) {
                NotificationManager.IMPORTANCE_HIGH
            } else {
                NotificationManager.IMPORTANCE_LOW
            }

            val secChannel = NotificationChannel(
                CHANNEL_SECURITY,
                "Seguridad, APN, VPN y DNS",
                importance
            ).apply {
                description = "Alertas de cambios en APN, VPN, DNS, antirrastreo y conexiones USB"
                enableVibration(soundAndVibrationEnabled)
            }

            val compChannel = NotificationChannel(
                CHANNEL_COMPILER,
                "Compilador APK y Archivos",
                importance
            ).apply {
                description = "Avisos de compilación y compartición de paquetes APK"
                enableVibration(soundAndVibrationEnabled)
            }

            val sysChannel = NotificationChannel(
                CHANNEL_SYSTEM,
                "Núcleo Autónomo e IA",
                importance
            ).apply {
                description = "Notificaciones del asistente multimodal y parches en segundo plano"
                enableVibration(soundAndVibrationEnabled)
            }

            manager.createNotificationChannel(secChannel)
            manager.createNotificationChannel(compChannel)
            manager.createNotificationChannel(sysChannel)
        }
    }

    fun sendNotification(
        context: Context,
        title: String,
        message: String,
        category: String = "Sistema IA"
    ) {
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val notifId = Random.nextInt(2000, 99999)

        notificationHistory.add(
            0,
            KdfNotificationItem(
                id = notifId,
                title = title,
                message = message,
                category = category,
                timestamp = timeStr
            )
        )

        if (!notificationsEnabled) {
            Toast.makeText(context, "Notificaciones silenciadas en ajustes: $title", Toast.LENGTH_SHORT).show()
            return
        }

        if (category.contains("Seguridad") && !securityAlertsEnabled) return
        if (category.contains("Compilador") && !compilerNotificationsEnabled) return
        if (category.contains("IA") && !aiNotificationsEnabled) return

        runCatching {
            ensureChannels(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channelId = when {
                category.contains("Seguridad") -> CHANNEL_SECURITY
                category.contains("Compilador") -> CHANNEL_COMPILER
                else -> CHANNEL_SYSTEM
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(
                    if (soundAndVibrationEnabled) NotificationCompat.PRIORITY_HIGH
                    else NotificationCompat.PRIORITY_LOW
                )
                .setAutoCancel(true)

            manager?.notify(notifId, builder.build())
        }

        Toast.makeText(context, "🔔 $title: $message", Toast.LENGTH_SHORT).show()
    }

    fun clearHistory(context: Context) {
        notificationHistory.clear()
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancelAll()
        }
        Toast.makeText(context, "Historial y barra de notificaciones limpiados", Toast.LENGTH_SHORT).show()
    }
}
