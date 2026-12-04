package com.example

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.hardware.ComputeAccelerationManager
import com.example.hardware.ComputeMode
import com.example.ui.screens.AiSettingsDialog
import com.example.ui.screens.ApkShareDialog
import com.example.ui.screens.AppSettingsDialog
import com.example.ui.screens.ChatHistoryAndSandboxDialog
import com.example.ui.screens.DeviceShieldScreen
import com.example.ui.screens.FloatingAssistantButtonOverlay
import com.example.ui.screens.HardwareAcceleratorDialog
import com.example.ui.screens.InternalAiDialog
import com.example.ui.screens.LanguageSelectorDialog
import com.example.ui.screens.LiveConversationScreen
import com.example.ui.screens.LiveSessionDialog
import com.example.ui.screens.OnboardingFlowContainer
import com.example.ui.screens.OnboardingPrefsManager
import com.example.ui.screens.OrchestratorScreen
import com.example.ui.screens.RiskScannerDialog
import com.example.ui.screens.ThemeStudioDialog
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import com.example.ui.theme.AlphaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ShieldGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiThemeController
import java.io.File

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    UiThemeController.loadFromPreferences(this)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        LinguaGuardianApp()
      }
    }
  }
}

enum class AppDestination(
  val route: String,
  val title: String,
  val icon: ImageVector
) {
  LIVE_VOICE("live_voice", "Voz & Chat", Icons.Default.GraphicEq),
  DEVICE_SHIELD("device_shield", "Auto-IA & Escudo", Icons.Default.Shield),
  ORCHESTRATOR("orchestrator", "IA Orquestador", Icons.Default.Hub)
}

