package com.example

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.engine.KdfAgentHubEngine
import com.example.engine.KdfAiDisplayEnhancer
import com.example.engine.KdfCoreLogicEngine
import com.example.engine.KdfMemoryManagerEngine
import com.example.service.KdfBackgroundDaemonService
import com.example.ui.MainScreen
import com.example.ui.theme.KDFStudioTheme
import com.example.ui.theme.KdfThemeManager
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inicializar motor TTS en español (es-MX)
        ttsEngine = TextToSpeech(this, this)

        // Inicializar gestor de temas dinámicos y suscripción Premium
        KdfThemeManager.initialize(this)

        // Inicializar todos los motores de la aplicación para funcionamiento inmediato al 100%
        KdfCoreLogicEngine.init(this)
        KdfAgentHubEngine.init(this)
        com.example.engine.KdfOrchestratorClient.init(this)
        KdfMemoryManagerEngine.initialize(this)
        KdfAiDisplayEnhancer.initialize(this)

        // Iniciar servicio en segundo plano, servidor local y gestor de superposición
        try {
            KdfBackgroundDaemonService.startDaemon(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            KDFStudioTheme {
                MainScreen()
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = ttsEngine?.setLanguage(Locale("es", "MX"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsEngine?.setLanguage(Locale("es"))
            }
            isTtsReady = true
        }
    }

    private fun speakSpanishMx(text: String) {
        if (isTtsReady && ttsEngine != null) {
            val clean = text.replace(Regex("[#*`_\\[\\]()]"), " ").trim()
            ttsEngine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.currentTimeMillis()}")
        }
    }

    override fun onDestroy() {
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        super.onDestroy()
    }
}
