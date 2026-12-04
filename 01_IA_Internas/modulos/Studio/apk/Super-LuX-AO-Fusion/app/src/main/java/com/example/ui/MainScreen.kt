package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.widget.Toast
import com.example.engine.KdfAgentHubEngine
import com.example.engine.KdfNotificationHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "chat_ia"

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showThemeStudioDialog by remember { mutableStateOf(false) }
    var showNetworkGuideDialog by remember { mutableStateOf(false) }
    val isPremium = UiThemeController.isPremium

    BackHandler(enabled = currentRoute != "chat_ia") {
        navController.navigate("chat_ia") {
            popUpTo("chat_ia") { inclusive = false }
            launchSingleTop = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                navController = navController,
                currentRoute = currentRoute,
                onClose = { scope.launch { drawerState.close() } },
                onOpenSettings = { showSettingsDialog = true },
                onOpenThemeStudio = { showThemeStudioDialog = true },
                onOpenNetworkGuide = { showNetworkGuideDialog = true }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Imagen de fondo global fija y su transparente fijo (NO cambian de color al cambiar de tema)
            KdfThemedAppBackground()

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    Column {
                        // ==============================================================
                        // 🌟 BARRA SUPERIOR CON EXACTAMENTE 3 BOTONES:
                        // Studio (Izquierda) | ⚡ Super LuX AO (En medio) | Tools (Derecha)
                        // ==============================================================
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .statusBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isStudioActive = currentRoute != "chat_ia" && currentRoute != "tools_lab"
                            val isSuperLuxActive = currentRoute == "chat_ia"
                            val isToolsActive = currentRoute == "tools_lab"

                            // 1. Botón Studio (Abre interfaz KDF-Studio con todas sus funciones)
                            Surface(
                                onClick = {
                                    navController.navigate("gemini_gema") { launchSingleTop = true }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isStudioActive) MetallicGold.copy(alpha = 0.22f) else SurfaceCardElevated,
                                border = BorderStroke(if (isStudioActive) 1.5.dp else 0.8.dp, if (isStudioActive) MetallicGold else DualMetallicBorderBrush),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Studio",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (isStudioActive) MetallicGold else SilverPlata,
                                            fontWeight = if (isStudioActive) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    )
                                }
                            }

                            // 2. Botón ⚡ Super LuX AO (En medio - Chatbot Principal y Configuración Servidor/Orquestador)
                            Surface(
                                onClick = {
                                    navController.navigate("chat_ia") { launchSingleTop = true }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSuperLuxActive) CyberCyan.copy(alpha = 0.25f) else SurfaceCardElevated,
                                border = BorderStroke(if (isSuperLuxActive) 1.8.dp else 1.dp, if (isSuperLuxActive) CyberCyan else DualMetallicBorderBrush),
                                modifier = Modifier.weight(1.35f).height(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "⚡ Super LuX AO",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (isSuperLuxActive) CyberCyan else MetallicGold,
                                            fontWeight = if (isSuperLuxActive) FontWeight.Black else FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            // 3. Botón Tools (Abre interfaz KDF-Tools completa)
                            Surface(
                                onClick = {
                                    navController.navigate("tools_lab") { launchSingleTop = true }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isToolsActive) NeonGreen.copy(alpha = 0.22f) else SurfaceCardElevated,
                                border = BorderStroke(if (isToolsActive) 1.5.dp else 0.8.dp, if (isToolsActive) NeonGreen else DualMetallicBorderBrush),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Tools",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (isToolsActive) NeonGreen else SilverPlata,
                                            fontWeight = if (isToolsActive) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // TopAppBar contextual que respeta al 100% la interfaz
                        if (currentRoute != "tools_lab") {
                            TopAppBar(
                                title = {
                                    val title = when (currentRoute) {
                                        "chat_ia" -> "⚡ Super LuX AO · Chatbot & Orquestador (:8888/:4250)"
                                        "google_auth_link" -> "Vincular con Google (:8888)"
                                        "gemini_gema" -> "KDF-Studio · Orquestador & Gema"
                                        "orquestador_8888" -> "Orquestador :8888 (5 Funciones + :4250)"
                                        "guia_red" -> "Guía de Mi Red (:8888 & AdGuard DNS)"
                                        "google_cloud" -> "Google Cloud Platform"
                                        "firebase" -> "Firebase Console"
                                        "developers" -> "Developers (Subir Apps)"
                                        "facturas" -> "Facturas & Impuestos"
                                        "tarjetas" -> "Tarjetas & Métodos de Pago"
                                        "crear_app" -> "Crear Aplicación (APK/ZIP)"
                                        "studio_ia" -> "KDF Studio IA (Laboratorio)"
                                        "terminal" -> "Terminal Linux / Termux"
                                        "archivos" -> "Gestor de Archivos & RAM"
                                        "dashboard" -> "Dashboard Telemetría"
                                        "app_system" -> "App System & Procesos"
                                        "ajustes_kdf" -> "Centro de Control Maestro"
                                        else -> "KDF-Studio (Edición Privada Kadafi)"
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        if (isPremium) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = NeonGreen.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(0.8.dp, DualMetallicBorderBrush)
                                            ) {
                                                Text(
                                                    "PRO",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        brush = DualMetallicTextBrush,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = SurfaceCard,
                                    titleContentColor = MetallicGold,
                                    navigationIconContentColor = MetallicGold,
                                    actionIconContentColor = SilverPlata
                                ),
                                navigationIcon = {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menú Navegación", tint = MetallicGold)
                                    }
                                },
                                actions = {
                                    IconButton(onClick = {
                                        navController.navigate("google_auth_link") { launchSingleTop = true }
                                    }) {
                                        Icon(
                                            Icons.Default.AccountCircle,
                                            contentDescription = "Vincular con Google (:8888)",
                                            tint = if (com.example.engine.KdfOrchestratorClient.isAccessBlockedBy403) NeonRed else MetallicGold
                                        )
                                    }
                                    IconButton(onClick = { showNetworkGuideDialog = true }) {
                                        Icon(Icons.Default.Router, contentDescription = "Guía de Mi Red & Superposición", tint = SilverPlata)
                                    }
                                    IconButton(onClick = { showThemeStudioDialog = true }) {
                                        Icon(Icons.Default.Palette, contentDescription = "Estudio de Temas (ThemeStudio)", tint = MetallicGold)
                                    }
                                    IconButton(onClick = { showSettingsDialog = true }) {
                                        Icon(
                                            if (isPremium) Icons.Default.WorkspacePremium else Icons.Default.Tune,
                                            contentDescription = "Centro de Ajustes y Control",
                                            tint = SilverPlata
                                        )
                                    }
                                    IconButton(onClick = {
                                        val msg = KdfAgentHubEngine.runAutonomousPublishPreparation(context)
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = "Auto-Configurar Agente", tint = MetallicGold)
                                    }
                                }
                            )
                        }
                        // Línea divisoria inferior con combinación de 2 colores
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(KdfThemeManager.borderWidth)
                                .background(DualMetallicBorderBrush)
                        )
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "chat_ia"
                    ) {
                        composable("google_auth_link") { GoogleAccountLinkScreen() }
                        composable("gemini_gema") { GeminiGemaAgentScreen() }
                        composable("orquestador_8888") {
                            KdfOrchestratorHubScreen(
                                onNavigateToChat = {
                                    navController.navigate("chat_ia") { launchSingleTop = true }
                                }
                            )
                        }
                        composable("guia_red") { SeguridadScreen() }
                        composable("chat_ia") {
                            KdfStudioMainContent(
                                onNavigateTo = { route ->
                                    navController.navigate(route) { launchSingleTop = true }
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )
                        }
                        composable("tools_lab") {
                            KdfToolsView()
                        }
                        composable("google_cloud") { GoogleCloudModuleScreen() }
                        composable("firebase") { FirebaseModuleScreen() }
                        composable("developers") { DevelopersPublishScreen() }
                        composable("facturas") { FacturasModuleScreen() }
                        composable("tarjetas") { TarjetasModuleScreen() }
                        composable("crear_app") { CrearAplicacionScreen() }
                        composable("studio_ia") {
                            KdfStudioIaScreen(
                                onSendToCompiler = {
                                    navController.navigate("crear_app") { launchSingleTop = true }
                                }
                            )
                        }
                        composable("terminal") { TerminalScreen() }
                        composable("archivos") {
                            GestionArchivosScreen(
                                onNavigateBack = {
                                    navController.navigate("gemini_gema") { launchSingleTop = true }
                                }
                            )
                        }
                        composable("dashboard") { DashboardScreen() }
                        composable("app_system") { AppSystemScreen() }
                        composable("ajustes_kdf") {
                            AjustesKdfScreen(
                                onNavigateBack = {
                                    navController.navigate("gemini_gema") { launchSingleTop = true }
                                }
                            )
                        }
                    }

                    // Si en Caso A (KDF-Studio / KDF-Tools Completa) se vincula un correo que NO es de Kadafi -> Bloqueo HTTP 403
                    if (com.example.engine.KdfOrchestratorClient.isAccessBlockedBy403) {
                        KdfHttp403AccessBlockedOverlay(
                            onOpenAccountModule = {
                                navController.navigate("google_auth_link") { launchSingleTop = true }
                            }
                        )
                    }

                    // Botón Flotante que se desvanece y desaparece en los bordes de la interfaz
                    if (KdfNotificationHelper.floatingEdgeButtonEnabled) {
                        KdfEdgeFloatingButton(
                            onNavigate = { targetRoute ->
                                navController.navigate(targetRoute) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenNetworkGuide = { showNetworkGuideDialog = true }
                        )
                    }

                    // Mini-HUD Flotante compacto de Telemetría en Tiempo Real (PiP HUD)
                    if (com.example.engine.KdfCoreLogicEngine.floatingTelemetryHudEnabled) {
                        KdfFloatingTelemetryMiniHud(
                            onClose = {
                                com.example.engine.KdfCoreLogicEngine.floatingTelemetryHudEnabled = false
                            }
                        )
                    }

                    // Cuadro de diálogo "Centro de Ajustes y Control" (AppSettingsDialog)
                    if (showSettingsDialog) {
                        AppSettingsDialog(
                            onDismiss = { showSettingsDialog = false },
                            onOpenThemeStudio = {
                                showSettingsDialog = false
                                showThemeStudioDialog = true
                            },
                            onOpenNetworkGuide = {
                                showSettingsDialog = false
                                showNetworkGuideDialog = true
                            }
                        )
                    }

                    // Cuadro de diálogo "Estudio de Temas" (ThemeStudioDialog)
                    if (showThemeStudioDialog) {
                        ThemeStudioDialog(
                            onDismiss = { showThemeStudioDialog = false },
                            onOpenSettings = {
                                showThemeStudioDialog = false
                                showSettingsDialog = true
                            }
                        )
                    }

                    // Cuadro de diálogo "Guía de Mi Red Multi-Enlace & Superposición"
                    if (showNetworkGuideDialog) {
                        NetworkAndOverlayGuideDialog(
                            onDismiss = { showNetworkGuideDialog = false },
                            onOpenFullNetworkScreen = {
                                showNetworkGuideDialog = false
                                navController.navigate("guia_red") {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KdfFloatingTelemetryMiniHud(onClose: () -> Unit) {
    val context = LocalContext.current
    var offsetX by remember { mutableStateOf(24f) }
    var offsetY by remember { mutableStateOf(120f) }
    var telemetry by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            telemetry = com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)
            delay(2000)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceAtLeast(8f)
                        offsetY = (offsetY + dragAmount.y).coerceAtLeast(48f)
                    }
                },
            shape = RoundedCornerShape(12.dp),
            color = SurfaceCard,
            border = BorderStroke(1.2.dp, DualMetallicBorderBrush)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(14.dp))
                Text(
                    text = "CPU ${telemetry.cpuLoadPercent}% · RAM ${String.format(java.util.Locale.US, "%.1f", telemetry.ramUsedGb)}G · ${String.format(java.util.Locale.US, "%.1f", telemetry.batteryTempC)}°C",
                    style = MaterialTheme.typography.labelSmall.copy(
                        brush = DualMetallicTextBrush,
                        fontWeight = FontWeight.Bold
                    )
                )
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Cerrar Mini-HUD",
                    tint = SilverPlata,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { onClose() }
                )
            }
        }
    }
}

@Composable
fun KdfEdgeFloatingButton(
    onNavigate: (String) -> Unit,
    onOpenNetworkGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val buttonSizePx = with(density) { 52.dp.toPx() }

    var isDockedLeft by remember { mutableStateOf(false) }
    var offsetX by remember { mutableStateOf(screenWidthPx - buttonSizePx) }
    var offsetY by remember { mutableStateOf(screenHeightPx * 0.42f) }

    var isMenuExpanded by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var isFadedIntoEdge by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(interactionTick, isMenuExpanded, isDragging) {
        if (!isMenuExpanded && !isDragging) {
            isFadedIntoEdge = false
            delay(2400)
            isFadedIntoEdge = true
        } else {
            isFadedIntoEdge = false
        }
    }

    val targetEdgeX = remember(isDockedLeft, isFadedIntoEdge, screenWidthPx, buttonSizePx) {
        if (isDockedLeft) {
            if (isFadedIntoEdge) -buttonSizePx * 0.68f else 6f
        } else {
            if (isFadedIntoEdge) screenWidthPx - (buttonSizePx * 0.32f) else screenWidthPx - buttonSizePx - 6f
        }
    }

    val animatedX by animateFloatAsState(
        targetValue = if (isDragging) offsetX else targetEdgeX,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 420),
        label = "edgeSnapX"
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = when {
            isMenuExpanded || isDragging -> 1.0f
            isFadedIntoEdge -> 0.16f
            else -> 0.92f
        },
        animationSpec = tween(durationMillis = 550),
        label = "edgeFadeAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isMenuExpanded,
            modifier = Modifier
                .align(if (isDockedLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 64.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.width(248.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Acceso Rápido KDF",
                            style = MaterialTheme.typography.titleSmall.copy(
                                brush = DualMetallicTextBrush,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        IconButton(
                            onClick = {
                                isMenuExpanded = false
                                isFadedIntoEdge = true
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = "Ocultar en borde", tint = SilverPlata, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.25f))

                    val quickLinks = listOf(
                        Triple("Gemini Gema (Agente)", "gemini_gema", Icons.Default.SmartToy),
                        Triple("Guía de Mi Red & APN/VPN", "guia_red", Icons.Default.Router),
                        Triple("KDF Nexus (Chat Multimodal)", "chat_ia", Icons.Default.Chat),
                        Triple("Google Cloud Platform", "google_cloud", Icons.Default.Cloud),
                        Triple("Firebase Console", "firebase", Icons.Default.LocalFireDepartment),
                        Triple("Developers (Subir Apps)", "developers", Icons.Default.Code),
                        Triple("Facturas & Impuestos", "facturas", Icons.Default.Receipt),
                        Triple("Tarjetas & Payouts", "tarjetas", Icons.Default.CreditCard),
                        Triple("Terminal Linux / Termux", "terminal", Icons.Default.Terminal)
                    )

                    quickLinks.forEach { (label, route, icon) ->
                        Surface(
                            onClick = {
                                isMenuExpanded = false
                                interactionTick++
                                onNavigate(route)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceCardElevated,
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isMenuExpanded = false
                                onOpenNetworkGuide()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Router, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                "Mi Red",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                KdfNotificationHelper.sendNotification(
                                    context = context,
                                    title = "Alerta Rápida KDF",
                                    message = "Estado verificado desde el botón flotante de borde.",
                                    category = "Sistema IA"
                                )
                                isMenuExpanded = false
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                "Notificar",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = animatedX.roundToInt(),
                        y = offsetY.coerceIn(80f, (screenHeightPx - buttonSizePx - 120f).coerceAtLeast(100f)).roundToInt()
                    )
                }
                .size(52.dp)
                .alpha(animatedAlpha)
                .clip(CircleShape)
                .background(SurfaceCard)
                .border(KdfThemeManager.borderWidth, DualMetallicBorderBrush, CircleShape)
                .pointerInput(screenWidthPx) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            isFadedIntoEdge = false
                            interactionTick++
                        },
                        onDragEnd = {
                            isDragging = false
                            isDockedLeft = (offsetX + buttonSizePx / 2f) < (screenWidthPx / 2f)
                            offsetX = if (isDockedLeft) 6f else screenWidthPx - buttonSizePx - 6f
                            interactionTick++
                        },
                        onDragCancel = {
                            isDragging = false
                            interactionTick++
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(0f, screenWidthPx - buttonSizePx)
                            offsetY = (offsetY + dragAmount.y).coerceIn(60f, screenHeightPx - buttonSizePx - 80f)
                        }
                    )
                }
                .clickable {
                    interactionTick++
                    if (isFadedIntoEdge) {
                        isFadedIntoEdge = false
                    } else {
                        isMenuExpanded = !isMenuExpanded
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isMenuExpanded) Icons.Default.Close else Icons.Default.AutoAwesome,
                contentDescription = "Botón Flotante de Borde KDF",
                tint = MetallicGold,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