@Composable
fun LinguaGuardianApp(viewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  var isOnboardingComplete by rememberSaveable { mutableStateOf(OnboardingPrefsManager.isCompleted(context)) }

  if (!isOnboardingComplete) {
    OnboardingFlowContainer(
      onFinishOnboarding = {
        OnboardingPrefsManager.setCompleted(context, true)
        isOnboardingComplete = true
      }
    )
    return
  }

  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LIVE_VOICE) }
  var showThemeStudioDialog by rememberSaveable { mutableStateOf(false) }
  var showApkShareDialog by rememberSaveable { mutableStateOf(false) }
  var showRiskScannerDialog by rememberSaveable { mutableStateOf(false) }
  var showHardwareAcceleratorDialog by rememberSaveable { mutableStateOf(false) }
  var showAppSettingsDialog by rememberSaveable { mutableStateOf(false) }
  var showInternalAiDialog by rememberSaveable { mutableStateOf(false) }
  var showAiSettingsDialog by rememberSaveable { mutableStateOf(false) }
  var showLanguageSelectorDialog by rememberSaveable { mutableStateOf(false) }
  var showChatHistoryDialog by rememberSaveable { mutableStateOf(false) }
  var showLiveSessionDialog by rememberSaveable { mutableStateOf(false) }

  val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
  val selectedScenario by viewModel.selectedScenario.collectAsStateWithLifecycle()
  val messages by viewModel.messages.collectAsStateWithLifecycle()
  val customRules by viewModel.customRules.collectAsStateWithLifecycle()
  val evolutionLogs by viewModel.evolutionLogs.collectAsStateWithLifecycle()
  val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

  val fastLookupResult by viewModel.fastLookupResult.collectAsStateWithLifecycle()
  val isAnalyzingImage by viewModel.isAnalyzingImage.collectAsStateWithLifecycle()
  val imageAnalysisResult by viewModel.imageAnalysisResult.collectAsStateWithLifecycle()
  val isAnalyzingThreat by viewModel.isAnalyzingThreat.collectAsStateWithLifecycle()
  val threatAnalysisResult by viewModel.threatAnalysisResult.collectAsStateWithLifecycle()
  val isAuditingRules by viewModel.isAuditingRules.collectAsStateWithLifecycle()
  val rulesAuditResult by viewModel.rulesAuditResult.collectAsStateWithLifecycle()

  val generatedImage by viewModel.generatedImageBitmap.collectAsStateWithLifecycle()
  val isGeneratingImage by viewModel.isGeneratingImage.collectAsStateWithLifecycle()
  val imageError by viewModel.imageGenerationError.collectAsStateWithLifecycle()
  val orchestratorResult by viewModel.orchestratorResult.collectAsStateWithLifecycle()
  val isOrchestrating by viewModel.isOrchestrating.collectAsStateWithLifecycle()
  val orchestratorLogs by viewModel.orchestratorLogs.collectAsStateWithLifecycle()

  val autonomousState by viewModel.autonomousEngine.state.collectAsStateWithLifecycle()

  if (currentDestination != AppDestination.LIVE_VOICE) {
    BackHandler {
      currentDestination = AppDestination.LIVE_VOICE
    }
  }

  // Submenu Dialogs
  AppSettingsDialog(
    isOpen = showAppSettingsDialog,
    onDismiss = { showAppSettingsDialog = false }
  )

  InternalAiDialog(
    isOpen = showInternalAiDialog,
    onDismiss = { showInternalAiDialog = false }
  )

  AiSettingsDialog(
    isOpen = showAiSettingsDialog,
    ttsManager = viewModel.ttsManager,
    selectedLanguage = selectedLanguage,
    onDismiss = { showAiSettingsDialog = false }
  )

  LanguageSelectorDialog(
    isOpen = showLanguageSelectorDialog,
    currentLanguage = selectedLanguage,
    onDismiss = { showLanguageSelectorDialog = false },
    onSelectLanguage = { viewModel.selectLanguage(it) }
  )

  ChatHistoryAndSandboxDialog(
    isOpen = showChatHistoryDialog,
    messages = messages,
    onDismiss = { showChatHistoryDialog = false },
    onClearHistory = { viewModel.clearChat() },
    onNewChat = { viewModel.clearChat() }
  )

  LiveSessionDialog(
    isOpen = showLiveSessionDialog,
    selectedLanguage = selectedLanguage,
    ttsManager = viewModel.ttsManager,
    speechHelper = viewModel.speechHelper,
    onDismiss = { showLiveSessionDialog = false }
  )

  ThemeStudioDialog(
    isOpen = showThemeStudioDialog,
    onDismiss = { showThemeStudioDialog = false }
  )

  ApkShareDialog(
    isOpen = showApkShareDialog,
    onDismiss = { showApkShareDialog = false }
  )

  RiskScannerDialog(
    isOpen = showRiskScannerDialog,
    isLoading = isAnalyzingThreat,
    analysisResult = threatAnalysisResult,
    onDismiss = { showRiskScannerDialog = false },
    onAnalyze = { desc -> viewModel.analyzeThreat(desc) }
  )

  HardwareAcceleratorDialog(
    isOpen = showHardwareAcceleratorDialog,
    onDismiss = { showHardwareAcceleratorDialog = false }
  )

  val customBgPath = UiThemeController.customBackgroundUri
  val customBitmap = remember(customBgPath) {
    customBgPath?.let { path ->
      val file = File(path)
      if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(DeepBackground)) {
    if (customBitmap != null) {
      Image(
        bitmap = customBitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(UiThemeController.backgroundClarity)
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.img_alpha_omega_bg_1791765871635),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(UiThemeController.backgroundClarity)
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color.Black.copy(alpha = (1f - UiThemeController.backgroundClarity) * 0.45f),
              Color.Black.copy(alpha = (1f - UiThemeController.backgroundClarity) * 0.22f),
              Color.Black.copy(alpha = (1f - UiThemeController.backgroundClarity) * 0.50f)
            )
          )
        )
    )

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .consumeWindowInsets(innerPadding)
      ) {
        // TOP HEADER WITH APP ICON, SHIELD SHORTCUT, AND EXPANDED TOOLS MENU
        TopHeaderAndNavigationBar(
          currentLanguage = selectedLanguage,
          versionName = autonomousState.currentVersionName,
          currentDestination = currentDestination,
          onSelectDestination = { currentDestination = it },
          onOpenThemeStudio = { showThemeStudioDialog = true },
          onOpenApkShare = { showApkShareDialog = true },
          onOpenRiskScanner = { showRiskScannerDialog = true },
          onOpenHardwareAccelerator = { showHardwareAcceleratorDialog = true },
          onOpenAppSettings = { showAppSettingsDialog = true },
          onOpenInternalAi = { showInternalAiDialog = true },
          onOpenAiSettings = { showAiSettingsDialog = true },
          onOpenLanguageSelector = { showLanguageSelectorDialog = true },
          onOpenHistory = { showChatHistoryDialog = true },
          onOpenLiveSession = { showLiveSessionDialog = true },
          currentAiEngine = viewModel.selectedAiEngine.collectAsStateWithLifecycle().value,
          onSetAiEngine = { viewModel.setSelectedAiEngine(it) }
        )

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
          when (currentDestination) {
            AppDestination.LIVE_VOICE -> {
              LiveConversationScreen(
                messages = messages,
                selectedLanguage = selectedLanguage,
                selectedScenario = selectedScenario,
                isLoading = isLoading,
                ttsManager = viewModel.ttsManager,
                speechHelper = viewModel.speechHelper,
                fastLookupResult = fastLookupResult,
                onSendMessage = { viewModel.sendMessage(it) },
                onLanguageChange = { viewModel.selectLanguage(it) },
                onScenarioChange = { viewModel.selectScenario(it) },
                onFastLookup = { viewModel.runFastLookup(it) },
                onClearChat = { viewModel.clearChat() },
                onCaptureImageToChat = { bmp, prompt ->
                  viewModel.analyzeCapturedImage(bmp, prompt, sendToChat = true)
                },
                onSendAttachedFile = { payload, prompt ->
                  viewModel.sendAttachedFile(payload, prompt)
                },
                onGenerateImagePrompt = { prompt ->
                  viewModel.generateImage(prompt)
                },
                onCreateVideoStoryboard = { prompt ->
                  viewModel.createVideoStoryboard(prompt)
                },
                onCreateNewFile = { name, desc ->
                  viewModel.createNewFileFromPrompt(name, desc)
                },
                onOpenLiveSession = { showLiveSessionDialog = true },
                onOpenInternalAi = { showInternalAiDialog = true },
                onOpenHistory = { showChatHistoryDialog = true },
                onNewChat = { viewModel.clearChat() }
              )
            }

            AppDestination.DEVICE_SHIELD -> {
              DeviceShieldScreen(
                deviceShieldManager = viewModel.deviceShieldManager,
                autonomousEngine = viewModel.autonomousEngine,
                evolutionLogs = evolutionLogs,
                selectedLanguage = selectedLanguage,
                isAnalyzingImage = isAnalyzingImage,
                imageAnalysisResult = imageAnalysisResult,
                onAnalyzeImage = { bmp, prompt, sendToChat ->
                  viewModel.analyzeCapturedImage(bmp, prompt, sendToChat)
                },
                onRunAutoHeal = { viewModel.runAutoHeal() },
                onRunAutoImprove = { viewModel.runAutoImprove() },
                onRunAutoUpdateVersion = { viewModel.runAutoUpdateVersion() },
                onRunFullAutonomousCycle = { viewModel.runFullAutonomousEvolution() },
                onClearEvolutionLogs = { viewModel.clearEvolutionLogs() },
                onSaveCheckpoint = { title, summary ->
                  viewModel.saveCheckpoint(title, summary)
                },
                onSpeak = { text ->
                  viewModel.ttsManager.speak(text, selectedLanguage)
                },
                onOpenThemeStudio = { showThemeStudioDialog = true }
              )
            }

            AppDestination.ORCHESTRATOR -> {
              OrchestratorScreen(
                selectedLanguage = selectedLanguage,
                generatedImage = generatedImage,
                isGeneratingImage = isGeneratingImage,
                imageError = imageError,
                orchestratorResult = orchestratorResult,
                isOrchestrating = isOrchestrating,
                orchestratorLogs = orchestratorLogs,
                ttsManager = viewModel.ttsManager,
                onGenerateImage = { prompt, ratio -> viewModel.generateImage(prompt, ratio) },
                onClearGeneratedImage = { viewModel.clearGeneratedImage() },
                onRunOrchestration = { goal -> viewModel.runOrchestration(goal) },
                onClearOrchestratorLogs = { viewModel.clearOrchestratorLogs() },
                onSendImageToChat = { bmp, prompt ->
                  viewModel.analyzeCapturedImage(bmp, prompt, sendToChat = true)
                  currentDestination = AppDestination.LIVE_VOICE
                }
              )
            }
          }

          // Floating Assistant Button with edge docking and mini-chatbot
          FloatingAssistantButtonOverlay(
            ttsManager = viewModel.ttsManager,
            selectedLanguage = selectedLanguage,
            onSendMessage = { viewModel.sendMessage(it) }
          )
        }
      }
    }
  }
}

