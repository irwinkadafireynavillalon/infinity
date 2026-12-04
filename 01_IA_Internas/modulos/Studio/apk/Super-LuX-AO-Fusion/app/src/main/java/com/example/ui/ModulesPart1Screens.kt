package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.KdfAgentHubEngine
import com.example.ui.theme.*

// =============================================================================
// 1. MÓDULO GEMINI GEMA (AGENTE AUTÓNOMO)
// =============================================================================
@Composable
fun GeminiGemaAgentScreen() {
    val context = LocalContext.current
    var promptInput by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf(KdfAgentHubEngine.selectedGeminiModel) }
    var autoPublishMode by remember { mutableStateOf(KdfAgentHubEngine.agentAutonomousMode) }
    var autoFixErrors by remember { mutableStateOf(KdfAgentHubEngine.agentAutoFixPublishErrors) }
    var activeGemaProfile by remember {
        mutableStateOf(
            KdfAgentHubEngine.gemasList.firstOrNull { it.id == KdfAgentHubEngine.activeGemaId }
                ?: KdfAgentHubEngine.gemasList.firstOrNull()
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Panel Maestro del Orquestador KDF-Studio (:8888 / Puerto IA :4250 / 5 Funciones)
        item {
            KdfOrchestratorMasterPanel()
        }

        // Tarjeta Cabecera Agente
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MetallicGold.copy(alpha = 0.2f))
                                .border(1.dp, MetallicGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Agente Gemini Gema · Subida & Cloud Master",
                                color = MetallicGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(KdfAgentHubEngine.agentGlobalStatus, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(
                            color = NeonGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, NeonGreen)
                        ) {
                            Text(
                                "AGENTE ACTIVO",
                                color = NeonGreen,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selector rápido de Gemas creadas
                    Text("Gema / Rol del Agente:", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KdfAgentHubEngine.gemasList.forEach { gema ->
                            val isSelected = activeGemaProfile?.id == gema.id
                            OutlinedButton(
                                onClick = {
                                    activeGemaProfile = gema
                                    selectedModel = gema.model
                                    KdfAgentHubEngine.activeGemaId = gema.id
                                    KdfAgentHubEngine.selectedGeminiModel = gema.model
                                    KdfAgentHubEngine.saveAll(context)
                                    Toast.makeText(context, "Gema seleccionada: ${gema.name}", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (isSelected) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isSelected) MetallicGold else SilverPlata,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(gema.name, color = if (isSelected) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = autoPublishMode,
                                onCheckedChange = {
                                    autoPublishMode = it
                                    KdfAgentHubEngine.agentAutonomousMode = it
                                    KdfAgentHubEngine.saveAll(context)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MetallicGold, checkmarkColor = Color.Black)
                            )
                            Text("Orquestación Autónoma", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = autoFixErrors,
                                onCheckedChange = {
                                    autoFixErrors = it
                                    KdfAgentHubEngine.agentAutoFixPublishErrors = it
                                    KdfAgentHubEngine.saveAll(context)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MetallicGold, checkmarkColor = Color.Black)
                            )
                            Text("Auto-Reparar Errores Play", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Acciones Rápidas Autónomas del Agente ("Auto-Configurar Todo para Subir App")
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Ejecución Autónoma del Agente para Subir Apps:",
                        color = MetallicGold,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val msg = KdfAgentHubEngine.runAutonomousPublishPreparation(context)
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Configurar 12 Requisitos", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfAgentHubEngine.regenerateSigningKeystoreAndHashes(
                                    context,
                                    KdfAgentHubEngine.keystoreAlias,
                                    KdfAgentHubEngine.devApplicationId
                                )
                                Toast.makeText(context, "Keystore JKS, SHA-1 y SHA-256 regenerados y vinculados a Firebase/GCP", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generar Keystore JKS + SHA", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Prompt de Instrucción / Consola de Comandos
        item {
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Escribe una instrucción para el Agente (ej: 'Configura mi app para Google Play con Firebase, OAuth y Target SDK 35')...")
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MetallicGold,
                    unfocusedBorderColor = SilverPlata.copy(alpha = 0.5f),
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (promptInput.isNotBlank()) {
                                val gemaName = activeGemaProfile?.name ?: "Gemini Gema"
                                KdfAgentHubEngine.logAgentAction("Agente Gema", "Instrucción Ejecutada ($gemaName)", promptInput)
                                KdfAgentHubEngine.saveAll(context)
                                Toast.makeText(
                                    context,
                                    "Agente [$gemaName] procesó: '$promptInput'. Módulos sincronizados.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                promptInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = MetallicGold)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            )
        }

        // Logs de Actividad del Agente
        item {
            Text(
                "Historial de Acciones y Auditoría del Agente (${KdfAgentHubEngine.agentActionLogs.size}):",
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        items(KdfAgentHubEngine.agentActionLogs) { log ->
            Surface(
                color = SurfaceCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("[${log.timestamp}]", color = SilverPlata, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(log.module, color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(log.title, color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(log.details, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Surface(
                        color = NeonGreen.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            log.status,
                            color = NeonGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// 2. MÓDULO GOOGLE CLOUD (APIS, IAM & SERVICE ACCOUNTS)
// =============================================================================
@Composable
fun GoogleCloudModuleScreen() {
    val context = LocalContext.current
    var projectIdInput by remember { mutableStateOf(KdfAgentHubEngine.gcpProjectId) }
    var projectNumberInput by remember { mutableStateOf(KdfAgentHubEngine.gcpProjectNumber) }
    var regionInput by remember { mutableStateOf(KdfAgentHubEngine.gcpRegion) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera Google Cloud
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Google Cloud Platform (GCP)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                "Consola GCP, Proyecto, APIs Habilitadas y Service Accounts para CI/CD",
                                style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                            )
                        }
                    }
                }
            }
        }

        // ID Proyecto Cloud & Service Account
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = projectIdInput,
                            onValueChange = { projectIdInput = it },
                            label = { Text("GCP Project ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = projectNumberInput,
                            onValueChange = { projectNumberInput = it },
                            label = { Text("Project Number") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = regionInput,
                        onValueChange = { regionInput = it },
                        label = { Text("Región Cloud (ej: us-east1)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                KdfAgentHubEngine.gcpProjectId = projectIdInput
                                KdfAgentHubEngine.gcpProjectNumber = projectNumberInput
                                KdfAgentHubEngine.gcpRegion = regionInput
                                KdfAgentHubEngine.saveAll(context)
                                KdfAgentHubEngine.logAgentAction("Google Cloud", "Proyecto GCP Actualizado", "Project: $projectIdInput ($regionInput)")
                                Toast.makeText(context, "Parámetros GCP Guardados", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Text("Guardar Proyecto GCP", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfAgentHubEngine.gcpProjectId = projectIdInput
                                KdfAgentHubEngine.gcpProjectNumber = projectNumberInput
                                KdfAgentHubEngine.gcpRegion = regionInput
                                KdfAgentHubEngine.saveAll(context)
                                val jsonKey = KdfAgentHubEngine.generateGcpServiceAccountJson()
                                KdfAgentHubEngine.exportAndShareTextFile(context, "service-account-play-publisher.json", jsonKey, "Service Account JSON GCP")
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar Key JSON", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Estado de APIs GCP
        item {
            Text(
                "APIs de Google Cloud Habilitadas para Subir Apps & IA:",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        items(KdfAgentHubEngine.cloudApis) { api ->
            Surface(
                color = SurfaceCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, if (api.isEnabled) MetallicGold.copy(alpha = 0.5f) else Color.Gray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (api.isEnabled) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (api.isEnabled) NeonGreen else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(api.name, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text(api.serviceName, color = SilverPlata, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Switch(
                        checked = api.isEnabled,
                        onCheckedChange = { isChecked ->
                            val index = KdfAgentHubEngine.cloudApis.indexOf(api)
                            if (index >= 0) {
                                KdfAgentHubEngine.cloudApis[index] = api.copy(isEnabled = isChecked)
                                KdfAgentHubEngine.saveAll(context)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                    )
                }
            }
        }
    }
}

// =============================================================================
// 4. MÓDULO FIREBASE (CONFIGURACIÓN, AUTH, RULES & APP CHECK)
// =============================================================================
@Composable
fun FirebaseModuleScreen() {
    val context = LocalContext.current
    var firebaseProject by remember { mutableStateOf(KdfAgentHubEngine.firebaseProjectId) }
    var firebaseAppIdInput by remember { mutableStateOf(KdfAgentHubEngine.firebaseAppId) }

    var authEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseAuthGoogleEnabled) }
    var firestoreEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseFirestoreEnabled) }
    var appCheckEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseAppCheckPlayIntegrity) }
    var crashlyticsEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseCrashlyticsEnabled) }
    var fcmEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseFcmEnabled) }
    var remoteConfigEnabled by remember { mutableStateOf(KdfAgentHubEngine.firebaseRemoteConfigEnabled) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera Firebase
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Firebase Console & Backend Producción",
                                color = MetallicGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "google-services.json, Auth Credential Manager, Firestore Rules y App Check",
                                color = SilverPlata,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Visor & Generador de google-services.json
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Identificadores y Certificados Registrados en Firebase:",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firebaseProject,
                            onValueChange = {
                                firebaseProject = it
                                KdfAgentHubEngine.firebaseProjectId = it
                            },
                            label = { Text("Firebase Project ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = firebaseAppIdInput,
                            onValueChange = {
                                firebaseAppIdInput = it
                                KdfAgentHubEngine.firebaseAppId = it
                            },
                            label = { Text("Mobile SDK App ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SHA-1: ${KdfAgentHubEngine.sha1Fingerprint}", color = MetallicGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text("SHA-256: ${KdfAgentHubEngine.sha256Fingerprint.take(35)}...", color = SilverPlata, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "Firebase SHA",
                                        "SHA-1: ${KdfAgentHubEngine.sha1Fingerprint}\nSHA-256: ${KdfAgentHubEngine.sha256Fingerprint}"
                                    )
                                )
                                Toast.makeText(context, "Huellas SHA-1 y SHA-256 copiadas al portapapeles", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar SHA", tint = MetallicGold, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                KdfAgentHubEngine.firebaseProjectId = firebaseProject
                                KdfAgentHubEngine.firebaseAppId = firebaseAppIdInput
                                KdfAgentHubEngine.saveAll(context)
                                val json = KdfAgentHubEngine.generateGoogleServicesJson()
                                KdfAgentHubEngine.exportAndShareTextFile(context, "google-services.json", json, "google-services.json Firebase")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("google-services.json", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfAgentHubEngine.firebaseProjectId = firebaseProject
                                KdfAgentHubEngine.firebaseAppId = firebaseAppIdInput
                                KdfAgentHubEngine.saveAll(context)
                                val rules = KdfAgentHubEngine.generateFirestoreRules()
                                KdfAgentHubEngine.exportAndShareTextFile(context, "firestore.rules", rules, "firestore.rules Zero Trust")
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar firestore.rules", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Módulos Firebase Habilitados
        item {
            Text(
                "Servicios de Firebase Configurados para la Aplicación:",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        val servicesList = listOf(
            Triple("Google Auth (Credential Manager)", authEnabled) { v: Boolean ->
                authEnabled = v
                KdfAgentHubEngine.firebaseAuthGoogleEnabled = v
                KdfAgentHubEngine.saveAll(context)
            } to "Inicio de sesión seguro obligatorio con Google Sign-In",
            Triple("Cloud Firestore Zero-Trust", firestoreEnabled) { v: Boolean ->
                firestoreEnabled = v
                KdfAgentHubEngine.firebaseFirestoreEnabled = v
                KdfAgentHubEngine.saveAll(context)
            } to "Base de datos remota con reglas de seguridad por usuario",
            Triple("App Check (Play Integrity API)", appCheckEnabled) { v: Boolean ->
                appCheckEnabled = v
                KdfAgentHubEngine.firebaseAppCheckPlayIntegrity = v
                KdfAgentHubEngine.saveAll(context)
            } to "Protección contra bots y llamadas de API no autorizadas",
            Triple("Crashlytics & Performance Analytics", crashlyticsEnabled) { v: Boolean ->
                crashlyticsEnabled = v
                KdfAgentHubEngine.firebaseCrashlyticsEnabled = v
                KdfAgentHubEngine.saveAll(context)
            } to "Monitoreo automático de estabilidad y cierres en Play Console",
            Triple("Cloud Messaging (FCM Push)", fcmEnabled) { v: Boolean ->
                fcmEnabled = v
                KdfAgentHubEngine.firebaseFcmEnabled = v
                KdfAgentHubEngine.saveAll(context)
            } to "Envío de alertas y notificaciones push en segundo plano",
            Triple("Remote Config", remoteConfigEnabled) { v: Boolean ->
                remoteConfigEnabled = v
                KdfAgentHubEngine.firebaseRemoteConfigEnabled = v
                KdfAgentHubEngine.saveAll(context)
            } to "Control remoto de parámetros sin necesidad de subir nuevo AAB"
        )

        items(servicesList) { (triple, desc) ->
            val (title, isEnabled, onToggle) = triple
            Surface(
                color = SurfaceCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, if (isEnabled) MetallicGold.copy(alpha = 0.5f) else Color.Gray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isEnabled) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (isEnabled) NeonGreen else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text(desc, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                    )
                }
            }
        }
    }
}
