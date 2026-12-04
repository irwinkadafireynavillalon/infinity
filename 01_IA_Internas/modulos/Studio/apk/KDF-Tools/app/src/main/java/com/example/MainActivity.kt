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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = KdfWhite,
                modifier = Modifier
                    .width(310.dp)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Drawer Header with KDF Studio A&O Logo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(kdfColors.headerBrush, RoundedCornerShape(16.dp))
                            .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.kdf_logo),
                            contentDescription = "KDF Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "KDF-TOOLS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "KDF-LuX & KDF-Nexus",
                                style = MaterialTheme.typography.labelSmall,
                                color = KdfSilverBright
                            )
                            Text(
                                text = "Oro • Plata • Mewtwo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    Text(
                        text = "📱 MÓDULOS POR DISPOSITIVO (6)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    KdfRepositoryData.deviceCategories.forEach { category ->
                        val selected = category.id == uiState.selectedCategory.id
                        NavigationDrawerItem(
                            label = {
                                Column {
                                    Text(
                                        text = category.name,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                    Text(
                                        text = "ID: ${category.id}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = KdfSilver
                                    )
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = categoryIcon(category.id),
                                    contentDescription = category.name
                                )
                            },
                            selected = selected,
                            onClick = {
                                viewModel.selectCategory(category)
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MewtwoPurpleDeep,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = KdfWhite,
                                unselectedIconColor = KdfSilver
                            ),
                            modifier = Modifier.testTag("drawer_category_${category.id}")
                        )
                    }

                    HorizontalDivider(color = KdfSilverDark.copy(alpha = 0.4f))

                    Text(
                        text = "🛠 HERRAMIENTAS RÁPIDAS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    KdfRepositoryData.utilityOperations.forEach { op ->
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = op.visibleName,
                                    fontSize = 13.sp
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = operationIcon(op.id),
                                    contentDescription = op.visibleName,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.selectTab(0)
                                viewModel.openOperationModal(op)
                            }
                        )
                    }

                    HorizontalDivider(color = KdfSilverDark.copy(alpha = 0.4f))

                    KdfGoldSilverButton(
                        text = "Temas de Launch KDF",
                        icon = Icons.Default.Palette,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.toggleThemeSelector(true)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    KdfSilverGoldButton(
                        text = "Red Multi-Enlace",
                        icon = Icons.Default.Router,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.toggleNetworkConfigModal(true)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    KdfSilverGoldButton(
                        text = "Generar kdf-tool.zip",
                        icon = Icons.Default.FolderZip,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.exportKdfToolZip(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "KDF-Tools",
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (uiState.isSafeModeActive) KdfGold else MewtwoPurpleDeep,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (uiState.isSafeModeActive) "MODO SEGURO" else uiState.selectedCategory.shortName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (uiState.isSafeModeActive) KdfBlack else KdfWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Abrir menú de módulos KDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleNetworkConfigModal(true) },
                            modifier = Modifier.testTag("open_network_config_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Router,
                                contentDescription = "Configurar Red Multi-Enlace",
                                tint = KdfGold
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleThemeSelector(true) },
                            modifier = Modifier.testTag("open_theme_selector_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Cambiar tema Launch KDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.shareFullConversationAndLogs(context) },
                            modifier = Modifier.testTag("export_conversation_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.IosShare,
                                contentDescription = "Exportar conversación y logs",
                                tint = KdfSilverBright
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val items = listOf(
                        Triple(0, "Mantenimiento", Icons.Default.Build),
                        Triple(1, "Dispositivos", Icons.Default.Devices),
                        Triple(2, "Scripts/ZIP", Icons.Default.Code),
                        Triple(3, "Consola/IA", Icons.Default.Terminal)
                    )
                    items.forEach { (index, label, icon) ->
                        val selected = uiState.selectedTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(index) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = KdfBlack,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = KdfSilver,
                                unselectedTextColor = KdfSilver
                            ),
                            modifier = Modifier.testTag("bottom_nav_tab_$index")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                when (uiState.selectedTab) {
                    0 -> MaintenanceDashboardTab(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectBrand = viewModel::selectBrand,
                        onSelectProcessor = viewModel::selectProcessor,
                        onTriggerOperation = viewModel::openOperationModal,
                        onInspectScript = { scriptPath ->
                            val fileName = scriptPath.substringAfterLast("/")
                            val found = KdfRepositoryData.coreScripts.find { it.fileName == fileName }
                            if (found != null) {
                                viewModel.selectScriptForViewer(found)
                            }
                            viewModel.selectTab(2)
                        },
                        onOpenThemeSelector = { viewModel.toggleThemeSelector(true) },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onToggleAutoTts = { enabled -> viewModel.toggleAutoTts(context, enabled) },
                        onCycleConnectionMode = viewModel::setConnectionMode,
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck,
                        onExportZip = { viewModel.exportKdfToolZip(context) }
                    )

                    1 -> DeviceModulesAndTelemetryTab(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onRunCategoryScript = viewModel::executeScriptModule,
                        onRefreshTelemetry = { viewModel.refreshLocalTelemetry(context) }
                    )

                    2 -> ScriptsAndYamlStudioTab(
                        uiState = uiState,
                        onSelectScript = viewModel::selectScriptForViewer,
                        onRunScript = viewModel::executeScriptModule,
                        onSelectConfigIndex = viewModel::selectConfigIndex,
                        onSaveYaml = viewModel::updateYamlConfig,
                        onExportZip = { viewModel.exportKdfToolZip(context) }
                    )

                    3 -> ConsoleAndArchitectureTab(
                        uiState = uiState,
                        voiceRecognizedDraft = voiceRecognizedDraft,
                        onConsumeVoiceDraft = { voiceRecognizedDraft = "" },
                        onExecuteCustomCommand = viewModel::executeCustomCommand,
                        onAskDiagnosticAi = { prompt -> viewModel.askKdfDiagnosticAi(context, prompt) },
                        onOpenFilePicker = { filePickerLauncher.launch("*/*") },
                        onClearAttachedFile = viewModel::clearAttachedFile,
                        onStartVoiceRecognition = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                launchSpeechRecognizerIntent()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSpeakText = onSpeakText,
                        onExportConversation = { viewModel.shareFullConversationAndLogs(context) },
                        onClearLogs = { viewModel.clearConsoleLogs(context) }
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
}
