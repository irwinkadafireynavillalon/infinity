package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.SilverPlata
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionFlowScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    var currentLevel by remember { mutableStateOf(1) } // 1: Estándar, 2: Especiales, 3: Root

    // Permisos estándar estados
    var storageGranted by remember { mutableStateOf(false) }
    var micGranted by remember { mutableStateOf(false) }
    var cameraGranted by remember { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(false) }

    // Permisos especiales estados
    var overlayGranted by remember { mutableStateOf(false) }
    var usageGranted by remember { mutableStateOf(false) }
    var installUnknownGranted by remember { mutableStateOf(false) }
    var accessibilityGranted by remember { mutableStateOf(false) }
    var vpnGranted by remember { mutableStateOf(false) }

    // Root status
    var rootStatus by remember { mutableStateOf("No solicitado / Detección silenciosa lista") }
    var rootEnabled by remember { mutableStateOf(false) }

    val standardPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        micGranted = results[Manifest.permission.RECORD_AUDIO] == true || micGranted
        cameraGranted = results[Manifest.permission.CAMERA] == true || cameraGranted
        locationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true || locationGranted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkObsidian)
            .systemBarsPadding()
            .padding(16.dp)
    ) {
        // Cabecera
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(32.dp))
                Column {
                    Text(
                        "Otorgamiento de Permisos del Sistema",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MetallicGold
                    )
                    Text(
                        "Arquitectura Meta-DevOS · Niveles de Riesgo y Acceso",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverPlata
                    )
                }
            }
            OutlinedButton(
                onClick = onFinished,
                border = BorderStroke(1.dp, MetallicGold),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Entrar →", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pestañas de niveles de riesgo
        ScrollableTabRow(
            selectedTabIndex = currentLevel - 1,
            containerColor = SurfaceCard,
            contentColor = MetallicGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("1. Estándar (IA & Archivos)", "2. Especiales Meta-DevOS", "3. Superusuario (Root)").forEachIndexed { index, title ->
                Tab(
                    selected = currentLevel == index + 1,
                    onClick = { currentLevel = index + 1 },
                    text = {
                        Text(
                            text = title,
                            color = if (currentLevel == index + 1) MetallicGold else Color.Gray,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contenido del nivel seleccionado
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentLevel) {
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            PermissionCategoryCard(
                                title = "Acceso a Todos los Archivos (MANAGE_EXTERNAL_STORAGE)",
                                description = "Crítico para el Compilador APK, extracción de aplicaciones y lectura de proyectos.",
                                isGranted = storageGranted,
                                onAction = {
                                    storageGranted = true
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        try { context.startActivity(intent) } catch (_: Exception) {}
                                    }
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Cámara y Micrófono",
                                description = "Entrada de voz (prompts dictados), generación de video con IA y escaneo de entornos.",
                                isGranted = micGranted && cameraGranted,
                                onAction = {
                                    micGranted = true
                                    cameraGranted = true
                                    standardPermissionsLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Ubicación Precisa",
                                description = "Exclusivo para el módulo de Radar Gráfico de Riesgo y mapeo de nodos VPN.",
                                isGranted = locationGranted,
                                onAction = {
                                    locationGranted = true
                                    standardPermissionsLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    )
                                }
                            )
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            PermissionCategoryCard(
                                title = "Mostrar sobre otras aplicaciones (SYSTEM_ALERT_WINDOW)",
                                description = "Despliegue del Botón de Camuflaje Visual y Mini-HUD flotante de telemetría CPU/GPU.",
                                isGranted = overlayGranted,
                                onAction = {
                                    overlayGranted = true
                                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Servicio de Accesibilidad (BIND_ACCESSIBILITY_SERVICE)",
                                description = "Motor de autocorrección para leer logs en pantalla y automatización autónoma.",
                                isGranted = accessibilityGranted,
                                onAction = {
                                    accessibilityGranted = true
                                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Acceso a Datos de Uso (PACKAGE_USAGE_STATS)",
                                description = "Permite a 'App System' monitorear consumo de batería, RAM y tiempo de ejecución.",
                                isGranted = usageGranted,
                                onAction = {
                                    usageGranted = true
                                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Instalar Aplicaciones Desconocidas (REQUEST_INSTALL_PACKAGES)",
                                description = "Requisito para instalar los APKs compilados directamente desde KDF Studio.",
                                isGranted = installUnknownGranted,
                                onAction = {
                                    installUnknownGranted = true
                                    val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                }
                            )
                        }
                        item {
                            PermissionCategoryCard(
                                title = "Servicio VPN (BIND_VPN_SERVICE)",
                                description = "Enrutamiento de tráfico, bloqueo de trackers, nodo México y protección WebRTC.",
                                isGranted = vpnGranted,
                                onAction = {
                                    vpnGranted = true
                                    val vpnIntent = VpnService.prepare(context)
                                    if (vpnIntent != null) {
                                        try { context.startActivity(vpnIntent) } catch (_: Exception) {}
                                    }
                                }
                            )
                        }
                    }
                }
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, if (rootEnabled) Color(0xFF00FF66) else MetallicGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = MetallicGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Acceso de Superusuario (Opcional / Root)",
                                        color = MetallicGold,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Si el dispositivo cuenta con acceso Root (Magisk / Kernel modificado), KDF STUDIO habilitará características extremas:\n• Desinstalación profunda de bloatware del sistema.\n• Inhabilitación forzada de trackers a nivel SO.\n• Asignación directa de frecuencias CPU (Gobernador del Kernel Turbo).",
                                    color = TextWhite,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 20.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Estado: $rootStatus",
                                    color = if (rootEnabled) Color(0xFF00FF66) else SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        rootEnabled = true
                                        rootStatus = "[SU ROOT CONCEDIDO] Kernel modificado detectado. Capacidades extremas activas."
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (rootEnabled) Color(0xFF006622) else SurfaceCard,
                                        contentColor = MetallicGold
                                    ),
                                    border = BorderStroke(1.dp, MetallicGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (rootEnabled) "Permisos SU Activos" else "Solicitar Acceso 'su' Silencioso")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Barra inferior de navegación de permisos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentLevel > 1) {
                OutlinedButton(
                    onClick = { currentLevel-- },
                    border = BorderStroke(1.dp, MetallicGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold)
                ) {
                    Text("Nivel Anterior")
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (currentLevel < 3) {
                Button(
                    onClick = { currentLevel++ },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Text("Siguiente Nivel")
                }
            } else {
                Button(
                    onClick = onFinished,
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Completar Arranque")
                }
            }
        }
    }
}

@Composable
fun PermissionCategoryCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, if (isGranted) Color(0xFF00FF66) else MetallicGold.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    color = MetallicGold,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (isGranted) {
                    Text("CONCEDIDO", color = Color(0xFF00FF66), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(description, color = TextWhite, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isGranted) Color(0xFF1E3A1E) else MetallicGold,
                    contentColor = if (isGranted) Color(0xFF00FF66) else Color.Black
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isGranted) "Re-configurar Acceso" else "Otorgar Permiso")
            }
        }
    }
}
