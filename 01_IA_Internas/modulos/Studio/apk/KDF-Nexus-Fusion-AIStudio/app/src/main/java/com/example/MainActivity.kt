package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KdfRepository
import com.example.model.AttachedFilePayload
import com.example.model.ChatTurnItem
import com.example.model.KdfEndpointNode
import com.example.model.KdfUiState
import com.example.model.LinkHealthState
import com.example.ui.components.*
import com.example.ui.theme.CyberBotCenter
import com.example.ui.theme.CyberBotEnd
import com.example.ui.theme.CyberBotStart
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberDeepBlack
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberGoldDark
import com.example.ui.theme.CyberGoldLight
import com.example.ui.theme.CyberHeaderBg
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberPurpleDark
import com.example.ui.theme.CyberPurpleMid
import com.example.ui.theme.CyberSurfaceDark
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.StatusOfflineRed
import com.example.ui.theme.StatusOnlineGreen
import com.example.ui.theme.StatusProbingGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSilver
import com.example.ui.theme.TextWhite
import com.example.viewmodel.KdfViewModel
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private val viewModel: KdfViewModel by viewModels()
    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ttsEngine = TextToSpeech(this, this)

        viewModel.onAutoSpeakBotReply = { messageId, cleanText ->
            speakMessage(messageId, cleanText, forceSpeak = true)
        }

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                KdfNexusScreen(
                    uiState = uiState,
                    onProbeNodes = {
                        hapticTap()
                        viewModel.probeConnectivity()
                    },
                    onOpenCustomUrlDialog = {
                        hapticTap()
                        viewModel.openCustomUrlDialog()
                    },
                    onDismissCustomUrlDialog = viewModel::dismissCustomUrlDialog,
                    onSaveCustomUrl = { url ->
                        hapticTap()
                        viewModel.saveCustomUrlAndProbe(url)
                    },
                    onSelectNode = { node ->
                        hapticTap()
                        viewModel.selectPreferredNode(node)
                    },
                    onToggleAutoTts = {
                        hapticTap()
                        val enabled = viewModel.toggleAutoTts()
                        if (!enabled) {
                            stopSpeaking()
                        }
                        Toast.makeText(
                            this,
                            if (enabled) getString(R.string.toast_tts_auto_on)
                            else getString(R.string.toast_tts_auto_off),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSpeakToggleMessage = { msg ->
                        hapticTap()
                        val clean = KdfRepository.cleanTextForSpeech(msg.text)
                        speakMessage(msg.id, clean, forceSpeak = false)
                    },
                    onCopyMessage = { text ->
                        hapticTap()
                        copyToClipboard(text)
                    },
                    onShareMessage = { text ->
                        hapticTap()
                        shareText(text, "Respuesta KDF Nexus")
                    },
                    onExportTranscript = {
                        hapticTap()
                        val transcript = viewModel.formatFullTranscript()
                        shareText(transcript, "Transcripción Completa KDF Nexus")
                    },
                    onOpenNewChatDialog = {
                        hapticTap()
                        viewModel.openNewChatDialog()
                    },
                    onDismissNewChatDialog = viewModel::dismissNewChatDialog,
                    onConfirmNewChat = {
                        hapticTap()
                        stopSpeaking()
                        viewModel.confirmClearChat()
                        Toast.makeText(this, R.string.toast_chat_cleared, Toast.LENGTH_SHORT).show()
                    },
                    onAttachUri = { uri ->
                        hapticTap()
                        viewModel.attachFileFromUri(uri) { errMsg ->
                            Toast.makeText(this, errMsg, Toast.LENGTH_LONG).show()
                        }
                    },
                    onRemoveAttachment = {
                        hapticTap()
                        viewModel.clearAttachment()
                    },
                    onSendPrompt = { promptText ->
                        hapticTap()
                        viewModel.sendPrompt(promptText)
                    }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val esMx = Locale("es", "MX")
            val result = ttsEngine?.setLanguage(esMx)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsEngine?.setLanguage(Locale("es"))
            }
            ttsEngine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    viewModel.setCurrentlySpeakingMessageId(utteranceId)
                }

                override fun onDone(utteranceId: String?) {
                    viewModel.setCurrentlySpeakingMessageId(null)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    viewModel.setCurrentlySpeakingMessageId(null)
                }
            })
            isTtsReady = true
        }
    }

    private fun speakMessage(messageId: String, cleanText: String, forceSpeak: Boolean) {
        val engine = ttsEngine
        if (!isTtsReady || engine == null) {
            Toast.makeText(this, "Motor TTS (es-MX) inicializando...", Toast.LENGTH_SHORT).show()
            return
        }
        val currentlySpeaking = viewModel.uiState.value.currentlySpeakingMessageId
        if (!forceSpeak && engine.isSpeaking && currentlySpeaking == messageId) {
            stopSpeaking()
            return
        }
        engine.stop()
        viewModel.setCurrentlySpeakingMessageId(messageId)
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    private fun stopSpeaking() {
        ttsEngine?.stop()
        viewModel.setCurrentlySpeakingMessageId(null)
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Respuesta KDF Nexus", text))
        Toast.makeText(this, R.string.toast_copied, Toast.LENGTH_SHORT).show()
    }

    private fun shareText(text: String, subject: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(sendIntent, subject))
    }

    private fun hapticTap() {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(20)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun KdfNexusScreen(
    uiState: KdfUiState,
    onProbeNodes: () -> Unit,
    onOpenCustomUrlDialog: () -> Unit,
    onDismissCustomUrlDialog: () -> Unit,
    onSaveCustomUrl: (String) -> Unit,
    onSelectNode: (KdfEndpointNode) -> Unit,
    onToggleAutoTts: () -> Unit,
    onSpeakToggleMessage: (ChatTurnItem) -> Unit,
    onCopyMessage: (String) -> Unit,
    onShareMessage: (String) -> Unit,
    onExportTranscript: () -> Unit,
    onOpenNewChatDialog: () -> Unit,
    onDismissNewChatDialog: () -> Unit,
    onConfirmNewChat: () -> Unit,
    onAttachUri: (android.net.Uri) -> Unit,
    onRemoveAttachment: () -> Unit,
    onSendPrompt: (String) -> Unit
) {
    val context = LocalContext.current
    var promptText by rememberSaveable { mutableStateOf("") }
    var showTopBarOptionsModal by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onAttachUri(uri)
        }
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                promptText = if (promptText.isBlank()) spoken else "$promptText $spoken"
            }
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    // Barra Superior 3D Cyberpunk con los 3 Menús Desplegables:
    // Izquierda: KDF-Studio | Centro: Servidor & 5 Funciones | Derecha: KDF-Tools
    var showStudioMenuModal by rememberSaveable { mutableStateOf(false) }
    var showToolsMenuModal by rememberSaveable { mutableStateOf(false) }
    var activeMediaMode by rememberSaveable { mutableStateOf("auto") }
    var selectedTab by rememberSaveable { mutableStateOf(0) } // 0: Chatbot AO, 1: Lab USB, 2: Workspace/Código, 3: Servidor/Termux

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack),
        containerColor = CyberDeepBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberHeaderBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Lado Izquierdo: KDF-Studio Dropdown
                    CyberOvalButton(
                        text = "☰ KDF-Studio ▾",
                        textColor = CyberGold,
                        borderColor = CyberPurple,
                        onClick = { showStudioMenuModal = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("top_left_studio_menu")
                    )

                    // Centro: Super LuX AO · Servidor (:8888), Orquestador (:4250) y 5 Funciones
                    CyberOvalButton(
                        text = "⚡ Super LuX AO ▾",
                        textColor = CyberCyan,
                        borderColor = CyberCyan,
                        onClick = { showTopBarOptionsModal = true },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(40.dp)
                            .testTag("top_center_server_menu")
                    )

                    // Lado Derecho: KDF-Tools Dropdown
                    CyberOvalButton(
                        text = "🛠️ KDF-Tools ▾",
                        textColor = StatusOnlineGreen,
                        borderColor = StatusOnlineGreen,
                        onClick = { showToolsMenuModal = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("top_right_tools_menu")
                    )
                }

                // Selector de Pestañas Cyberpunk (Chatbot / Lab USB / Studio / Servidor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        "💬 Chatbot AO" to 0,
                        "🛠️ Lab USB (Tools)" to 1,
                        "📂 Studio & Código" to 2,
                        "🐧 Servidor & Termux" to 3
                    )
                    tabs.forEach { (title, idx) ->
                        val isTabSelected = selectedTab == idx
                        CyberMessageActionChip(
                            label = title,
                            textColor = if (isTabSelected) CyberDeepBlack else if (idx == 1) StatusOnlineGreen else if (idx == 2) CyberGold else CyberCyan,
                            borderColor = if (isTabSelected) CyberCyan else CyberSurfaceElevated,
                            onClick = { selectedTab = idx },
                            testTag = "nav_tab_$idx"
                        )
                    }
                }

                // Barra de modos KDF-MediaStudio + Auto-Setup Termux integrada en el Chat
                if (selectedTab == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val mediaModes = listOf(
                            "💬 Chat / Auto" to "auto",
                            "✨ Imagen 8K" to "create_image",
                            "🎬 Video MP4" to "create_video",
                            "🔍 Mejorar 4K" to "enhance_4k",
                            "🎨 Restaurar" to "restore_old",
                            "👕 Cambiar Ropa" to "clothing_swap",
                            "🐧 Auto-Setup Termux" to "termux_setup"
                        )
                        mediaModes.forEach { (label, modeKey) ->
                            val isSelected = activeMediaMode == modeKey
                            CyberMessageActionChip(
                                label = label,
                                textColor = if (isSelected) CyberDeepBlack else CyberGold,
                                borderColor = if (isSelected) CyberGold else CyberPurple,
                                onClick = {
                                    activeMediaMode = modeKey
                                    if (modeKey == "termux_setup") {
                                        onSendPrompt("ejecuta kdf-studio status")
                                    }
                                },
                                testTag = "media_mode_$modeKey"
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberHeaderBg)
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    AnimatedVisibility(visible = uiState.attachedFile != null) {
                        uiState.attachedFile?.let { file ->
                            FileAttachmentPreviewBar(
                                attachedFile = file,
                                onRemove = onRemoveAttachment
                            )
                        }
                    }

                    CyberBottomInputBar(
                        promptText = promptText,
                        onPromptChange = { promptText = it },
                        isSending = uiState.isSending,
                        hasAttachment = uiState.attachedFile != null,
                        healthState = uiState.healthState,
                        onOpenOptionsClick = { showTopBarOptionsModal = true },
                        onAttachClick = {
                            try {
                                filePickerLauncher.launch("*/*")
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(
                                    context,
                                    "No se encontró selector de archivos en el dispositivo",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onVoiceClick = {
                            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                                putExtra(
                                    RecognizerIntent.EXTRA_PROMPT,
                                    "Habla en español (es-MX) para Super LuX AO..."
                                )
                            }
                            try {
                                speechRecognizerLauncher.launch(speechIntent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(
                                    context,
                                    "Reconocimiento de voz no disponible en este dispositivo",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onSendClick = {
                            if (promptText.isNotBlank() || uiState.attachedFile != null) {
                                val toSend = promptText
                                promptText = ""
                                val pLow = toSend.lowercase()
                                if (pLow.contains("herramienta") || pLow.contains("lab usb") || pLow.contains("kdf-tools")) {
                                    selectedTab = 1
                                } else if (pLow.contains("workspace") || pLow.contains("editor") || pLow.contains("codigo") || pLow.contains("código")) {
                                    selectedTab = 2
                                } else if (pLow.contains("servidor") || pLow.contains("termux")) {
                                    selectedTab = 3
                                } else if (pLow.contains("chat") || pLow.contains("pantalla principal")) {
                                    selectedTab = 0
                                }
                                onSendPrompt(toSend)
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            1 -> {
                Box(modifier = Modifier.padding(innerPadding)) {
                    KdfToolsUsbLabScreen(onExecuteAction = { cmd -> onSendPrompt(cmd) })
                }
            }
            2 -> {
                Box(modifier = Modifier.padding(innerPadding)) {
                    KdfStudioWorkspaceScreen(onExecuteAction = { cmd -> onSendPrompt(cmd) })
                }
            }
            3 -> {
                Box(modifier = Modifier.padding(innerPadding)) {
                    KdfServerTermuxScreen(onExecuteAction = { cmd -> onSendPrompt(cmd) })
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                        .background(CyberDeepBlack)
                        .testTag("chat_messages_list"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = uiState.messages,
                        key = { it.id }
                    ) { turn ->
                        CyberMessageBubble(
                            turn = turn,
                            isSpeaking = uiState.currentlySpeakingMessageId == turn.id,
                            onSpeakToggle = { onSpeakToggleMessage(turn) },
                            onCopy = { onCopyMessage(turn.text) },
                            onShare = { onShareMessage(turn.text) }
                        )
                    }
                }
            }
        }
    }

    if (showStudioMenuModal) {
        AlertDialog(
            onDismissRequest = { showStudioMenuModal = false },
            containerColor = CyberSurfaceDark,
            titleContentColor = CyberGold,
            textContentColor = TextWhite,
            title = {
                Text("☰ KDF-STUDIO // INGENIERÍA & WORKSPACE", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOvalButton(
                        text = "📂 Abrir Pantalla Completa Workspace",
                        textColor = CyberCyan,
                        borderColor = CyberGold,
                        onClick = {
                            selectedTab = 2
                            showStudioMenuModal = false
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    )
                    val studioActions = listOf(
                        "📦 Compilar APK Nativo en Vivo" to "ejecuta bash ~/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/build_kdf_nexus.sh",
                        "🛠️ Función 3: Estado Android CLI & Studio" to "ejecuta kdf-studio func3",
                        "⚡ Activar Antigravity CLI (agy) en 2º Plano" to "activar agy",
                        "☁️ Función 4: GitHub, SSH & 5 Cuentas Google" to "ejecuta kdf-studio func4",
                        "🐧 Auto-Setup Termux (Paquetes y Config)" to "ejecuta kdf-studio status"
                    )
                    studioActions.forEach { (label, cmd) ->
                        CyberOvalButton(
                            text = label,
                            textColor = CyberGold,
                            borderColor = CyberPurple,
                            onClick = {
                                showStudioMenuModal = false
                                onSendPrompt(cmd)
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudioMenuModal = false }) {
                    Text("Cerrar", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showToolsMenuModal) {
        AlertDialog(
            onDismissRequest = { showToolsMenuModal = false },
            containerColor = CyberSurfaceDark,
            titleContentColor = StatusOnlineGreen,
            textContentColor = TextWhite,
            title = {
                Text("🛠️ KDF-TOOLS // LABORATORIO USB", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOvalButton(
                        text = "🛠️ Abrir Pantalla Completa Laboratorio USB",
                        textColor = Color.Black,
                        borderColor = StatusOnlineGreen,
                        onClick = {
                            selectedTab = 1
                            showToolsMenuModal = false
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    )
                    val toolsActions = listOf(
                        "🔍 Función 1: Diagnóstico por USB (ADB/Fastboot)" to "ejecuta kdf-studio func1 diag",
                        "🔓 Función 3: Bypass FRP Universal USB" to "ejecuta kdf-studio func3 usb frp_bypass",
                        "📡 Función 3: Reparación Red / IMEI" to "ejecuta kdf-studio func3 usb imei_network",
                        "🛡️ Función 3: Desbloqueo PayJoy / MDM" to "ejecuta kdf-studio func3 usb payjoy_mdm_unlock",
                        "🍎 Función 3: Bypass iCloud / iOS USB" to "ejecuta kdf-studio func3 usb icloud_ios_bypass",
                        "⚡ Función 3: Qualcomm EDL 9008 & Flasheo" to "ejecuta kdf-studio func3 usb edl_flasher",
                        "🔓 Función 3: Desbloqueo Bootloader" to "ejecuta kdf-studio func3 usb bootloader_unlock"
                    )
                    toolsActions.forEach { (label, cmd) ->
                        CyberOvalButton(
                            text = label,
                            textColor = StatusOnlineGreen,
                            borderColor = CyberCyan,
                            onClick = {
                                showToolsMenuModal = false
                                onSendPrompt(cmd)
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showToolsMenuModal = false }) {
                    Text("Cerrar", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showTopBarOptionsModal) {
        CyberOptionsMenuModal(
            uiState = uiState,
            onDismiss = { showTopBarOptionsModal = false },
            onProbeNodes = onProbeNodes,
            onOpenCustomUrl = {
                showTopBarOptionsModal = false
                onOpenCustomUrlDialog()
            },
            onSelectNode = onSelectNode,
            onToggleAutoTts = onToggleAutoTts,
            onExportTranscript = {
                showTopBarOptionsModal = false
                onExportTranscript()
            },
            onNewChat = {
                showTopBarOptionsModal = false
                onOpenNewChatDialog()
            }
        )
    }

    if (uiState.showCustomUrlDialog) {
        CustomUrlConfigDialog(
            initialUrl = uiState.customUrl,
            onDismiss = onDismissCustomUrlDialog,
            onSaveAndProbe = onSaveCustomUrl
        )
    }

    if (uiState.showNewChatDialog) {
        NewChatConfirmationDialog(
            onDismiss = onDismissNewChatDialog,
            onConfirm = onConfirmNewChat
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CyberOptionsMenuModal(
    uiState: KdfUiState,
    onDismiss: () -> Unit,
    onProbeNodes: () -> Unit,
    onOpenCustomUrl: () -> Unit,
    onSelectNode: (KdfEndpointNode) -> Unit,
    onToggleAutoTts: () -> Unit,
    onExportTranscript: () -> Unit,
    onNewChat: () -> Unit
) {
    val dotColor = when (uiState.healthState) {
        LinkHealthState.ONLINE -> StatusOnlineGreen
        LinkHealthState.PROBING -> StatusProbingGold
        LinkHealthState.OFFLINE -> StatusOfflineRed
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurfaceDark,
        titleContentColor = CyberGold,
        textContentColor = TextWhite,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "⚡ KDF NEXUS // OPCIONES",
                    color = CyberGold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "v1.0",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Indicador de estado de red (Toque para re-sondear, Mantener presionado para IP/VPN)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF121629))
                        .border(1.dp, CyberGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = onProbeNodes,
                            onLongClick = onOpenCustomUrl
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("network_status_indicator"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.statusBannerText,
                            color = CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Toca para sondear • Mantén presionado para IP/VPN",
                            color = TextSilver,
                            fontSize = 10.sp
                        )
                    }
                }

                // Selector de nodos de prioridad Multi-Enlace
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.nodes.forEach { node ->
                        val isSelected = uiState.activeNode?.baseUrl == node.baseUrl
                        val chipBorder = when {
                            node.isReachable -> StatusOnlineGreen
                            isSelected -> CyberGold
                            else -> CyberPurple.copy(alpha = 0.6f)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Color(0xFF231842) else Color(0xFF101324)
                                )
                                .border(1.dp, chipBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectNode(node) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${node.priority}. ${node.name}",
                                color = if (node.isReachable) StatusOnlineGreen else TextSilver,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Acciones principales que estaban en la barra superior
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOvalButton(
                        text = if (uiState.isAutoTtsEnabled) {
                            "🔊 Lectura Automática TTS: ACTIVA"
                        } else {
                            "🔇 Lectura Automática TTS: INACTIVA"
                        },
                        textColor = if (uiState.isAutoTtsEnabled) StatusOnlineGreen else CyberGold,
                        borderColor = if (uiState.isAutoTtsEnabled) StatusOnlineGreen else CyberCyan,
                        onClick = onToggleAutoTts,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("header_auto_tts_button")
                    )

                    CyberOvalButton(
                        text = "⚙ Configurar IP / Dominio VPN",
                        textColor = CyberGold,
                        borderColor = CyberGold,
                        onClick = onOpenCustomUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("config_ip_chip")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyberOvalButton(
                            text = "📤 Exportar",
                            textColor = CyberCyan,
                            borderColor = CyberCyan,
                            onClick = onExportTranscript,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("header_export_button")
                        )

                        CyberOvalButton(
                            text = "＋ Nuevo Chat",
                            textColor = CyberGold,
                            borderColor = CyberPurple,
                            onClick = onNewChat,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("header_new_chat_button")
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_options_modal_button")
            ) {
                Text("Cerrar", color = CyberCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun CyberMessageBubble(
    turn: ChatTurnItem,
    isSpeaking: Boolean,
    onSpeakToggle: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val isUser = turn.role == "user"
    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    val backgroundBrush = if (isUser) {
        Brush.linearGradient(
            colors = listOf(CyberPurpleDark, CyberPurpleMid, CyberPurple)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(CyberBotStart, CyberBotCenter, CyberBotEnd)
        )
    }

    val borderColor = if (isUser) CyberGold else CyberCyan

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .padding(
                    start = if (isUser) 40.dp else 0.dp,
                    end = if (isUser) 0.dp else 24.dp
                )
                .shadow(
                    elevation = 10.dp,
                    shape = bubbleShape,
                    ambientColor = borderColor,
                    spotColor = borderColor
                )
                .clip(bubbleShape)
                .background(
                    if (isUser) Color(0xFF28064A) else Color(0xFF051821)
                )
                .padding(bottom = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(backgroundBrush)
                    .border(1.5.dp, borderColor, bubbleShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "OPERADOR // ${turn.timestamp}" else "KDF NEXUS // ${turn.timestamp}",
                        color = if (isUser) CyberGold else CyberCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    if (!turn.nodeUsed.isNullOrBlank() && !isUser) {
                        Text(
                            text = turn.nodeUsed,
                            color = CyberGold.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (!turn.fileName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x55000000))
                            .border(1.dp, CyberGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📎 ${turn.fileName} (${turn.fileSize} B)",
                            color = CyberGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                SelectionContainer {
                    Text(
                        text = turn.text,
                        color = TextWhite,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }

                if (!isUser) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CyberMessageActionChip(
                            label = if (isSpeaking) "⏹ Parar" else "🔊 Audio",
                            textColor = if (isSpeaking) StatusOnlineGreen else CyberCyan,
                            borderColor = if (isSpeaking) StatusOnlineGreen else CyberCyan.copy(alpha = 0.7f),
                            onClick = onSpeakToggle,
                            testTag = "msg_audio_btn_${turn.id}"
                        )

                        CyberMessageActionChip(
                            label = "📋 Copiar",
                            textColor = CyberGold,
                            borderColor = CyberGold.copy(alpha = 0.7f),
                            onClick = onCopy,
                            testTag = "msg_copy_btn_${turn.id}"
                        )

                        CyberMessageActionChip(
                            label = "📤",
                            textColor = TextWhite,
                            borderColor = CyberPurple,
                            onClick = onShare,
                            testTag = "msg_share_btn_${turn.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberMessageActionChip(
    label: String,
    textColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101628))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FileAttachmentPreviewBar(
    attachedFile: AttachedFilePayload,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1D1536), Color(0xFF112233))
                )
            )
            .border(1.5.dp, CyberGold, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("file_preview_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "📎 ${attachedFile.name}",
                color = CyberGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${attachedFile.formattedSize()} • ${attachedFile.type} • Base64 listo",
                color = CyberCyan,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF2A1224))
                .border(1.dp, StatusOfflineRed, RoundedCornerShape(10.dp))
                .clickable(onClick = onRemove)
                .testTag("remove_attachment_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✖",
                color = StatusOfflineRed,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CyberBottomInputBar(
    promptText: String,
    onPromptChange: (String) -> Unit,
    isSending: Boolean,
    hasAttachment: Boolean,
    healthState: LinkHealthState,
    onOpenOptionsClick: () -> Unit,
    onAttachClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit
) {
    val statusDotColor = when (healthState) {
        LinkHealthState.ONLINE -> StatusOnlineGreen
        LinkHealthState.PROBING -> StatusProbingGold
        LinkHealthState.OFFLINE -> StatusOfflineRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberHeaderBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(CyberCyan, CyberPurple, CyberGold)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // [⚙] Botón 3D que abre las opciones de la antigua barra superior + punto de estado en vivo
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 48.dp)
                    .testTag("open_top_options_button")
            ) {
                CyberOvalButton(
                    text = "⚙",
                    textColor = CyberGold,
                    borderColor = CyberGold,
                    onClick = onOpenOptionsClick,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                        .border(1.dp, CyberDeepBlack, CircleShape)
                )
            }

            // [📎] Botón 3D Adjuntar Archivo
            CyberOvalButton(
                text = "📎",
                textColor = CyberCyan,
                borderColor = CyberCyan,
                onClick = onAttachClick,
                modifier = Modifier
                    .size(width = 48.dp, height = 48.dp)
                    .testTag("attach_file_button")
            )

            // [🎤] Botón 3D Reconocimiento de Voz
            CyberOvalButton(
                text = "🎤",
                textColor = CyberGold,
                borderColor = CyberPurple,
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(width = 48.dp, height = 48.dp)
                    .testTag("voice_input_button")
            )

            // [EditText con texto blanco]
            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("prompt_input_field"),
                placeholder = {
                    Text(
                        text = "Mensaje para KDF Nexus...",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { onSendClick() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    cursorColor = CyberGold,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CyberCyan.copy(alpha = 0.65f),
                    focusedContainerColor = Color(0xFF090A14),
                    unfocusedContainerColor = Color(0xFF090A14)
                )
            )

            // [▶ con relieve dorado]
            CyberGoldSendButton(
                isSending = isSending,
                enabled = !isSending && (promptText.isNotBlank() || hasAttachment),
                onClick = onSendClick,
                modifier = Modifier
                    .size(width = 52.dp, height = 48.dp)
                    .testTag("send_prompt_button")
            )
        }
    }
}

@Composable
private fun CyberOvalButton(
    text: String,
    textColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Color(0xFF060812))
            .clickable(onClick = onClick)
            .padding(bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF232846), Color(0xFF16192E))
                    )
                )
                .border(1.5.dp, borderColor, shape)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CyberGoldSendButton(
    isSending: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .shadow(6.dp, shape, ambientColor = CyberGold, spotColor = CyberGold)
            .clip(shape)
            .background(Color(0xFF7A5600))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = if (enabled) {
                            listOf(CyberGoldLight, CyberGold, CyberGoldDark)
                        } else {
                            listOf(Color(0xFF554A2A), Color(0xFF3A321C))
                        }
                    )
                )
                .border(1.5.dp, if (enabled) Color(0xFFFFFACD) else CyberGoldDark, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isSending) "⏳" else "▶",
                color = CyberDeepBlack,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CustomUrlConfigDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onSaveAndProbe: (String) -> Unit
) {
    var inputUrl by rememberSaveable { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurfaceDark,
        titleContentColor = CyberGold,
        textContentColor = TextWhite,
        title = {
            Text(
                text = "Configuración Multi-Enlace / VPN KDF",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Orden de sondeo automático (GET /health y POST /api/chat):\n" +
                        "1) Wi-Fi Módem: http://192.168.100.17:8888\n" +
                        "2) Loopback Local: http://127.0.0.1:8888\n" +
                        "3) Malla WireGuard: http://10.88.0.1:8888\n" +
                        "4) Hotspot Offline: http://192.168.43.1:8888\n" +
                        "5) URL personalizada en SharedPreferences:",
                    color = TextSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_url_input"),
                    placeholder = {
                        Text("http://10.88.0.5:8888", color = TextMuted)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CyberGold.copy(alpha = 0.6f),
                        cursorColor = CyberGold
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndProbe(inputUrl) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberGold,
                    contentColor = CyberDeepBlack
                ),
                modifier = Modifier.testTag("save_custom_url_button")
            ) {
                Text("Guardar y Sondear", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = CyberCyan)
            }
        }
    )
}

@Composable
private fun NewChatConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurfaceDark,
        titleContentColor = CyberGold,
        textContentColor = TextWhite,
        title = {
            Text("Nuevo Chat KDF Nexus", fontWeight = FontWeight.Bold)
        },
        text = {
            Text(
                "¿Deseas limpiar la conversación actual guardada en SharedPreferences e iniciar una nueva sesión?",
                color = TextSilver
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusOfflineRed,
                    contentColor = TextWhite
                ),
                modifier = Modifier.testTag("confirm_clear_chat_button")
            ) {
                Text("Limpiar Historial", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = CyberCyan)
            }
        }
    )
}
