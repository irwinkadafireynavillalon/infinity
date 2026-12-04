package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.engine.KdfAiDisplayEnhancer

/**
 * Receptor de arranque del sistema (Boot Receiver):
 * Se ejecuta automáticamente cada vez que se enciende o reinicia el dispositivo
 * para levantar en segundo plano el Demonio KDF STUDIO, el Servidor Local IA Offline (127.0.0.1:8888)
 * y el Optimizador Visual IA.
 */
class KdfBootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            runCatching {
                KdfAiDisplayEnhancer.initialize(context)
                KdfBackgroundDaemonService.startDaemon(context)
            }
        }
    }
}
