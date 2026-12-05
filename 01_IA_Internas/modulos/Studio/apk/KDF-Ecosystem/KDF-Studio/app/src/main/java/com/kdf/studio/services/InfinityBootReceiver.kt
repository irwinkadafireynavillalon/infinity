package com.kdf.studio.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Solicita el reinicio del monitor foreground tras el arranque.
 * Android/OEM puede limitarlo; no se promete inmunidad frente al ahorro de batería.
 */
class InfinityBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, InfinityForegroundService::class.java)
            )
        } catch (error: Exception) {
            Log.w("InfinityBootReceiver", "Android no permitió iniciar el servicio al arrancar.", error)
        }
    }
}
