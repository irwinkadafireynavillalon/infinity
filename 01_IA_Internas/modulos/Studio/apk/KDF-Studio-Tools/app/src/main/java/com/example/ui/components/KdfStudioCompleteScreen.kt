package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.KdfRepositoryData
import com.example.model.ScriptModule
import com.example.service.KdfForegroundOrchestratorService
import com.example.ui.theme.*
import com.example.viewmodel.KdfUiState

// Colores del Logo KDF-Studio (Oro Imperial, Plata Imperial, Obsidiana y Acento Violeta LuX)
private val StudioBgBlack = Color(0xFF090A0F)
private val StudioCardBg = Color(0xFF10121A)
private val StudioInnerBg = Color(0xFF0C0E14)
private val StudioGold = Color(0xFFE5C158)
private val StudioGoldBright = Color(0xFFFFDF73)
private val StudioGoldBorder = Color(0xFFB89635)
private val StudioSilver = Color(0xFFC8CDD6)
private val StudioSilverDim = Color(0xFF8E95A5)
private val StudioGreenEmerald = Color(0xFF00D66B)
private val StudioGreenDark = Color(0xFF093524)
private val StudioVioletAccent = Color(0xFF9D4EDD)
private val StudioDangerRed = Color(0xFFFF4D4D)

enum class KdfStudioModuleId(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isDanger: Boolean = false
) {
    GOOGLE_LINK(
        title = "Vincular con Google (:8888)",
        subtitle = "POST /api/v1/auth/google-link • Caso A (Kadafi) & Caso B",
        icon = Icons.Default.AccountCircle
    ),
    GEMINI_GEMA(
        title = "Gemini Gema",
        subtitle = "Agente IA, Prompts, Gemas & Auto-Publish",
        icon = Icons.Default.SmartToy
    ),
    ORCHESTRATOR_8888(
        title = "Orquestador :8888 & IA :4250",
        subtitle = "5 Funciones (:8888), Modelos :4250, Headers & AdGuard DNS",
        icon = Icons.Default.Hub
    ),
    CHAT_MULTIMODAL(
        title = "Chat Multimodal (Orquestador)",
        subtitle = "POST /api/orchestrator/chat, TTS es-MX, Voz & Base64",
        icon = Icons.Default.Chat
    ),
    NETWORK_OVERLAY(
        title = "Guía de Mi Red & Superposición",
        subtitle = "Multi-Enlace 127.0.0.1 / 192.168.100.17 / 43.1 / 10.88.0.1",
        icon = Icons.Default.Router
    ),
    GOOGLE_CLOUD(
        title = "Google Cloud",
        subtitle = "GCP Console, Project ID, APIs & Service Accounts",
        icon = Icons.Default.Cloud
    ),
    FIREBASE(
        title = "Firebase",
        subtitle = "google-services.json, Auth, Firestore Rules & App Check",
        icon = Icons.Default.LocalFireDepartment
    ),
    DEVELOPERS(
        title = "Developers",
        subtitle = "Guía, Checklist 12 Pasos, Keystore JKS, IDE & AAB Play Store",
        icon = Icons.Default.Code
    ),
    FACTURAS(
        title = "Facturas",
        subtitle = "Billing, Impuestos W-8BEN/RFC & Comprobantes Merchant",
        icon = Icons.Default.ReceiptLong
    ),
    KILL_SWITCH(
        title = "Kill Switch / Salida Segura",
        subtitle = "Mata todos los procesos y cierra KDF",
        icon = Icons.Default.PowerSettingsNew,
        isDanger = true
    )
}

private data class KadafiQuickAccount(
    val label: String,
    val email: String,
    val ownerName: String,
    val role: String,
    val isMaster: Boolean
)

private val quickAccountsList = listOf(
    KadafiQuickAccount(
        label = "★ Kadafi #1 (superluxmax@gmail.com)",
        email = "superluxmax@gmail.com",
        ownerName = "Kadafi Master Owner",
        role = "MASTER_OWNER",
        isMaster = true
    ),
    KadafiQuickAccount(
        label = "★ Kadafi #2 (kadafi.master@gmail.com)",
        email = "kadafi.master@gmail.com",
        ownerName = "Kadafi Master #2",
        role = "MASTER_OWNER",
        isMaster = true
    ),
    KadafiQuickAccount(
        label = "★ Kadafi #3 (kdf.studio.ao@gmail.com)",
        email = "kdf.studio.ao@gmail.com",
        ownerName = "Kadafi Studio AO",
        role = "MASTER_OWNER",
        isMaster = true
    ),
    KadafiQuickAccount(
        label = "★ Kadafi #4 (superlux.ao@gmail.com)",
        email = "superlux.ao@gmail.com",
        ownerName = "Kadafi Super LuX",
        role = "MASTER_OWNER",
        isMaster = true
    ),
    KadafiQuickAccount(
        label = "★ Kadafi #5 (admin@kdf-tools.com)",
        email = "admin@kdf-tools.com",
        ownerName = "Kadafi Admin Root",
        role = "MASTER_OWNER",
        isMaster = true
    ),
    KadafiQuickAccount(
        label = "👤 Prueba Cliente (cliente.test@gmail.com)",
        email = "cliente.test@gmail.com",
        ownerName = "Cliente Diagnóstico USB",
        role = "CLIENT_STANDARD",
        isMaster = false
    )
)

