package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.KdfRepositoryData
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.KdfViewModel
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var ttsEngine: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ttsEngine = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.language = Locale("es", "MX")
            }
        }

        setContent {
            val kdfViewModel: KdfViewModel = viewModel()
            val uiState by kdfViewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                kdfViewModel.initializePreferencesAndScan(context)
            }

            LaunchedEffect(uiState.pendingTtsText) {
                uiState.pendingTtsText?.let { textToRead ->
                    speakSpanishMx(textToRead)
                    kdfViewModel.clearPendingTts()
                }
            }

            MyApplicationTheme(kdfTheme = uiState.selectedTheme) {
                KdfToolsAppScreen(
                    viewModel = kdfViewModel,
                    onSpeakText = ::speakSpanishMx
                )
            }
        }
    }

    private fun speakSpanishMx(text: String) {
        ttsEngine?.language = Locale("es", "MX")
        ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kdf_tts_${System.currentTimeMillis()}")
    }

    override fun onDestroy() {
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdfToolsAppScreen(
    viewModel: KdfViewModel,
    onSpeakText: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val kdfColors = LocalKdfColors.current

    var voiceRecognizedDraft by remember { mutableStateOf("") }

    // Universal File Selector (*/*) encoded to Base64
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileFromUri(context, uri)
        }
    }

    // Native Speech-to-Text (es-MX) Launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                voiceRecognizedDraft = spoken
            }
        }
    }

    fun launchSpeechRecognizerIntent() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para dictar comando o consulta KDF...")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("Reconocimiento de voz no disponible en este dispositivo.")
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognizerIntent()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permiso de micrófono requerido para dictado por voz.")
            }
        }
    }

    BackHandler(enabled = uiState.selectedTab != 0) {
        viewModel.selectTab(0)
    }

    LaunchedEffect(uiState.lastToastMessage) {
        uiState.lastToastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    var showLogoPngDialog by remember { mutableStateOf(false) }
    var showAjustesGeneralesDialog by remember { mutableStateOf(false) }
    var activeAoSection by remember { mutableStateOf(AoTopSection.SERVIDOR_AO) }
    var selectedLanguage by remember { mutableStateOf("ES-MX (Español)") }
    var fontScaleEnabled by remember { mutableStateOf(false) }
    var foregroundServiceActive by remember { mutableStateOf(true) }

    val fontScaleMultiplier = if (fontScaleEnabled) 1.14f else 1.0f

    BackHandler(enabled = activeAoSection != AoTopSection.SERVIDOR_AO) {
        activeAoSection = AoTopSection.SERVIDOR_AO
    }

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                KdfSuperLuxAoHeader(
                    activeSection = activeAoSection,
                    onSelectSection = { section ->
                        activeAoSection = section
                    },
                    onOpenSettings = { showAjustesGeneralesDialog = true },
                    onOpenLogoModal = { showLogoPngDialog = true }
                )
            },
            bottomBar = {
                KdfAoBottomPromptBar(
                    uiState = uiState,
                    voiceRecognizedDraft = voiceRecognizedDraft,
                    onConsumeVoiceDraft = { voiceRecognizedDraft = "" },
                    onAskOrchestratorAi = { prompt ->
                        viewModel.askKdfDiagnosticAi(context, prompt)
                        activeAoSection = AoTopSection.SERVIDOR_AO
                    },
                    onOpenFilePicker = { filePickerLauncher.launch("*/*") },
                    onClearAttachedFile = viewModel::clearAttachedFile,
                    onStartLiveVoiceCall = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            launchSpeechRecognizerIntent()
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSpeakLastResponse = onSpeakText
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                // Navegación exclusiva por los 3 botones superiores:
                // 1) [STUDIO] -> Funciones completas de KDF-Studio (IDE, Proyectos, Scripts .sh, YAML, ZIP y Configuración General)
                // 2) [SERVIDOR AO] -> Sistema Operativo Super LuX AO (Chatbot Operativo AO + Consola Servidor AO & Modelos :4250)
                // 3) [TOOLS] -> Funciones completas de KDF-Tools (Tacómetro HUD, Matriz 6 Categorías, 5 Módulos Universales, Lab USB Func 3 y Servidor Func 1-5)
                when (activeAoSection) {
                    AoTopSection.STUDIO -> KdfStudioCompleteScreen(
                        uiState = uiState,
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onOpenThemeModal = { viewModel.toggleThemeSelector(true) },
                        onOpenNetworkModal = { viewModel.toggleNetworkConfigModal(true) },
                        onOpenSettingsModal = { showAjustesGeneralesDialog = true },
                        onSelectLocalAiModel = { modelId -> viewModel.setActiveLocalAiModel(context, modelId) },
                        onSelectScript = viewModel::selectScriptForViewer,
                        onRunScript = viewModel::executeScriptModule,
                        onSelectConfigIndex = viewModel::selectConfigIndex,
                        onExportZip = { viewModel.exportKdfToolZip(context) },
                        onImportZipFile = { filePickerLauncher.launch("*/*") },
                        onExecuteCustomCommand = viewModel::executeCustomCommand,
                        onSyncFunc4Accounts = viewModel::syncFunc4Accounts,
                        onVerifyFunc5AndDns = viewModel::verifyFunc5AndAdGuardDns,
                        onGenerateFolio = viewModel::generateFunc1UsbDiagnostic,
                        onConfirmPayment = viewModel::confirmFunc1Payment,
                        onAskOrchestratorAi = { prompt -> viewModel.askKdfDiagnosticAi(context, prompt) },
                        onCompileApkTermux = { fileName -> viewModel.compileApkInTermux(context, fileName) },
                        onExecuteCloudShell = viewModel::executeCloudShellCommand,
                        onFetchObservabilityMetrics = viewModel::fetchObservabilityMetrics,
                        onSearchRagVectorDb = viewModel::searchRagVectorDb
                    )

                    AoTopSection.SERVIDOR_AO -> KdfServidorAoMainScreen(
                        uiState = uiState,
                        fontScaleMultiplier = fontScaleMultiplier,
                        voiceRecognizedDraft = voiceRecognizedDraft,
                        onConsumeVoiceDraft = { voiceRecognizedDraft = "" },
                        onAskOrchestratorAi = { prompt -> viewModel.askKdfDiagnosticAi(context, prompt) },
                        onOpenFilePicker = { filePickerLauncher.launch("*/*") },
                        onClearAttachedFile = viewModel::clearAttachedFile,
                        onStartLiveVoiceCall = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSpeakLastResponse = onSpeakText,
                        onSelectLocalAiModel = { modelId -> viewModel.setActiveLocalAiModel(context, modelId) },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onAutoScanNetwork = { viewModel.autoDetectMultiLinkEndpoint(context) },
                        onSelectAncAgent = viewModel::selectAncAgent,
                        onTriggerRelayEvent = viewModel::triggerAncRelayEvent,
                        onFetchRelayBitacora = viewModel::fetchRelayBitacora,
                        onCloseBitacoraPanel = { viewModel.toggleRelayBitacoraPanel(false) }
                    )

                    AoTopSection.TOOLS -> KdfToolsSteampunkScreen(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectBrand = viewModel::selectBrand,
                        onSelectProcessor = viewModel::selectProcessor,
                        onRunCategoryScript = viewModel::executeScriptModule,
                        onRunReloadRunSh = {
                            val runSh = KdfRepositoryData.coreScripts.firstOrNull { it.fileName == "run.sh" }
                            if (runSh != null) {
                                viewModel.executeScriptModule(runSh)
                            }
                            viewModel.refreshLocalTelemetry(context)
                        },
                        onOpenLogoPreview = { showLogoPngDialog = true },
                        onTriggerOperation = viewModel::openOperationModal,
                        onInspectScript = { scriptPath ->
                            val fileName = scriptPath.substringAfterLast("/")
                            val found = KdfRepositoryData.coreScripts.find { it.fileName == fileName }
                            if (found != null) {
                                viewModel.selectScriptForViewer(found)
                            }
                            activeAoSection = AoTopSection.STUDIO
                        },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck,
                        onExportZip = { viewModel.exportKdfToolZip(context) },
                        onSelectFunc3Platform = viewModel::selectFunc3Platform,
                        onSelectFunc3Operation = viewModel::selectFunc3Operation,
                        onUpdateFunc3Command = viewModel::updateCustomFunc3Command,
                        onExecuteFunc3 = viewModel::executeFunc3UsbRepair,
                        onFetchCatalog = viewModel::fetchFunc1Catalog,
                        onGenerateFolio = viewModel::generateFunc1UsbDiagnostic,
                        onConfirmPayment = viewModel::confirmFunc1Payment,
                        onRunFunc2AiService = viewModel::executeFunc2AiService,
                        onSyncFunc4Accounts = viewModel::syncFunc4Accounts,
                        onVerifyFunc5AndDns = viewModel::verifyFunc5AndAdGuardDns,
                        onQuickLabAction = viewModel::executeQuickLabAction
                    )
                }

                if (showAjustesGeneralesDialog) {
                    KdfAjustesGeneralesDialog(
                        uiState = uiState,
                        selectedLanguage = selectedLanguage,
                        onSelectLanguage = { selectedLanguage = it },
                        fontScaleEnabled = fontScaleEnabled,
                        onToggleFontScale = { fontScaleEnabled = it },
                        foregroundServiceActive = foregroundServiceActive,
                        onToggleForegroundService = { foregroundServiceActive = it },
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onSyncGoogleDrive = {
                            viewModel.syncFunc4Accounts("Google Drive Backup & Config Sync (KDF Studio-Tools Super LuX AO)")
                        },
                        onVerifySystemPermissions = viewModel::runPermissionsPreFlightCheck,
                        onDismiss = { showAjustesGeneralesDialog = false }
                    )
                }

                if (showLogoPngDialog) {
                    KdfLogoPngPreviewDialog(
                        onDismiss = { showLogoPngDialog = false }
                    )
                }

                if (uiState.showThemeSelectorModal) {
                    KdfThemeSelectorDialog(
                        currentTheme = uiState.selectedTheme,
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onDismiss = { viewModel.toggleThemeSelector(false) }
                    )
                }

                if (uiState.showNetworkConfigModal) {
                    KdfNetworkConfigDialog(
                        activeUrl = uiState.activeNetworkUrl,
                        customUrl = uiState.customEndpointUrl,
                        isScanning = uiState.isScanningNetwork,
                        onSelectEndpoint = { url, label, custom ->
                            viewModel.selectNetworkEndpoint(context, url, label, custom)
                        },
                        onAutoScan = { viewModel.autoDetectMultiLinkEndpoint(context) },
                        onDismiss = { viewModel.toggleNetworkConfigModal(false) }
                    )
                }

                uiState.activeModalOperation?.let { modalOp ->
                    OperationActionModal(
                        operation = modalOp,
                        detectedPackages = uiState.detectedPackages,
                        telemetry = uiState.deviceTelemetry,
                        onDismiss = viewModel::dismissOperationModal,
                        onExecuteAppBlocker = viewModel::executeAppBlocker,
                        onExecuteMemCleaner = { wipe, dalvik ->
                            viewModel.executeMemoryCleaner(context, wipe, dalvik)
                        },
                        onExecuteBootloaderUnlock = viewModel::executeBootloaderUnlock,
                        onExecuteEdlFlasher = viewModel::executeEdlFlasher
                    )
                }
            }
        }
    }
