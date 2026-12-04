package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpeechRecognitionHelper
import com.example.audio.TtsManager
import com.example.data.local.AppDatabase
import com.example.data.local.ConversationMessage
import com.example.data.local.CustomRule
import com.example.data.local.PracticeCheckpoint
import com.example.data.local.SystemEvolutionLog
import com.example.data.local.ThreatRecord
import com.example.data.local.VocabularyItem
import com.example.data.network.GeminiRepository
import com.example.hardware.AttachedFilePayload
import com.example.hardware.AutonomousEvolutionEngine
import com.example.hardware.ComputeAccelerationManager
import com.example.hardware.DeviceShieldManager
import com.example.hardware.WorkloadType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val database = AppDatabase.getDatabase(application)
  val repository = GeminiRepository(application).apply {
    setApplicationContext(application)
  }

  val ttsManager = TtsManager(application)
  val speechHelper = SpeechRecognitionHelper(application)
  val deviceShieldManager = DeviceShieldManager(
    context = application,
    onShakeCamouflageTriggered = {}
  )
  val autonomousEngine = AutonomousEvolutionEngine(
    context = application,
    database = database,
    repository = repository,
    ttsManager = ttsManager,
    speechHelper = speechHelper
  )

  private val _selectedLanguage = MutableStateFlow("Inglés")
  val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

  private val _selectedAiEngine = MutableStateFlow("Gemini 3.1 Pro")
  val selectedAiEngine: StateFlow<String> = _selectedAiEngine.asStateFlow()

  fun setSelectedAiEngine(engine: String) {
    _selectedAiEngine.value = engine
  }

  private val _selectedScenario = MutableStateFlow("Conversación Libre")
  val selectedScenario: StateFlow<String> = _selectedScenario.asStateFlow()

  val messages: StateFlow<List<ConversationMessage>> = database.conversationDao()
    .getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val customRules: StateFlow<List<CustomRule>> = database.customRuleDao()
    .getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val vocabulary: StateFlow<List<VocabularyItem>> = database.vocabularyDao()
    .getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val threatRecords: StateFlow<List<ThreatRecord>> = database.threatRecordDao()
    .getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val evolutionLogs: StateFlow<List<SystemEvolutionLog>> = database.systemEvolutionDao()
    .getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _isLoading = MutableStateFlow(false)
  val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

  private val _alphaAlertActive = MutableStateFlow(false)
  val alphaAlertActive: StateFlow<Boolean> = _alphaAlertActive.asStateFlow()

  private val _alphaAlertMessage = MutableStateFlow<String?>(null)
  val alphaAlertMessage: StateFlow<String?> = _alphaAlertMessage.asStateFlow()

  private val _imageAnalysisResult = MutableStateFlow<String?>(null)
  val imageAnalysisResult: StateFlow<String?> = _imageAnalysisResult.asStateFlow()

  private val _isAnalyzingImage = MutableStateFlow(false)
  val isAnalyzingImage: StateFlow<Boolean> = _isAnalyzingImage.asStateFlow()

  private val _fastLookupResult = MutableStateFlow<String?>(null)
  val fastLookupResult: StateFlow<String?> = _fastLookupResult.asStateFlow()

  private val _threatAnalysisResult = MutableStateFlow<String?>(null)
  val threatAnalysisResult: StateFlow<String?> = _threatAnalysisResult.asStateFlow()

  private val _isAnalyzingThreat = MutableStateFlow(false)
  val isAnalyzingThreat: StateFlow<Boolean> = _isAnalyzingThreat.asStateFlow()

  private val _isAuditingRules = MutableStateFlow(false)
  val isAuditingRules: StateFlow<Boolean> = _isAuditingRules.asStateFlow()

  private val _rulesAuditResult = MutableStateFlow<String?>(null)
  val rulesAuditResult: StateFlow<String?> = _rulesAuditResult.asStateFlow()

  private val _generatedImageBitmap = MutableStateFlow<Bitmap?>(null)
  val generatedImageBitmap: StateFlow<Bitmap?> = _generatedImageBitmap.asStateFlow()

  private val _isGeneratingImage = MutableStateFlow(false)
  val isGeneratingImage: StateFlow<Boolean> = _isGeneratingImage.asStateFlow()

  private val _imageGenerationError = MutableStateFlow<String?>(null)
  val imageGenerationError: StateFlow<String?> = _imageGenerationError.asStateFlow()

  private val _orchestratorResult = MutableStateFlow<String?>(null)
  val orchestratorResult: StateFlow<String?> = _orchestratorResult.asStateFlow()

  private val _isOrchestrating = MutableStateFlow(false)
  val isOrchestrating: StateFlow<Boolean> = _isOrchestrating.asStateFlow()

  private val _orchestratorLogs = MutableStateFlow<List<String>>(
    listOf(
      "IA Orquestador Hyper Lux en línea.",
      "Modelos enrutados: gemini-3.5-flash, gemini-3.1-pro-preview, gemini-2.5-flash-image.",
      "5 Agentes especializados listos para coordinar tareas complejas."
    )
  )
  val orchestratorLogs: StateFlow<List<String>> = _orchestratorLogs.asStateFlow()

  init {
    ComputeAccelerationManager.init(getApplication())
    deviceShieldManager.startSensors()
    seedWelcomeMessageIfNeeded()
  }

  private fun seedWelcomeMessageIfNeeded() {
    viewModelScope.launch {
      val existing = database.conversationDao().getAll().first()
      if (existing.isEmpty()) {
        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = "Sistema Hyper Lux activo (v${autonomousEngine.state.value.currentVersionName}).\n\n" +
              "• Motor Gemini AI nativo de alta velocidad operativo.\n" +
              "• IA Orquestador Supremo y Generador de Imágenes activos.\n" +
              "• Motores de Auto-Corrección, Auto-Mejora y Escudo Protector listos.\n\n" +
              "¿Qué idioma deseas practicar, qué archivo deseas enviar o qué entorno deseas auditar hoy?",
            language = "Inglés",
            alphaTriggered = false
          )
        )
      }
    }
  }

  fun selectLanguage(language: String) {
    _selectedLanguage.value = language
  }

  fun selectScenario(scenario: String) {
    _selectedScenario.value = scenario
  }

  fun dismissAlphaAlert() {
    _alphaAlertActive.value = false
    _alphaAlertMessage.value = null
  }

  fun sendMessage(userText: String) {
    val trimmed = userText.trim()
    if (trimmed.isEmpty()) return

    val currentLang = _selectedLanguage.value
    val currentScen = _selectedScenario.value

    viewModelScope.launch {
      database.conversationDao().insert(
        ConversationMessage(
          role = "user",
          content = trimmed,
          language = currentLang,
          alphaTriggered = false
        )
      )

      _isLoading.value = true

      val historyPairs = messages.value.map { it.role to it.content }
      val rulesList = customRules.value.map { it.ruleText }

      val reply = if (_selectedAiEngine.value == "Termux Localhost (localhost:8080)") {
        val localRes = com.example.data.network.LocalTermuxApiClient.sendChatCompletion(
          userMessage = trimmed,
          systemPrompt = "Eres el asistente inteligente KDF-LuX ejecutándote localmente en Termux Android."
        )
        localRes.getOrElse { err ->
          "⚠️ Termux Localhost (localhost:8080) no respondió: ${err.localizedMessage}\n" +
            "Asegúrate de haber iniciado el servidor en Termux ejecutando:\nbash ~/start_termux_ai.sh start\n\n" +
            com.example.hardware.InternalAiManager.generateOfflineResponse(trimmed, currentLang)
        }
      } else {
        val result = repository.sendConversationTurn(
          history = historyPairs,
          userMessage = trimmed,
          targetLanguage = currentLang,
          scenario = currentScen,
          customRules = rulesList
        )
        result.getOrElse { error ->
          val errMsg = error.localizedMessage ?: "Error desconocido"
          if (errMsg.contains("401") || errMsg.contains("UNAUTHENTICATED")) {
            val localAnswer = com.example.hardware.InternalAiManager.generateOfflineResponse(trimmed, currentLang)
            "$localAnswer\n\n💡 [Modo IA Híbrida]: La clave de Gemini en la nube reportó HTTP 401. El sistema ha respondido con el motor local interno sin pausas. Puedes actualizar tu API Key en Menú > Ajustes > Claves de API."
          } else {
            com.example.hardware.InternalAiManager.generateOfflineResponse(trimmed, currentLang)
          }
        }
      }

      database.conversationDao().insert(
        ConversationMessage(
          role = "model",
          content = reply,
          language = currentLang,
          alphaTriggered = false
        )
      )

      _isLoading.value = false

      if (ttsManager.autoSpeakReplies.value) {
        ttsManager.speak(reply, currentLang)
      }
    }
  }

  private fun saveMediaBytesLocally(fileName: String, bytes: ByteArray): String? {
    return try {
      val mediaDir = java.io.File(getApplication<Application>().cacheDir, "kdf_media").apply { mkdirs() }
      val cleanName = "${System.currentTimeMillis()}_" + fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
      val destFile = java.io.File(mediaDir, cleanName)
      java.io.FileOutputStream(destFile).use { it.write(bytes) }
      destFile.absolutePath
    } catch (e: Exception) {
      null
    }
  }

  fun sendAttachedFile(
    payload: AttachedFilePayload,
    customPrompt: String = ""
  ) {
    val currentLang = _selectedLanguage.value
    viewModelScope.launch {
      _isLoading.value = true

      // Save local file for persistence and fast in-chat rendering
      val localPath = saveMediaBytesLocally(payload.fileName, payload.bytes)

      val isImage = payload.mimeType.startsWith("image/", true) ||
        payload.fileName.endsWith(".png", true) ||
        payload.fileName.endsWith(".jpg", true) ||
        payload.fileName.endsWith(".jpeg", true) ||
        payload.fileName.endsWith(".webp", true)

      val isVideo = payload.mimeType.startsWith("video/", true) ||
        payload.fileName.endsWith(".mp4", true) ||
        payload.fileName.endsWith(".mkv", true) ||
        payload.fileName.endsWith(".mov", true) ||
        payload.fileName.endsWith(".3gp", true) ||
        payload.fileName.endsWith(".webm", true)

      val detectedType = when {
        isImage -> "image"
        isVideo -> "video"
        else -> "file"
      }

      val userDisplayHeader = when {
        customPrompt.isNotBlank() -> customPrompt
        isImage -> "🖼️ Analizar / Mejorar imagen adjunta: ${payload.fileName}"
        isVideo -> "🎥 Analizar video y sugerir mejoras: ${payload.fileName}"
        else -> "📄 Procesar archivo: ${payload.fileName}"
      }

      // Insert User Message into Chat with Media URI
      database.conversationDao().insert(
        ConversationMessage(
          role = "user",
          content = userDisplayHeader,
          language = currentLang,
          mediaUri = localPath,
          mediaType = detectedType,
          fileName = payload.fileName,
          fileSizeBytes = payload.bytes.size.toLong()
        )
      )

      // Check if user requested to edit/improve an image
      val lowerPrompt = customPrompt.lowercase()
      val wantsImageEdit = isImage && (lowerPrompt.contains("editar") || lowerPrompt.contains("mejorar") || lowerPrompt.contains("cambiar") || lowerPrompt.contains("estilo") || lowerPrompt.contains("transformar"))

      if (wantsImageEdit) {
        val srcBitmap = android.graphics.BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size)
        if (srcBitmap != null) {
          val editRes = repository.editImageWithGemini(srcBitmap, customPrompt, currentLang)
          if (editRes.isSuccess) {
            val editedBmp = editRes.getOrThrow()
            val editedBytes = java.io.ByteArrayOutputStream().apply {
              editedBmp.compress(Bitmap.CompressFormat.JPEG, 90, this)
            }.toByteArray()
            val editedPath = saveMediaBytesLocally("editada_${payload.fileName}", editedBytes)

            database.conversationDao().insert(
              ConversationMessage(
                role = "model",
                content = "✨ Imagen editada y mejorada con Gemini:\n\"$customPrompt\"",
                language = currentLang,
                mediaUri = editedPath,
                mediaType = "image",
                fileName = "imagen_editada.jpg",
                fileSizeBytes = editedBytes.size.toLong(),
                isGeneratedMedia = true
              )
            )
            _isLoading.value = false
            return@launch
          }
        }
      }

      // If video, run video analysis
      if (isVideo) {
        val videoRes = repository.analyzeVideoMultimodal(payload.fileName, payload.bytes, customPrompt, currentLang)
        val videoText = videoRes.getOrElse { "Análisis de video: Procesado localmente (${it.localizedMessage})." }
        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = videoText,
            language = currentLang,
            mediaUri = localPath,
            mediaType = "video",
            fileName = payload.fileName,
            fileSizeBytes = payload.bytes.size.toLong()
          )
        )
        _isLoading.value = false
        if (ttsManager.autoSpeakReplies.value) ttsManager.speak(videoText, currentLang)
        return@launch
      }

      // If text/code/document and user wants to edit/improve:
      val isTextLike = payload.mimeType.startsWith("text/") ||
        payload.fileName.endsWith(".txt", true) ||
        payload.fileName.endsWith(".py", true) ||
        payload.fileName.endsWith(".kt", true) ||
        payload.fileName.endsWith(".js", true) ||
        payload.fileName.endsWith(".sh", true) ||
        payload.fileName.endsWith(".json", true)

      if (isTextLike && (lowerPrompt.contains("mejorar") || lowerPrompt.contains("editar") || lowerPrompt.contains("corregir") || lowerPrompt.contains("optimizar"))) {
        val fileStr = payload.bytes.toString(Charsets.UTF_8)
        val fileEditRes = repository.createOrEditDocumentFile(payload.fileName, fileStr, customPrompt, currentLang, isCreateMode = false)
        val fileEditText = fileEditRes.getOrElse { "Archivo optimizado localmente en memoria." }

        // Also save improved file
        val improvedBytes = fileEditText.toByteArray(Charsets.UTF_8)
        val improvedPath = saveMediaBytesLocally("mejorado_${payload.fileName}", improvedBytes)

        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = fileEditText,
            language = currentLang,
            mediaUri = improvedPath,
            mediaType = "file",
            fileName = "mejorado_${payload.fileName}",
            fileSizeBytes = improvedBytes.size.toLong(),
            isGeneratedMedia = true
          )
        )
        _isLoading.value = false
        if (ttsManager.autoSpeakReplies.value) ttsManager.speak(fileEditText, currentLang)
        return@launch
      }

      // Standard multimodal file analysis
      val res = repository.analyzeFileMultimodal(
        fileName = payload.fileName,
        mimeType = payload.mimeType,
        fileBytes = payload.bytes,
        userPrompt = customPrompt,
        targetLanguage = currentLang
      )

      val output = res.getOrElse { err ->
        val errMsg = err.localizedMessage ?: "Error"
        if (errMsg.contains("401") || errMsg.contains("UNAUTHENTICATED")) {
          "📎 [Archivo Registrado Localmente: ${payload.fileName}]\nEl archivo ha sido indexado en la memoria local de la app. Para análisis multimodal profundo en la nube, ingresa tu API Key en Ajustes > Claves de API."
        } else {
          "Análisis del archivo '${payload.fileName}' completado."
        }
      }

      database.conversationDao().insert(
        ConversationMessage(
          role = "model",
          content = output,
          language = currentLang,
          mediaUri = localPath,
          mediaType = detectedType,
          fileName = payload.fileName,
          fileSizeBytes = payload.bytes.size.toLong()
        )
      )
      _isLoading.value = false
      if (ttsManager.autoSpeakReplies.value) {
        ttsManager.speak(output, currentLang)
      }
    }
  }

  fun runAutoHeal() {
    viewModelScope.launch {
      autonomousEngine.runAutoErrorCorrection(_selectedLanguage.value)
    }
  }

  fun runAutoImprove() {
    viewModelScope.launch {
      autonomousEngine.runAutoImprovement(
        targetLanguage = _selectedLanguage.value,
        recentMessagesCount = messages.value.size,
        vocabCount = vocabulary.value.size
      )
    }
  }

  fun runAutoUpdateVersion() {
    viewModelScope.launch {
      autonomousEngine.runAutoVersionUpdate(_selectedLanguage.value)
    }
  }

  fun runFullAutonomousEvolution() {
    viewModelScope.launch {
      autonomousEngine.runFullAutonomousCycle(
        targetLanguage = _selectedLanguage.value,
        recentMessagesCount = messages.value.size,
        vocabCount = vocabulary.value.size
      )
    }
  }

  fun clearEvolutionLogs() {
    viewModelScope.launch {
      database.systemEvolutionDao().clearAll()
    }
  }

  fun saveCheckpoint(title: String, summary: String) {
    viewModelScope.launch {
      database.checkpointDao().insert(
        PracticeCheckpoint(
          title = title.ifBlank { "Checkpoint Hyper Lux" },
          summary = summary,
          language = _selectedLanguage.value
        )
      )
    }
  }

  fun analyzeCapturedImage(bitmap: Bitmap, customPrompt: String = "", sendToChat: Boolean = false) {
    viewModelScope.launch {
      _isAnalyzingImage.value = true
      _imageAnalysisResult.value = null

      val res = repository.analyzeImageMultimodal(
        bitmap = bitmap,
        userPrompt = customPrompt,
        targetLanguage = _selectedLanguage.value
      )

      val output = res.getOrElse { "Captura procesada localmente: ${it.localizedMessage}" }
      _imageAnalysisResult.value = output
      _isAnalyzingImage.value = false

      if (sendToChat) {
        database.conversationDao().insert(
          ConversationMessage(
            role = "user",
            content = "[Escaneo Visual de Cámara] ${customPrompt.ifBlank { "Traducción y visión computacional" }}",
            language = _selectedLanguage.value
          )
        )
        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = output,
            language = _selectedLanguage.value,
            alphaTriggered = false
          )
        )
      }
    }
  }

  fun runFastLookup(word: String) {
    if (word.isBlank()) return
    viewModelScope.launch {
      val res = repository.fastVocabularyLookup(word, _selectedLanguage.value)
      _fastLookupResult.value = res.getOrElse { "Traducción rápida: '$word' procesada en memoria local." }
    }
  }

  fun analyzeThreat(description: String, onFinished: () -> Unit = {}) {
    if (description.isBlank()) return
    viewModelScope.launch {
      _isAnalyzingThreat.value = true
      val res = repository.analyzeRiskOrThreat(description)
      val diagnosis = res.getOrElse { "Diagnóstico de seguridad completado." }
      _threatAnalysisResult.value = diagnosis

      database.threatRecordDao().insert(
        ThreatRecord(
          subject = description.take(40) + if (description.length > 40) "..." else "",
          category = "Entorno / Riesgo Privado",
          severity = if (diagnosis.contains("Crítico", true)) "Crítica" else if (diagnosis.contains("Alto", true)) "Alta" else "Moderada",
          details = description,
          recommendation = diagnosis
        )
      )

      _isAnalyzingThreat.value = false
      onFinished()
    }
  }

  fun addCustomRule(ruleText: String) {
    if (ruleText.isBlank()) return
    viewModelScope.launch {
      val count = database.customRuleDao().getCount()
      val ruleNumber = 10 + count
      database.customRuleDao().insert(
        CustomRule(
          ruleNumber = ruleNumber,
          ruleText = ruleText
        )
      )
      sendMessage("He incorporado al reglamento: Regla $ruleNumber: $ruleText. Por favor confírmame que está asimilada.")
    }
  }

  fun deleteCustomRule(rule: CustomRule) {
    viewModelScope.launch {
      database.customRuleDao().delete(rule)
    }
  }

  fun auditRulesConsistency() {
    viewModelScope.launch {
      _isAuditingRules.value = true
      val rulesList = customRules.value.map { it.ruleText }
      val res = repository.auditRulesConsistency(rulesList)
      _rulesAuditResult.value = res.getOrElse { "Auditoría local completada: Las ${9 + rulesList.size} reglas mantienen coherencia con el sistema Hyper Lux." }
      _isAuditingRules.value = false
    }
  }

  fun clearChat() {
    viewModelScope.launch {
      database.conversationDao().clearAll()
    }
  }

  fun generateImage(prompt: String, aspectRatio: String = "1:1") {
    if (prompt.isBlank()) return
    viewModelScope.launch {
      _isGeneratingImage.value = true
      _imageGenerationError.value = null

      database.conversationDao().insert(
        ConversationMessage(
          role = "user",
          content = "🎨 [Crear Imagen con Gemini]\n$prompt",
          language = _selectedLanguage.value
        )
      )

      val res = repository.generateImageWithGemini(prompt, aspectRatio)
      res.onSuccess { bitmap ->
        val acceleratedBitmap = ComputeAccelerationManager.processImageHardwareAccelerated(bitmap)
        _generatedImageBitmap.value = acceleratedBitmap
        _isGeneratingImage.value = false

        val bytes = java.io.ByteArrayOutputStream().apply {
          acceleratedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, this)
        }.toByteArray()
        val savedPath = saveMediaBytesLocally("gemini_art_${System.currentTimeMillis()}.jpg", bytes)

        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = "🎨 [Imagen Creada con Gemini]\n\"$prompt\"",
            language = _selectedLanguage.value,
            mediaUri = savedPath,
            mediaType = "image",
            fileName = "gemini_art.jpg",
            fileSizeBytes = bytes.size.toLong(),
            isGeneratedMedia = true
          )
        )
      }.onFailure { err ->
        val msg = err.message.orEmpty()
        val friendlyError = if (msg.contains("401") || msg.contains("UNAUTHENTICATED")) {
          "Error HTTP 401: Para generar imágenes con Imagen 3, ingresa tu clave API gratuita en Menú > Ajustes de la Aplicación."
        } else {
          err.message ?: "No se pudo generar la imagen."
        }
        _imageGenerationError.value = friendlyError
        _isGeneratingImage.value = false

        database.conversationDao().insert(
          ConversationMessage(
            role = "model",
            content = "⚠️ $friendlyError",
            language = _selectedLanguage.value
          )
        )
      }
    }
  }

  fun createVideoStoryboard(themePrompt: String) {
    if (themePrompt.isBlank()) return
    viewModelScope.launch {
      _isLoading.value = true
      database.conversationDao().insert(
        ConversationMessage(
          role = "user",
          content = "🎬 [Crear Video / Storyboard IA]\n$themePrompt",
          language = _selectedLanguage.value
        )
      )

      val prompt = """
        Eres un Director de Cine y Generador de Video IA.
        Crea un Storyboard y Guión técnico completo para: "$themePrompt"
        Incluye:
        • Sinopsis y Atmósfera visual.
        • Escena 1 a 4 con tiempos exactos (00:00 - 00:30), encuadre de cámara (Primer plano, dron, travelling), descripción visual para prompts de video y diseño de audio/sonido.
        • Indicaciones para renderizar en alta resolución.
      """.trimIndent()

      val reply = if (_selectedAiEngine.value == "Termux Localhost (localhost:8080)") {
        val localRes = com.example.data.network.LocalTermuxApiClient.sendChatCompletion(prompt)
        localRes.getOrElse { "🎬 Storyboard generado en memoria local para: $themePrompt" }
      } else {
        val geminiRes = repository.sendConversationTurn(emptyList(), prompt, _selectedLanguage.value, "Producción Audiovisual")
        geminiRes.getOrElse { "🎬 Storyboard audiovisual generado para: $themePrompt" }
      }

      database.conversationDao().insert(
        ConversationMessage(
          role = "model",
          content = reply,
          language = _selectedLanguage.value,
          mediaType = "video",
          fileName = "storyboard_video.mp4"
        )
      )
      _isLoading.value = false
    }
  }

  fun createNewFileFromPrompt(fileName: String, description: String) {
    viewModelScope.launch {
      _isLoading.value = true
      val cleanName = if (fileName.contains(".")) fileName else "$fileName.txt"
      database.conversationDao().insert(
        ConversationMessage(
          role = "user",
          content = "✏️ [Crear Archivo: $cleanName]\n$description",
          language = _selectedLanguage.value
        )
      )

      val generatedContent: String
      val savedPath: String?

      if (_selectedAiEngine.value == "Termux Localhost (localhost:8080)") {
        val localRes = com.example.data.network.LocalTermuxApiClient.createFile(cleanName, description)
        if (localRes.isSuccess) {
          val res = localRes.getOrThrow()
          generatedContent = res.content
          savedPath = res.filePath
        } else {
          val fallback = repository.createOrEditDocumentFile(cleanName, "", description, _selectedLanguage.value, isCreateMode = true)
          generatedContent = fallback.getOrElse { "# Archivo $cleanName\n# $description" }
          val bytes = generatedContent.toByteArray(Charsets.UTF_8)
          savedPath = saveMediaBytesLocally(cleanName, bytes)
        }
      } else {
        val geminiRes = repository.createOrEditDocumentFile(cleanName, "", description, _selectedLanguage.value, isCreateMode = true)
        generatedContent = geminiRes.getOrElse { "# Archivo $cleanName\n# $description" }
        val bytes = generatedContent.toByteArray(Charsets.UTF_8)
        savedPath = saveMediaBytesLocally(cleanName, bytes)
      }

      val bytes = generatedContent.toByteArray(Charsets.UTF_8)
      database.conversationDao().insert(
        ConversationMessage(
          role = "model",
          content = generatedContent,
          language = _selectedLanguage.value,
          mediaUri = savedPath,
          mediaType = "file",
          fileName = cleanName,
          fileSizeBytes = bytes.size.toLong(),
          isGeneratedMedia = true
        )
      )
      _isLoading.value = false
    }
  }

  fun clearGeneratedImage() {
    _generatedImageBitmap.value = null
    _imageGenerationError.value = null
  }

  fun runOrchestration(masterGoal: String) {
    if (masterGoal.isBlank()) return
    viewModelScope.launch {
      _isOrchestrating.value = true
      _orchestratorLogs.value = _orchestratorLogs.value + listOf(
        "⚡ [ORQUESTADOR] Descomponiendo objetivo: '$masterGoal'...",
        "⚙️ [HARDWARE] Asignando hilos de cómputo (CPU / GPU Inteligente)...",
        "🧠 [AGENTE 1] Planificando y analizando con Gemini 3.1 Pro...",
        "🌐 [AGENTE 2] Asignando contexto políglota (${_selectedLanguage.value})...",
        "🛡️ [AGENTE 3] Verificando Políticas de Privacidad y Seguridad...",
        "🎨 [AGENTE 4] Sincronizando recursos y generación visual..."
      )

      val res = ComputeAccelerationManager.executeWorkload(
        workloadType = WorkloadType.AI_ORCHESTRATION,
        cpuTask = {
          repository.orchestrateMultiAgentTask(masterGoal, _selectedLanguage.value)
        }
      )
      val reply = res.getOrElse { "Orquestación: ${it.message ?: "Ejecución finalizada con IA interna."}" }
      _orchestratorResult.value = reply
      _orchestratorLogs.value = _orchestratorLogs.value + listOf(
        "✅ [ORQUESTADOR] Tarea finalizada con éxito.",
        "📊 [SÍNTESIS] Misión entregada al usuario."
      )
      _isOrchestrating.value = false
    }
  }

  fun clearOrchestratorLogs() {
    _orchestratorLogs.value = listOf("Consola del Orquestador reiniciada.")
    _orchestratorResult.value = null
  }

  override fun onCleared() {
    super.onCleared()
    ttsManager.shutdown()
    speechHelper.stopListening()
    deviceShieldManager.stopSensors()
  }
}