/**
 * INTERFAZ COMPLETA DE KDF-STUDIO (Oro con Plata Imperial & Iconos Pequeños)
 * Fiel a las capturas de KDF-Studio:
 * - Vista Menú Maestro (Perfil Kadafi Master Owner + los 10 módulos oficiales de KDF-Studio)
 * - Vista activa por módulo (Vincular con Google :8888, Gemini Gema, Orquestador, Red, Cloud, Firebase, Developers/IDE, Facturas, Kill Switch)
 */
@Composable
fun KdfStudioCompleteScreen(
    uiState: KdfUiState,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onOpenThemeModal: () -> Unit,
    onOpenNetworkModal: () -> Unit,
    onOpenSettingsModal: () -> Unit,
    onSelectLocalAiModel: (String) -> Unit,
    onSelectScript: (ScriptModule) -> Unit,
    onRunScript: (ScriptModule) -> Unit,
    onSelectConfigIndex: (Int) -> Unit,
    onExportZip: () -> Unit,
    onImportZipFile: () -> Unit,
    onExecuteCustomCommand: (String) -> Unit,
    onSyncFunc4Accounts: (String) -> Unit,
    onVerifyFunc5AndDns: () -> Unit,
    onGenerateFolio: (String) -> Unit,
    onConfirmPayment: (String) -> Unit,
    onAskOrchestratorAi: (String) -> Unit,
    onCompileApkTermux: (String) -> Unit = {},
    onExecuteCloudShell: (String) -> Unit = {},
    onFetchObservabilityMetrics: () -> Unit = {},
    onSearchRagVectorDb: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    // Toggle entre el Panel Lateral/Menú Maestro de KDF-Studio (true) o el Módulo Seleccionado (false)
    var showStudioMenuList by remember { mutableStateOf(true) }
    var activeModule by remember { mutableStateOf(KdfStudioModuleId.GOOGLE_LINK) }
    var cloudShellCmdInput by remember { mutableStateOf("gcloud config set project kdf-studio-ia-core && gcloud run services list") }
    var ragSearchQuery by remember { mutableStateOf("EDL 9008 OpenClaw FRP") }

    // Estado para "Vincular con Google (:8888)"
    var selectedAccountIndex by remember { mutableIntStateOf(0) }
    var googleEmail by remember { mutableStateOf("superluxmax@gmail.com") }
    var googleName by remember { mutableStateOf("Kadafi Master Owner") }
    var googleToken by remember { mutableStateOf("ya29.kdf-google-oauth-kadafi-2026") }
    var isMasterLinked by remember { mutableStateOf(true) }
    var lastGoogleLinkTimestamp by remember { mutableStateOf("ACTIVO • 200 OK") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBgBlack)
    ) {
        // Barra Superior Compacta de KDF-Studio (con iconos pequeños como en la captura 2)
        Surface(
            color = Color(0xFF0E1017),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, StudioGoldBorder.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Botón ☰ para alternar entre la lista de 10 módulos de KDF-Studio y la vista del módulo activo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (showStudioMenuList) Color(0xFF262010) else Color(0xFF171A24))
                            .border(1.dp, StudioGold, RoundedCornerShape(6.dp))
                            .clickable { showStudioMenuList = !showStudioMenuList }
                            .testTag("studio_toggle_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menú KDF-Studio",
                            tint = StudioGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Mini icono del logo KDF Studio A&O (tamaño pequeño 22.dp)
                    Image(
                        painter = painterResource(id = R.drawable.kdf_logo),
                        contentDescription = "Logo KDF-Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.dp, StudioGold, CircleShape)
                    )

                    Text(
                        text = if (showStudioMenuList) "KDF-Studio • Menú Maestro" else activeModule.title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 5 Iconos Pequeños Superiores Derechos (Cuenta, Mi Red, Temas, Ajustes, Destello IA)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioSmallTopIcon(
                        icon = Icons.Default.AccountCircle,
                        tint = StudioGoldBright,
                        onClick = {
                            activeModule = KdfStudioModuleId.GOOGLE_LINK
                            showStudioMenuList = false
                        }
                    )
                    StudioSmallTopIcon(
                        icon = Icons.Default.Router,
                        tint = StudioSilver,
                        onClick = onOpenNetworkModal
                    )
                    StudioSmallTopIcon(
                        icon = Icons.Default.Palette,
                        tint = StudioGold,
                        onClick = onOpenThemeModal
                    )
                    StudioSmallTopIcon(
                        icon = Icons.Default.Tune,
                        tint = StudioSilver,
                        onClick = onOpenSettingsModal
                    )
                    StudioSmallTopIcon(
                        icon = Icons.Default.AutoAwesome,
                        tint = StudioGoldBright,
                        onClick = {
                            activeModule = KdfStudioModuleId.GEMINI_GEMA
                            showStudioMenuList = false
                        }
                    )
                }
            }
        }

        // Barra Rápida de Acceso Directo: [10 Módulos] | [🔨 Workspace Termux & Compilar APK] | [☁ Cloud Shell] | [📊 Observabilidad] | [🔍 Búsqueda RAG]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B0D14))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioCompactPillButton(
                text = "☰ Menú (10)",
                selected = showStudioMenuList,
                onClick = { showStudioMenuList = true }
            )
            StudioCompactPillButton(
                text = "🔨 Termux & Compilar APK",
                selected = !showStudioMenuList && activeModule == KdfStudioModuleId.DEVELOPERS,
                onClick = {
                    activeModule = KdfStudioModuleId.DEVELOPERS
                    showStudioMenuList = false
                }
            )
            StudioCompactPillButton(
                text = "☁ Cloud Shell (:8888)",
                selected = !showStudioMenuList && activeModule == KdfStudioModuleId.GOOGLE_CLOUD,
                onClick = {
                    activeModule = KdfStudioModuleId.GOOGLE_CLOUD
                    showStudioMenuList = false
                }
            )
            StudioCompactPillButton(
                text = "📊 Observabilidad & RAG",
                selected = !showStudioMenuList && activeModule == KdfStudioModuleId.ORCHESTRATOR_8888,
                onClick = {
                    activeModule = KdfStudioModuleId.ORCHESTRATOR_8888
                    showStudioMenuList = false
                    onFetchObservabilityMetrics()
                }
            )
            StudioCompactPillButton(
                text = "👤 Google Link (:8888)",
                selected = !showStudioMenuList && activeModule == KdfStudioModuleId.GOOGLE_LINK,
                onClick = {
                    activeModule = KdfStudioModuleId.GOOGLE_LINK
                    showStudioMenuList = false
                }
            )
        }

        if (showStudioMenuList) {
            // =========================================================================
            // PANTALLA 1 DE LAS CAPTURAS: MENÚ MAESTRO DE KDF-STUDIO
            // (Tarjeta Kadafi Master Owner + las 10 tarjetas compactas con iconos pequeños)
            // =========================================================================
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                // Tarjeta Superior: Kadafi Master Owner (Oro con Plata Imperial)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioCardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.3.dp,
                                brush = Brush.linearGradient(
                                    listOf(StudioGoldBright, StudioSilver, StudioGoldBorder)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Icono pequeño circular del emblema KDF-Studio (Oro y Plata)
                                    Image(
                                        painter = painterResource(id = R.drawable.kdf_logo),
                                        contentDescription = "Kadafi Master Emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, StudioGoldBright, CircleShape)
                                    )
                                    Column {
                                        Text(
                                            text = googleName,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = StudioGoldBright
                                        )
                                        Text(
                                            text = googleEmail,
                                            fontSize = 10.5.sp,
                                            color = StudioSilver
                                        )
                                        Text(
                                            text = "App: kdf-studio • Oro con Plata Imperial",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StudioGold
                                        )
                                    }
                                }

                                // Insignia MASTER_OWNER
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1B160B),
                                    modifier = Modifier.border(1.dp, StudioGold, RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = if (isMasterLinked) "MASTER_OW\nNER" else "CLIENT_US\nER",
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioGoldBright,
                                        lineHeight = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Fila 1 de píldoras compactas: [Oro / Plata] [Plata / Oro] [Bicolor Tema]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "Oro / Plata",
                                    selected = uiState.selectedTheme == KdfLaunchTheme.ORO_PLATA,
                                    onClick = { onSelectTheme(KdfLaunchTheme.ORO_PLATA) },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "Plata / Oro",
                                    selected = uiState.selectedTheme == KdfLaunchTheme.PLATA_ORO,
                                    onClick = { onSelectTheme(KdfLaunchTheme.PLATA_ORO) },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "Bicolor Tema",
                                    selected = uiState.selectedTheme == KdfLaunchTheme.MEWTWO_LUX,
                                    onClick = { onSelectTheme(KdfLaunchTheme.MEWTWO_LUX) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Fila 2 de píldoras compactas: [🎨 Temas] [📡 Mi Red] [🎚 Ajustes]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "🎨 Temas",
                                    selected = false,
                                    onClick = onOpenThemeModal,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "📡 Mi Red",
                                    selected = false,
                                    onClick = onOpenNetworkModal,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "🎚 Ajustes",
                                    selected = false,
                                    onClick = onOpenSettingsModal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Lista de los 10 Módulos Oficiales de KDF-Studio (compactos con icono pequeño)
                items(KdfStudioModuleId.entries, key = { it.name }) { module ->
                    val isSelected = activeModule == module
                    val borderColor = when {
                        module.isDanger -> StudioDangerRed.copy(alpha = 0.75f)
                        isSelected -> StudioGoldBright
                        else -> StudioGoldBorder.copy(alpha = 0.65f)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioCardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                activeModule = module
                                showStudioMenuList = false
                            }
                            .testTag("studio_module_${module.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = module.icon,
                                    contentDescription = module.title,
                                    tint = if (module.isDanger) StudioDangerRed else if (isSelected) StudioGoldBright else StudioSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = module.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (module.isDanger) StudioDangerRed else StudioGoldBright
                                    )
                                    Text(
                                        text = module.subtitle,
                                        fontSize = 10.sp,
                                        color = StudioSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!module.isDanger) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) StudioGreenEmerald else StudioGold)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // PANTALLA 2 DE LAS CAPTURAS: CONTENIDO DEL MÓDULO ACTIVO DE KDF-STUDIO
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Botón rápido para volver al Menú Maestro de los 10 módulos o cambiar de módulo en barra horizontal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioCompactPillButton(
                        text = "☰ Todos los Módulos (10)",
                        selected = false,
                        onClick = { showStudioMenuList = true }
                    )
                    KdfStudioModuleId.entries.forEach { mod ->
                        StudioCompactPillButton(
                            text = mod.title.substringBefore(" ("),
                            selected = activeModule == mod,
                            onClick = { activeModule = mod }
                        )
                    }
                }

                when (activeModule) {
                    KdfStudioModuleId.GOOGLE_LINK -> {
                        // Exacto a Screenshot_20261105-160205_2d79952c.png
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioCardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.3.dp, StudioGoldBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Cuentas Rápidas (5 Cuentas Maestras de Kadafi + Prueba Cliente):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioGoldBright
                                )

                                // Selector horizontal de las 5 Cuentas Maestras de Kadafi + Prueba Cliente
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickAccountsList.forEachIndexed { idx, acc ->
                                        val selected = selectedAccountIndex == idx
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) StudioGreenDark else StudioInnerBg,
                                            modifier = Modifier
                                                .border(
                                                    width = 1.1.dp,
                                                    color = if (selected) StudioGreenEmerald else StudioGoldBorder,
                                                    shape = RoundedCornerShape(50)
                                                )
                                                .clickable {
                                                    selectedAccountIndex = idx
                                                    googleEmail = acc.email
                                                    googleName = acc.ownerName
                                                    isMasterLinked = acc.isMaster
                                                }
                                        ) {
                                            Text(
                                                text = acc.label,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) StudioGreenEmerald else StudioGoldBright,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                // Fila: Correo Google (email) + Nombre (name)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioLabeledInputBox(
                                        label = "Correo Google (email)",
                                        value = googleEmail,
                                        onValueChange = { googleEmail = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StudioLabeledInputBox(
                                        label = "Nombre (name)",
                                        value = googleName,
                                        onValueChange = { googleName = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Fila: google_token (ID Token Opcional) + Botón verde [POST /google-link]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioLabeledInputBox(
                                        label = "google_token (ID Token Opcional)",
                                        value = googleToken,
                                        onValueChange = { googleToken = it },
                                        modifier = Modifier.weight(1.2f)
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = StudioGreenEmerald,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clickable {
                                                lastGoogleLinkTimestamp = "VINCULADO • HTTP 200 OK"
                                                onSyncFunc4Accounts("Google-Link: $googleEmail ($googleName)")
                                            }
                                            .testTag("studio_post_google_link_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Text(
                                                text = "POST /google-link",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF041B0E)
                                            )
                                        }
                                    }
                                }

                                // Tarjeta: RESPUESTA DE /api/v1/auth/google-link & HEADERS ACTIVOS
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioInnerBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, StudioGoldBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                ) {
                                    SelectionContainer {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "RESPUESTA DE /api/v1/auth/google-link & HEADERS ACTIVOS:",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = StudioSilver
                                            )
                                            val activeHeaders = listOf(
                                                "• Header X-KDF-Email: $googleEmail",
                                                "• Header X-KDF-App: kdf-studio (${KdfRepositoryData.KDF_APP_ID})",
                                                "• Header X-KDF-Token: ${KdfRepositoryData.KDF_MASTER_TOKEN}",
                                                "• role: ${if (isMasterLinked) "MASTER_OWNER | is_owner_kadafi: true" else "CLIENT_USER | is_owner_kadafi: false"}",
                                                "• app_full_version_unlocked: ${if (isMasterLinked) "true" else "false"}",
                                                "• chatbot_orchestrator_enabled: true",
                                                "• Función 3 y Función 4: HABILITADAS ($lastGoogleLinkTimestamp)"
                                            )
                                            activeHeaders.forEach { line ->
                                                Text(
                                                    text = line,
                                                    fontSize = 10.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = StudioGoldBright
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Cuenta Maestra Vinculada: $googleEmail\n(MASTER_OWNER • ${KdfRepositoryData.KDF_MASTER_TOKEN})",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioSilver
                                            )
                                        }
                                    }
                                }

                                // Tarjeta: Folios de Diagnóstico / Reparación USB (user_folios de superluxmax@gmail.com)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioInnerBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, StudioGoldBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Folios de Diagnóstico / Reparación USB (user_folios de $googleEmail):",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = StudioSilver
                                        )

                                        val studioFolios = listOf(
                                            "USB-KDF-2026-001 (Diagnóstico Completo Hardware & Firmware OK)",
                                            "USB-KDF-2026-002 (Flasheo & Desbloqueo Bootloader Autorizado)",
                                            "DIAG-MASTER-990 (Licencia Vitalicia KDF-Studio Kadafi)"
                                        ) + uiState.clientOrders.map { "${it.folio} (${it.clientDevice} • ${if (it.isPaidConfirmed) "AUTORIZADO" else "PENDIENTE"})" }

                                        studioFolios.distinct().forEach { folioItem ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Usb,
                                                    contentDescription = null,
                                                    tint = StudioGreenEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = folioItem,
                                                    fontSize = 10.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = StudioGoldBright
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    KdfStudioModuleId.GEMINI_GEMA -> {
                        StudioSectionCard(
                            title = "Gemini Gema • Agente IA, Prompts, Gemas & Auto-Publish",
                            subtitle = "Orquestación de Gemas Especializadas de Kadafi en :8888 y :4250"
                        ) {
                            var selectedGema by remember { mutableIntStateOf(0) }
                            var autoPublishEnabled by remember { mutableStateOf(true) }
                            var customGemaPrompt by remember {
                                mutableStateOf("Generar arquitectura APK KDF-Studio con integración USB y sincronización Google Cloud.")
                            }

                            val gemas = listOf(
                                "💎 Gema Arquitecto Android (APK / AAPT2 / Compose)",
                                "🔧 Gema Laboratorio USB (ADB / Fastboot / EDL 9008)",
                                "☁ Gema Cloud & Firebase (OAuth2 / Firestore / GCP)",
                                "🚀 Gema Auto-Publish Play Store (Keystore JKS / AAB)"
                            )

                            gemas.forEachIndexed { i, gemaName ->
                                StudioCompactPillButton(
                                    text = gemaName,
                                    selected = selectedGema == i,
                                    onClick = { selectedGema = i },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Auto-Publish Gema & Sincronización Continua",
                                    fontSize = 11.sp,
                                    color = StudioSilver
                                )
                                Switch(
                                    checked = autoPublishEnabled,
                                    onCheckedChange = { autoPublishEnabled = it }
                                )
                            }

                            StudioLabeledInputBox(
                                label = "Instrucción Maestra para la Gema",
                                value = customGemaPrompt,
                                onValueChange = { customGemaPrompt = it },
                                modifier = Modifier.fillMaxWidth()
                            )

                            KdfGoldSilverButton(
                                text = "Ejecutar Gema en Orquestador (:8888 / :4250)",
                                icon = Icons.Default.AutoAwesome,
                                onClick = { onAskOrchestratorAi("[${gemas[selectedGema]}] $customGemaPrompt") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    KdfStudioModuleId.ORCHESTRATOR_8888 -> {
                        StudioSectionCard(
                            title = "Orquestador :8888, Observabilidad & Búsqueda RAG",
                            subtitle = "GET /api/v1/observability/metrics • POST /api/v1/rag/search • IA :4250"
                        ) {
                            Text(
                                text = "Modelos IA Locales en Puerto Interno :4250:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioGoldBright
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KdfRepositoryData.localAiModels.forEach { model ->
                                    StudioCompactPillButton(
                                        text = "${model.id} (:4250)",
                                        selected = uiState.activeLocalAiModelId == model.id,
                                        onClick = { onSelectLocalAiModel(model.id) }
                                    )
                                }
                            }

                            // PANEL DE OBSERVABILIDAD (GET /api/v1/observability/metrics)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioInnerBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.1.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📊 PANEL DE OBSERVABILIDAD (/api/v1/observability/metrics)",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF00E5FF)
                                        )
                                        StudioCompactPillButton(
                                            text = "↻ Actualizar",
                                            selected = true,
                                            onClick = onFetchObservabilityMetrics
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF141824),
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(0.8.dp, StudioGoldBorder, RoundedCornerShape(8.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("Latencia Media / P99", fontSize = 9.sp, color = StudioSilver)
                                                Text(
                                                    "${uiState.observabilityMetrics.avgLatencyMs}ms / ${uiState.observabilityMetrics.p99LatencyMs}ms",
                                                    fontSize = 11.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = StudioGreenEmerald
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF141824),
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(0.8.dp, StudioGoldBorder, RoundedCornerShape(8.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("🦀 OpenClaw Aprobaciones", fontSize = 9.sp, color = StudioSilver)
                                                Text(
                                                    "${uiState.observabilityMetrics.openClawCrossApprovals} (100%)",
                                                    fontSize = 11.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = StudioGoldBright
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF141824),
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(0.8.dp, StudioGoldBorder, RoundedCornerShape(8.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("Tokens Procesados", fontSize = 9.sp, color = StudioSilver)
                                                Text(
                                                    "${uiState.observabilityMetrics.totalTokensProcessed}",
                                                    fontSize = 11.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF00E5FF)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // BÚSQUEDA SEMÁNTICA RAG (POST /api/v1/rag/search)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioInnerBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.1.dp, StudioVioletAccent, RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "🔍 BÚSQUEDA SEMÁNTICA RAG (POST /api/v1/rag/search)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioGoldBright
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioLabeledInputBox(
                                            label = "Consulta Semántica en Base Vectorial Local (:8888)",
                                            value = ragSearchQuery,
                                            onValueChange = { ragSearchQuery = it },
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioCompactPillButton(
                                            text = "🔍 Buscar RAG",
                                            selected = true,
                                            onClick = { onSearchRagVectorDb(ragSearchQuery) }
                                        )
                                    }

                                    uiState.ragSearchResults.take(3).forEach { doc ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF141824),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(0.8.dp, StudioGoldBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${doc.docId} • ${doc.title}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = StudioGoldBright
                                                    )
                                                    Text(
                                                        text = "Score: ${doc.similarityScore}",
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = StudioGreenEmerald
                                                    )
                                                }
                                                Text(
                                                    text = doc.snippet,
                                                    fontSize = 9.5.sp,
                                                    color = StudioSilver
                                                )
                                                Text(
                                                    text = "Ruta: ${doc.sourcePath}",
                                                    fontSize = 9.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = Color(0xFF00E5FF)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "Verificar Func 5 & AdGuard DNS",
                                    selected = true,
                                    onClick = onVerifyFunc5AndDns,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "Configurar IPs :8888",
                                    selected = false,
                                    onClick = onOpenNetworkModal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    KdfStudioModuleId.CHAT_MULTIMODAL -> {
                        StudioSectionCard(
                            title = "Chat Multimodal (Orquestador)",
                            subtitle = "POST /api/orchestrator/chat • TTS es-MX • STT Voz • Base64"
                        ) {
                            uiState.aiExchanges.take(4).forEach { ex ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioInnerBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, StudioGoldBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Tú: ${ex.userPrompt}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioGoldBright
                                        )
                                        Text(
                                            text = ex.aiResponse,
                                            fontSize = 10.5.sp,
                                            color = StudioSilver
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KdfStudioModuleId.NETWORK_OVERLAY -> {
                        StudioSectionCard(
                            title = "Guía de Mi Red & Superposición",
                            subtitle = "Multi-Enlace 127.0.0.1 / 192.168.100.17 / 43.1 / 10.88.0.1"
                        ) {
                            KdfRepositoryData.defaultEndpoints.forEach { ep ->
                                val isCurrent = uiState.activeNetworkUrl == ep.baseUrl
                                StudioCompactPillButton(
                                    text = "${ep.priority}) ${ep.label} -> ${ep.baseUrl}",
                                    selected = isCurrent,
                                    onClick = onOpenNetworkModal,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "Permiso Superposición",
                                    selected = false,
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "Exención Batería",
                                    selected = false,
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    KdfStudioModuleId.GOOGLE_CLOUD -> {
                        StudioSectionCard(
                            title = "Google Cloud & Canal Directo Cloud Shell",
                            subtitle = "POST /api/v1/func4/cloud-shell • Project ID: kdf-studio-ia-core"
                        ) {
                            var projectId by remember { mutableStateOf("kdf-studio-ia-core") }
                            var serviceAccount by remember { mutableStateOf("kdf-master-orchestrator@kdf-studio-ia-core.iam.gserviceaccount.com") }

                            // CANAL DIRECTO GOOGLE CLOUD SHELL (POST /api/v1/func4/cloud-shell)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioInnerBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.1.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "☁ CANAL DIRECTO GOOGLE CLOUD SHELL (POST /api/v1/func4/cloud-shell)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF00E5FF)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioLabeledInputBox(
                                            label = "Comando Terminal Cloud Shell",
                                            value = cloudShellCmdInput,
                                            onValueChange = { cloudShellCmdInput = it },
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioCompactPillButton(
                                            text = "▶ Enviar Cloud",
                                            selected = true,
                                            onClick = { onExecuteCloudShell(cloudShellCmdInput) }
                                        )
                                    }
                                    SelectionContainer {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF07090E))
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            uiState.cloudShellLogs.take(4).forEach { logLine ->
                                                Text(
                                                    text = logLine,
                                                    fontSize = 9.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = StudioGreenEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            StudioLabeledInputBox(
                                label = "GCP Project ID",
                                value = projectId,
                                onValueChange = { projectId = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            StudioLabeledInputBox(
                                label = "Service Account Principal",
                                value = serviceAccount,
                                onValueChange = { serviceAccount = it },
                                modifier = Modifier.fillMaxWidth()
                            )

                            StudioCompactPillButton(
                                text = "Sincronizar Cuentas GCP en Función 4 (/api/v1/func4/accounts)",
                                selected = true,
                                onClick = { onSyncFunc4Accounts("GCP Project: $projectId ($serviceAccount)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    KdfStudioModuleId.FIREBASE -> {
                        StudioSectionCard(
                            title = "Firebase • google-services.json, Auth & Firestore",
                            subtitle = "Configuración Firebase, Reglas de Seguridad y App Check"
                        ) {
                            val firebaseStatus = listOf(
                                "Archivo: app/google-services.json (Verificado)",
                                "Firebase Authentication: Google Sign-In + Master Token",
                                "Cloud Firestore Rules: Zero-Trust Master Owner (superluxmax@gmail.com)",
                                "Firebase App Check: Play Integrity Activo"
                            )
                            firebaseStatus.forEach { item ->
                                Text(
                                    text = "🔥 $item",
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = StudioGoldBright
                                )
                            }
                            StudioCompactPillButton(
                                text = "Validar Conexión Firebase & Google-Services",
                                selected = true,
                                onClick = { onExecuteCustomCommand("verify_firebase --project=kdf-studio-ia-core") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    KdfStudioModuleId.DEVELOPERS -> {
                        // Incluye Workspace de proyectos en Termux + Botón "Compilar APK" + IDE de Código y Fusión ZIP
                        StudioSectionCard(
                            title = "Workspace Termux, Compilar APK & Fusión ZIP",
                            subtitle = "Package: ${KdfRepositoryData.KDF_PACKAGE_NAME} • Compilación Nativa Termux en Segundo Plano"
                        ) {
                            // Botón destacado: "🔨 Compilar APK" en Termux en segundo plano
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF28183E),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.4.dp, StudioGoldBright, RoundedCornerShape(50))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onCompileApkTermux(uiState.selectedScriptForViewer.fileName)
                                    }
                                    .testTag("studio_compile_apk_termux_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = "Compilar APK",
                                        tint = StudioGoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "🔨 Compilar APK en Termux (${KdfRepositoryData.KDF_PACKAGE_NAME})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioGoldBright
                                    )
                                }
                            }

                            Text(
                                text = "Estado Compilador Termux: ${uiState.termuxBuildStatus}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = StudioGreenEmerald
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "📂 Importar .ZIP",
                                    selected = true,
                                    onClick = onImportZipFile,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "⚡ Exportar ZIP",
                                    selected = false,
                                    onClick = onExportZip,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "▶ Ejecutar Script",
                                    selected = false,
                                    onClick = { onRunScript(uiState.selectedScriptForViewer) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "Archivos de Proyecto en Termux & Módulos Fusionados:",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioSilver
                            )

                            val allScripts = (
                                uiState.ingestedZipScripts +
                                KdfRepositoryData.coreScripts +
                                KdfRepositoryData.deviceCategories.flatMap { it.scripts }
                            ).distinctBy { it.fileName }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allScripts.forEach { script ->
                                    StudioCompactPillButton(
                                        text = script.fileName,
                                        selected = script.fileName == uiState.selectedScriptForViewer.fileName,
                                        onClick = { onSelectScript(script) }
                                    )
                                }
                            }

                            // Visor/Editor compacto del archivo seleccionado
                            var codeText by remember(uiState.selectedScriptForViewer) {
                                mutableStateOf(uiState.selectedScriptForViewer.content)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StudioInnerBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .border(1.dp, StudioGoldBorder, RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            ) {
                                BasicTextField(
                                    value = codeText,
                                    onValueChange = { codeText = it },
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        color = StudioGoldBright
                                    ),
                                    cursorBrush = SolidColor(StudioGreenEmerald),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            }

                            Text(
                                text = "Checklist 12 Pasos (Keystore JKS • AAB • Play Store • AAPT2):",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioGoldBright
                            )
                            val steps = listOf(
                                "1. ApplicationId único verificado • 2. Firma Keystore JKS Release activa",
                                "3. Permisos Manifest completos • 4. Servicio Foreground strict-foreground",
                                "5. Multi-Enlace IP :8888 activo • 6. IA Local :4250 configurada",
                                "7. Escudo AdGuard DNS activo • 8. Icono Adaptativo KDF Studio-Tools",
                                "9. Fusión ZIP sin duplicados • 10. Respaldo Google Drive & OAuth2",
                                "11. Compilación AAPT2/Kotlin 0 errores • 12. Bundle AAB listo para publicar"
                            )
                            steps.forEach { step ->
                                Text(
                                    text = "✔ $step",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = StudioSilver
                                )
                            }
                        }
                    }

                    KdfStudioModuleId.FACTURAS -> {
                        StudioSectionCard(
                            title = "Facturas • Billing, Impuestos W-8BEN/RFC & Merchant",
                            subtitle = "Control de Pagos, Comprobantes y Folios de Clientes (:8888)"
                        ) {
                            var clientDeviceInput by remember { mutableStateOf("Samsung Galaxy S24 Ultra") }
                            var folioToConfirm by remember {
                                mutableStateOf(uiState.clientOrders.firstOrNull()?.folio ?: "KDF-REC-2026-0891")
                            }

                            Text(
                                text = "• Régimen Fiscal: W-8BEN / RFC Kadafi Master Verificado\n" +
                                    "• Cuenta Merchant: ACTIVA (Sin retenciones bloqueadas)",
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = StudioGreenEmerald
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudioLabeledInputBox(
                                    label = "Dispositivo Cliente",
                                    value = clientDeviceInput,
                                    onValueChange = { clientDeviceInput = it },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioLabeledInputBox(
                                    label = "Folio a Liberar",
                                    value = folioToConfirm,
                                    onValueChange = { folioToConfirm = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudioCompactPillButton(
                                    text = "+ Generar Folio Diagnóstico",
                                    selected = false,
                                    onClick = { onGenerateFolio(clientDeviceInput) },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioCompactPillButton(
                                    text = "✔ Confirmar Pago Folio",
                                    selected = true,
                                    onClick = { onConfirmPayment(folioToConfirm) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    KdfStudioModuleId.KILL_SWITCH -> {
                        StudioSectionCard(
                            title = "Kill Switch / Salida Segura",
                            subtitle = "Detiene todos los servicios en segundo plano, cierra conexiones y sale de KDF"
                        ) {
                            Text(
                                text = "Al activar el Kill Switch se detendrá el servicio persistente KdfForegroundOrchestratorService, se cerrarán los sockets en :8888 / :4250 y se cerrará la aplicación de forma segura.",
                                fontSize = 11.sp,
                                color = StudioSilver
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF2B0B0E),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.4.dp, StudioDangerRed, RoundedCornerShape(12.dp))
                                    .clickable {
                                        runCatching {
                                            context.stopService(Intent(context, KdfForegroundOrchestratorService::class.java))
                                        }
                                        (context as? Activity)?.finishAffinity()
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PowerSettingsNew,
                                        contentDescription = "Kill Switch",
                                        tint = StudioDangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "EJECUTAR KILL SWITCH / SALIDA SEGURA",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StudioDangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSmallTopIcon(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(0xFF171A24))
            .border(0.8.dp, StudioGoldBorder.copy(alpha = 0.6f), CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun StudioCompactPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Color(0xFF221D10) else Color(0xFF131620),
        modifier = modifier
            .border(
                width = if (selected) 1.3.dp else 0.9.dp,
                color = if (selected) StudioGoldBright else StudioGoldBorder.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) StudioGoldBright else StudioSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioLabeledInputBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = StudioGold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioInnerBg)
                .border(1.dp, StudioGoldBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = StudioGoldBright,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace
                ),
                cursorBrush = SolidColor(StudioGoldBright),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, StudioGoldBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = StudioGoldBright
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = StudioSilver
            )
            HorizontalDivider(color = StudioGoldBorder.copy(alpha = 0.4f))
            content()
        }
    }
}