@Composable
fun TopHeaderAndNavigationBar(
  currentLanguage: String,
  versionName: String,
  currentDestination: AppDestination,
  onSelectDestination: (AppDestination) -> Unit,
  onOpenThemeStudio: () -> Unit,
  onOpenApkShare: () -> Unit,
  onOpenRiskScanner: () -> Unit,
  onOpenHardwareAccelerator: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onOpenInternalAi: () -> Unit,
  onOpenAiSettings: () -> Unit,
  onOpenLanguageSelector: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenLiveSession: () -> Unit,
  currentAiEngine: String,
  onSetAiEngine: (String) -> Unit
) {
  val hardwareTelemetry by ComputeAccelerationManager.telemetry.collectAsStateWithLifecycle()
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(DarkSurface)
      .border(width = 0.8.dp, color = AlphaGold.copy(alpha = 0.55f))
      .padding(horizontal = 8.dp, vertical = 6.dp)
  ) {
    // Header Row: App Icon + Hyper Lux Title + Small Shield Shortcut + CPU/GPU Chip + Menu Button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        // Custom App Launcher Icon in Top Bar
        Image(
          painter = painterResource(id = R.drawable.img_alpha_omega_bg_1791765871635),
          contentDescription = "Icono de la aplicación Hyper Lux",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(1.5.dp, AlphaGold, CircleShape)
            .testTag("app_header_icon")
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "KDF-LuX",
              color = TextPrimary,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
              modifier = Modifier
                .background(AlphaGold.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                .border(0.6.dp, AlphaGold, RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
              Text(
                text = "v$versionName",
                color = AlphaGold,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }
          }
          Text(
            text = "KDF-LuX • Asistente & Orquestador",
            color = CyberCyan,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Action Shortcuts & Menu
      Row(verticalAlignment = Alignment.CenterVertically) {
        // Shortcut: Live Button (Moved to top)
        IconButton(
          onClick = onOpenLiveSession,
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(DarkSurfaceElevated)
            .border(0.8.dp, ShieldGreen, CircleShape)
            .testTag("live_shortcut_button")
        ) {
          Icon(
            imageVector = Icons.Default.GraphicEq,
            contentDescription = "Live / En Vivo",
            tint = ShieldGreen,
            modifier = Modifier.size(15.dp)
          )
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Custom App Launcher Icon
        Image(
          painter = painterResource(id = R.drawable.img_alpha_omega_bg_1791765871635),
          contentDescription = "Icono KDF-LuX",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(1.5.dp, AlphaGold, CircleShape)
            .testTag("app_header_icon")
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "KDF-LuX",
              color = TextPrimary,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
              modifier = Modifier
                .background(AlphaGold.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                .border(0.6.dp, AlphaGold, RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
              Text(
                text = "v$versionName",
                color = AlphaGold,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }
          }
          Text(
            text = "KDF-LuX • IA Híbrida",
            color = CyberCyan,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Action Shortcuts & Menu
      Row(verticalAlignment = Alignment.CenterVertically) {
        // Main Overflow Menu Button
        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
              .size(30.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(DarkSurfaceElevated)
              .border(0.9.dp, AlphaGold.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
              .testTag("header_overflow_menu_button")
          ) {
            Icon(
              imageVector = Icons.Default.MoreVert,
              contentDescription = "Menú KDF-LuX",
              tint = AlphaGold,
              modifier = Modifier.size(17.dp)
            )
          }

          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier
              .background(DarkSurfaceElevated)
              .border(1.dp, AlphaGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
              .widthIn(min = 260.dp)
              .testTag("top_dropdown_menu")
          ) {
            // Dropdown Header
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
              Text(
                text = "HERRAMIENTAS & SISTEMA",
                color = AlphaGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
              )
            }
            HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.8.dp)

            // 1. Historia y Nuevo Chat
            DropdownMenuItem(
              text = {
                Column {
                  Text("Historia y Nuevo Chat", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              },
              leadingIcon = {
                Icon(Icons.Default.History, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenHistory()
              }
            )

            // 2. IA Orquestador
            DropdownMenuItem(
              text = {
                Column {
                  Text("IA Orquestador", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  Text("Generador de arte y agentes inteligentes", color = AlphaGold, fontSize = 9.sp)
                }
              },
              leadingIcon = {
                Icon(Icons.Default.Hub, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onSelectDestination(AppDestination.ORCHESTRATOR)
              }
            )

            // 3. Ajustes de la Aplicación
            DropdownMenuItem(
              text = {
                Column {
                  Text("Ajustes de la Aplicación", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              },
              leadingIcon = {
                Icon(Icons.Default.Settings, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenAppSettings()
              }
            )

            // 4. Ajustes de IA
            DropdownMenuItem(
              text = {
                Column {
                  Text("Ajustes de IA", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              },
              leadingIcon = {
                Icon(Icons.Default.Tune, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenAiSettings()
              }
            )
            
            // 5. Escudo y Seguridad
            DropdownMenuItem(
              text = {
                Text("Escudo de Seguridad", color = ShieldGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
              },
              leadingIcon = {
                Icon(Icons.Default.Shield, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onSelectDestination(AppDestination.DEVICE_SHIELD)
              }
            )

            // 6. Aceleración CPU / GPU
            DropdownMenuItem(
              text = {
                Column {
                  Text("Aceleración CPU / GPU", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              },
              leadingIcon = {
                Icon(Icons.Default.Memory, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenHardwareAccelerator()
              }
            )
            
            // 7. Estudio de Temas & Fondo
            DropdownMenuItem(
              text = {
                Text("Estudio de Temas & Fondo", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
              },
              leadingIcon = {
                Icon(Icons.Default.Palette, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenThemeStudio()
              }
            )

            // 8. Escáner de Seguridad & Dispositivo
            DropdownMenuItem(
              text = {
                Text("Escáner de Riesgos", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
              },
              leadingIcon = {
                Icon(Icons.Default.Security, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenRiskScanner()
              }
            )

            // 9. Compartir APK
            DropdownMenuItem(
              text = {
                Text("Compartir APK del Sistema", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
              },
              leadingIcon = {
                Icon(Icons.Default.Share, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
              },
              onClick = {
                menuExpanded = false
                onOpenApkShare()
              }
            )
          }
        }
      }
    }
  }
}
