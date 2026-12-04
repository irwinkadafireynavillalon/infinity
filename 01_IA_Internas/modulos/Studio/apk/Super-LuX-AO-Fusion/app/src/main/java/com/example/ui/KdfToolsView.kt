package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.KdfRepositoryData
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.KdfViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdfToolsView(
    viewModel: KdfViewModel = viewModel(),
    onSpeakText: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val kdfColors = LocalKdfColors.current

    LaunchedEffect(Unit) {
        viewModel.initializePreferencesAndScan(context)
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
                                text = "KDF-LuX & Hardware Lab",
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
        var showLogoPngDialog by remember { mutableStateOf(false) }
        var scriptsAndIaSubTab by remember { mutableIntStateOf(0) }

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                KdfMewtwoNoirTopBar(
                    uiState = uiState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenChatIa = {
                        scriptsAndIaSubTab = 0
                        viewModel.selectTab(5)
                    },
                    onToggleMewtwoTheme = {
                        val nextTheme = when (uiState.selectedTheme) {
                            KdfLaunchTheme.MEWTWO_LUX -> KdfLaunchTheme.ORO_PLATA
                            KdfLaunchTheme.ORO_PLATA -> KdfLaunchTheme.PLATA_ORO
                            KdfLaunchTheme.PLATA_ORO -> KdfLaunchTheme.ROYAL_CROWN
                            KdfLaunchTheme.ROYAL_CROWN -> KdfLaunchTheme.MEWTWO_LUX
                        }
                        viewModel.selectTheme(context, nextTheme)
                    },
                    onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) }
                )
            },
            bottomBar = {
                KdfSixTabBottomBar(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = viewModel::selectTab
                )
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
                            scriptsAndIaSubTab = 1
                            viewModel.selectTab(5)
                        },
                        onOpenThemeSelector = { viewModel.toggleThemeSelector(true) },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onToggleAutoTts = { enabled -> viewModel.toggleAutoTts(context, enabled) },
                        onCycleConnectionMode = viewModel::setConnectionMode,
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck,
                        onExportZip = { viewModel.exportKdfToolZip(context) },
                        onSelectFunc3Platform = viewModel::selectFunc3Platform,
                        onSelectFunc3Operation = viewModel::selectFunc3Operation,
                        onUpdateFunc3Command = viewModel::updateCustomFunc3Command,
                        onExecuteFunc3 = viewModel::executeFunc3UsbRepair
                    )

                    1 -> DeviceModulesAndTelemetryTab(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onRunCategoryScript = viewModel::executeScriptModule,
                        onRefreshTelemetry = { viewModel.refreshLocalTelemetry(context) },
                        onFetchCatalog = viewModel::fetchFunc1Catalog,
                        onGenerateFolio = viewModel::generateFunc1UsbDiagnostic,
                        onConfirmPayment = viewModel::confirmFunc1Payment,
                        onRunFunc2AiService = viewModel::executeFunc2AiService,
                        onSyncFunc4Accounts = viewModel::syncFunc4Accounts,
                        onVerifyFunc5AndDns = viewModel::verifyFunc5AndAdGuardDns
                    )

                    2 -> KdfHerramientasTab(
                        uiState = uiState,
                        onTriggerOperation = viewModel::openOperationModal,
                        onInspectScript = { scriptPath ->
                            val fileName = scriptPath.substringAfterLast("/")
                            val found = KdfRepositoryData.coreScripts.find { it.fileName == fileName }
                            if (found != null) {
                                viewModel.selectScriptForViewer(found)
                            }
                            scriptsAndIaSubTab = 1
                            viewModel.selectTab(5)
                        },
                        onSelectFunc3Platform = viewModel::selectFunc3Platform,
                        onSelectFunc3Operation = viewModel::selectFunc3Operation,
                        onUpdateFunc3Command = viewModel::updateCustomFunc3Command,
                        onExecuteFunc3 = viewModel::executeFunc3UsbRepair,
                        onVerifyPermissions = viewModel::runPermissionsPreFlightCheck,
                        onExportZip = { viewModel.exportKdfToolZip(context) }
                    )

                    3 -> KdfVisualAndGpuTab(
                        uiState = uiState,
                        onOpenLogoPreview = { showLogoPngDialog = true },
                        onOpenNetworkConfig = { viewModel.toggleNetworkConfigModal(true) },
                        onSelectLocalAiModel = { modelId -> viewModel.setActiveLocalAiModel(context, modelId) },
                        onVerifyFunc5AndDns = viewModel::verifyFunc5AndAdGuardDns
                    )

                    4 -> KdfFondoThemesTab(
                        uiState = uiState,
                        onSelectTheme = { theme -> viewModel.selectTheme(context, theme) },
                        onToggleAutoTts = { enabled -> viewModel.toggleAutoTts(context, enabled) },
                        onOpenLogoPreview = { showLogoPngDialog = true }
                    )

                    5 -> Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KdfGoldSilverButton(
                                text = "Chat IA & Consola",
                                icon = Icons.Default.Chat,
                                onClick = { scriptsAndIaSubTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            KdfSilverGoldButton(
                                text = "Scripts & YAML",
                                icon = Icons.Default.Description,
                                onClick = { scriptsAndIaSubTab = 1 },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (scriptsAndIaSubTab == 0) {
                            KdfChatIaAndConsoleTab(
                                uiState = uiState,
                                onSendPrompt = { prompt, attached ->
                                    viewModel.sendAiDiagnosticPrompt(prompt, attached)
                                },
                                onClearLogs = viewModel::clearConsoleLogs,
                                onAttachFile = { uri -> viewModel.attachFileFromUri(context, uri) },
                                onRemoveAttachment = viewModel::clearAttachedFile,
                                onSpeak = onSpeakText
                            )
                        } else {
                            ScriptsAndYamlStudioTab(
                                uiState = uiState,
                                onSelectScript = viewModel::selectScriptForViewer,
                                onRunScript = viewModel::executeScriptModule,
                                onSelectConfigIndex = viewModel::selectConfigIndex,
                                onSaveYaml = viewModel::updateYamlConfig,
                                onExportZip = { viewModel.exportKdfToolZip(context) }
                            )
                        }
                    }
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
}
