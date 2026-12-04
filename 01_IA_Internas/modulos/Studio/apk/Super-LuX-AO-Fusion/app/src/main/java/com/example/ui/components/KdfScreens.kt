package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.R
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.KdfUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KdfHeroTelemetryHeader(
    uiState: KdfUiState,
    onCycleConnectionMode: (ConnectionMode) -> Unit,
    onOpenThemeSelector: () -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onVerifyPermissions: () -> Unit,
    onExportZip: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(22.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(kdfColors.headerBrush)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.kdf_logo),
                            contentDescription = "Logo KDF Studio IA",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "KDF-TOOLS COMPLETA",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.0.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = MewtwoPurpleDeep,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.border(1.dp, MewtwoPurpleBright, RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = "KADAFI PRIVADA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KdfGoldLight,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "X-KDF-App: ${KdfRepositoryData.KDF_APP_ID} • Token Maestro Activo",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSilverBright
                            )
                            Text(
                                text = "DNS: ${KdfRepositoryData.ADGUARD_DNS_PRIMARY} • IA :${KdfRepositoryData.INTERNAL_AI_PORT} (${uiState.activeLocalAiModelId})",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfGold
                            )
                            Text(
                                text = "Tema: ${uiState.selectedTheme.title} (Toca para cambiar)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.clickable { onOpenThemeSelector() }
                            )
                        }
                    }
                }

                // Multi-Link Network Status & Auto-TTS Header Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KdfBlack.copy(alpha = 0.78f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KdfGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = onOpenNetworkConfig,
                            onLongClick = onOpenNetworkConfig
                        )
                        .testTag("network_status_indicator")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Router,
                                    contentDescription = "Red Multi-Enlace",
                                    tint = KdfGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ORQUESTADOR: ${uiState.activeNetworkLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KdfGold
                                )
                            }
                            Text(
                                text = "${uiState.activeNetworkUrl} (IP Numérica Exclusiva :8888)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSilverBright
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "🔊 Voz",
                                style = MaterialTheme.typography.labelSmall,
                                color = KdfWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = uiState.autoTtsEnabled,
                                onCheckedChange = onToggleAutoTts,
                                modifier = Modifier.testTag("auto_tts_switch")
                            )
                        }
                    }
                }

                // Telemetry Badge Row (Section 4 Spec: "Modo seguro activo / Desbloqueado")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KdfBlack.copy(alpha = 0.76f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (uiState.isSafeModeActive) KdfGold else MewtwoPurpleBright.copy(alpha = 0.7f),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.isSafeModeActive) KdfGold else KdfSuccess)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.isSafeModeActive) {
                                        "ESTADO: MODO SEGURO ACTIVO / DESBLOQUEADO"
                                    } else {
                                        "TELEMETRÍA: ${uiState.connectionMode.badgeText}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.isSafeModeActive) KdfGold else KdfWhite
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ConnectionMode.entries.forEach { mode ->
                                val selected = uiState.connectionMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onCycleConnectionMode(mode) },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = KdfBlack,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = KdfSilver
                                    )
                                )
                            }
                        }
                    }
                }

                // Quick Action Metallic Gold & Silver Buttons Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KdfSilverGoldButton(
                        text = "Verificar Permisos",
                        icon = Icons.Default.VerifiedUser,
                        onClick = onVerifyPermissions,
                        height = 42.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_permissions_btn")
                    )
                    KdfGoldSilverButton(
                        text = "Generar kdf-tool.zip",
                        icon = Icons.Default.FolderZip,
                        onClick = onExportZip,
                        height = 42.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_kdf_zip_btn")
                    )
                }
            }
        }
    }
}

@Composable
fun MaintenanceDashboardTab(
    uiState: KdfUiState,
    onSelectCategory: (DeviceCategory) -> Unit,
    onSelectBrand: (String) -> Unit,
    onSelectProcessor: (String) -> Unit,
    onRunCategoryScript: (ScriptModule) -> Unit,
    onRunReloadRunSh: () -> Unit,
    onOpenLogoPreview: () -> Unit,
    onTriggerOperation: (UtilityOperation) -> Unit,
    onInspectScript: (String) -> Unit,
    onOpenThemeSelector: () -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onCycleConnectionMode: (ConnectionMode) -> Unit,
    onVerifyPermissions: () -> Unit,
    onExportZip: () -> Unit,
    onSelectFunc3Platform: (String) -> Unit,
    onSelectFunc3Operation: (Func3RepairOperation) -> Unit,
    onUpdateFunc3Command: (String) -> Unit,
    onExecuteFunc3: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // 1. HERO CARD CON TACÓMETRO CIRCULAR HUD, LOGO PNG Y 3 CAJAS DE TELEMETRÍA (RAM, STORAGE, TEMP)
        item {
            KdfLuxuryHeroCard(
                uiState = uiState,
                onOpenLogoPreview = onOpenLogoPreview,
                onOpenNetworkConfig = onOpenNetworkConfig
            )
        }

        // 2. SIDEBAR KDF-LUX & RECARGA ./RUN.SH
        item {
            KdfRunShReloadCard(
                onRunReloadScript = onRunReloadRunSh
            )
        }

        // 3. SIDEBAR -> MÓDULOS POR DISPOSITIVO (6 CATEGORÍAS EN CUADRÍCULA 2x3 CON ANILLOS ORO/PLATA)
        item {
            KdfSixCategoriesMatrixCard(
                categories = KdfRepositoryData.deviceCategories,
                selectedCategory = uiState.selectedCategory,
                onSelectCategory = onSelectCategory
            )
        }

        // 4. MATRIZ ACTIVA: SMARTPHONES (O CATEGORÍA ACTIVA) CON CHIPS Y SCRIPTS EN PÍLDORA DORADA
        item {
            KdfActiveMatrixCategoryCard(
                uiState = uiState,
                onSelectBrand = onSelectBrand,
                onSelectProcessor = onSelectProcessor,
                onRunCategoryScript = onRunCategoryScript
            )
        }

        // 5. ENCABEZADO: 🛠 HERRAMIENTAS DE MANTENIMIENTO & UTILIDAD (5 Módulos Universales)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF110F1C),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.8.dp, Color(0xFFD8B14A), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🛠 HERRAMIENTAS DE MANTENIMIENTO & UTILIDAD",
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = KdfGold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "5 Módulos Universales",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = KdfGoldLight
                        )
                    }
                    KdfLuxuryCircuitDivider()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "Verificar Permisos",
                            icon = Icons.Default.VerifiedUser,
                            onClick = onVerifyPermissions,
                            height = 40.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("verify_permissions_btn")
                        )
                        KdfGoldSilverButton(
                            text = "Generar kdf-tool.zip",
                            icon = Icons.Default.FolderZip,
                            onClick = onExportZip,
                            height = 40.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_kdf_zip_btn")
                        )
                    }
                }
            }
        }

        // Las 5 Herramientas Universales con acabado Luxury Oro/Plata
        items(KdfRepositoryData.utilityOperations, key = { it.id }) { op ->
            LuxuryOperationCard(
                operation = op,
                onExecute = { onTriggerOperation(op) },
                onViewScript = { onInspectScript(op.scriptPath) }
            )
        }

        // FUNCIÓN 3 DEL SERVIDOR: LABORATORIO DE REPARACIÓN Y DIAGNÓSTICO POR USB (SIN RESTRICCIONES)
        item {
            Func3UsbRepairLaboratoryCard(
                uiState = uiState,
                onSelectPlatform = onSelectFunc3Platform,
                onSelectOperation = onSelectFunc3Operation,
                onUpdateCommand = onUpdateFunc3Command,
                onExecuteFunc3 = onExecuteFunc3
            )
        }

        // Live Terminal Mini-Feed
        if (uiState.consoleLogs.isNotEmpty()) {
            item {
                val latest = uiState.consoleLogs.first()
                Card(
                    colors = CardDefaults.cardColors(containerColor = KdfBlack),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    SelectionContainer {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ÚLTIMA SALIDA DE CONSOLA (${latest.module})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KdfGold
                                )
                                Text(
                                    text = latest.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfSilver
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$ ${latest.command}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MewtwoPurpleBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            latest.outputLines.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfSilverBright,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationCardItem(
    operation: UtilityOperation,
    onExecute: () -> Unit,
    onViewScript: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    val isBootloader = operation.categoryTag == "Bootloader"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                brush = kdfColors.cardBorderBrush,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("op_card_${operation.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isBootloader) MewtwoPurpleDeep else KdfBlack,
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = operationIcon(operation.id),
                                contentDescription = operation.visibleName,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = operation.visibleName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KdfWhite
                        )
                        Text(
                            text = "ID: ${operation.internalName} • ${operation.scriptPath}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isBootloader) MewtwoPurpleDeep else KdfBlack,
                    modifier = Modifier.border(
                        1.dp,
                        if (isBootloader) MewtwoPurpleBright else KdfSilverMetallic,
                        RoundedCornerShape(8.dp)
                    )
                ) {
                    Text(
                        text = operation.categoryTag.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isBootloader) MewtwoPurpleBright else KdfSilverBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            SelectionContainer {
                Text(
                    text = operation.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KdfSilverBright
                )
            }

            Surface(
                color = KdfBlack.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Config: ${operation.configKey}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = KdfSilver
                    )
                    Text(
                        text = "Permisos: ${operation.requiredPermissions}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KdfSilverGoldButton(
                    text = "Ver Script .sh",
                    icon = Icons.Default.Code,
                    onClick = onViewScript,
                    modifier = Modifier.weight(1f)
                )

                KdfGoldSilverButton(
                    text = "Ejecutar",
                    icon = Icons.Default.PlayArrow,
                    onClick = onExecute,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("execute_btn_${operation.id}")
                )
            }
        }
    }
}

@Composable
fun DeviceModulesAndTelemetryTab(
    uiState: KdfUiState,
    onSelectCategory: (DeviceCategory) -> Unit,
    onRunCategoryScript: (ScriptModule) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onFetchCatalog: () -> Unit,
    onGenerateFolio: (String) -> Unit,
    onConfirmPayment: (String) -> Unit,
    onRunFunc2AiService: (String) -> Unit,
    onSyncFunc4Accounts: (String) -> Unit,
    onVerifyFunc5AndDns: () -> Unit
) {
    val kdfColors = LocalKdfColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            val tel = uiState.deviceTelemetry
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Telemetría Hardware en Tiempo Real",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KdfWhite
                                )
                                Text(
                                    text = "Lectura directa del dispositivo Android",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KdfSilver
                                )
                            }
                        }
                        IconButton(onClick = onRefreshTelemetry) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar telemetría", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (tel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TelemetryMetricBox(
                                label = "Dispositivo",
                                value = "${tel.manufacturer} ${tel.model}",
                                sub = "Board: ${tel.board}",
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryMetricBox(
                                label = "Android / ABI",
                                value = "Android ${tel.androidVersion} (API ${tel.sdkInt})",
                                sub = "ABI: ${tel.socAbi}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TelemetryMetricBox(
                                label = "Memoria RAM",
                                value = "${tel.availableRamMb} / ${tel.totalRamMb} MB",
                                sub = "Batería: ${tel.batteryLevel}%",
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryMetricBox(
                                label = "Almacenamiento / Boot",
                                value = "${"%.1f".format(tel.freeStorageGb)} / ${"%.1f".format(tel.totalStorageGb)} GB",
                                sub = "Boot: ${tel.bootloader}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // FUNCIONES 1, 2, 4 Y 5 DEL SERVIDOR (:8888) + ESCUDO DNS ADGUARD
        item {
            ServerFunctionsControlSection(
                uiState = uiState,
                onFetchCatalog = onFetchCatalog,
                onGenerateFolio = onGenerateFolio,
                onConfirmPayment = onConfirmPayment,
                onRunFunc2AiService = onRunFunc2AiService,
                onSyncFunc4Accounts = onSyncFunc4Accounts,
                onVerifyFunc5AndDns = onVerifyFunc5AndDns
            )
        }

        item {
            Text(
                text = "📦 6 Módulos de Dispositivo KDF-LuX",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(KdfRepositoryData.deviceCategories, key = { it.id }) { category ->
            val isSelected = category.id == uiState.selectedCategory.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MewtwoPurpleDark else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else KdfSilverDark.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelectCategory(category) }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = categoryIcon(category.id),
                                contentDescription = category.name,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KdfWhite
                                )
                                Text(
                                    text = "ID interno: ${category.id} • ${category.configPath}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (isSelected) {
                            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = KdfBlack) {
                                Text("ACTIVO", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }

                    Text(
                        text = category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KdfSilverBright
                    )

                    Text(
                        text = "Marcas soportadas: ${category.brands.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KdfSilver
                    )
                    Text(
                        text = "SoCs / Procesadores: ${category.processors.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    HorizontalDivider(color = KdfSilverDark.copy(alpha = 0.3f))

                    category.scripts.forEach { script ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = script.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KdfWhite
                                )
                                Text(
                                    text = script.path,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfSilver
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            KdfGoldSilverButton(
                                text = "Ejecutar",
                                icon = Icons.Default.Terminal,
                                onClick = { onRunCategoryScript(script) },
                                height = 40.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = KdfBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, KdfSilverDark.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = KdfSilver)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = KdfSilverBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScriptsAndYamlStudioTab(
    uiState: KdfUiState,
    onSelectScript: (ScriptModule) -> Unit,
    onRunScript: (ScriptModule) -> Unit,
    onSelectConfigIndex: (Int) -> Unit,
    onSaveYaml: (Int, String) -> Unit,
    onExportZip: () -> Unit
) {
    val context = LocalContext.current
    val currentYamlContent = when (uiState.selectedConfigIndex) {
        1 -> uiState.editableDeviceModulesYaml
        2 -> uiState.editableOperationsYaml
        else -> uiState.editableCategoriesYaml
    }
    var yamlDraft by remember(uiState.selectedConfigIndex, currentYamlContent) {
        mutableStateOf(currentYamlContent)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, LocalKdfColors.current.cardBorderBrush, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "📦 Empaquetador Oficial kdf-tool.zip (KDF-LuX)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Empaqueta run.sh + todos los scripts ejecutables (scripts/*.sh) + los 3 archivos YAML (categories.yaml, device_modules.yaml, operations.yaml) + logs/ en un archivo ZIP real.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KdfSilverBright
                    )
                    if (uiState.lastGeneratedZipPath != null) {
                        SelectionContainer {
                            Text(
                                text = "Último paquete generado: ${uiState.lastGeneratedZipPath} (${uiState.lastGeneratedZipSizeKb} KB)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSuccess
                            )
                        }
                    }
                    KdfGoldSilverButton(
                        text = "Construir y Exportar kdf-tool.zip Ahora",
                        icon = Icons.Default.FolderZip,
                        onClick = onExportZip,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Text(
                text = "📜 KDF-LuX/scripts/ (Scripts Ejecutables .sh)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allScripts = KdfRepositoryData.coreScripts + KdfRepositoryData.deviceCategories.flatMap { it.scripts }
                allScripts.distinctBy { it.fileName }.forEach { script ->
                    val selected = script.fileName == uiState.selectedScriptForViewer.fileName
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectScript(script) },
                        label = {
                            Text(
                                text = script.fileName,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = KdfBlack
                        )
                    )
                }
            }
        }

        item {
            val activeScript = uiState.selectedScriptForViewer
            Card(
                colors = CardDefaults.cardColors(containerColor = KdfBlack),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = activeScript.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${activeScript.path} • chmod +x • Permisos: ${activeScript.permissions}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = KdfSilver
                    )

                    Surface(
                        color = Color(0xFF0D0C14),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, KdfSilverDark.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        SelectionContainer {
                            Text(
                                text = activeScript.content,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSilverBright,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "📋 Copiar",
                            icon = Icons.Default.ContentCopy,
                            onClick = { copyToClipboard(context, activeScript.fileName, activeScript.content) },
                            modifier = Modifier.weight(1f)
                        )
                        KdfSilverGoldButton(
                            text = "📤 Compartir",
                            icon = Icons.Default.Share,
                            onClick = { sharePlainText(context, activeScript.title, activeScript.content) },
                            modifier = Modifier.weight(1f)
                        )
                        KdfGoldSilverButton(
                            text = "Ejecutar",
                            icon = Icons.Default.PlayArrow,
                            onClick = { onRunScript(activeScript) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Editable Config Files (C1: categories.yaml, C2: device_modules.yaml, C3: operations.yaml)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "⚙️ Configuración KDF-LuX (config/*.yaml)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = KdfWhite
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "C1: categories.yaml",
                            1 to "C2: device_modules.yaml",
                            2 to "C3: operations.yaml"
                        ).forEach { (idx, name) ->
                            FilterChip(
                                selected = uiState.selectedConfigIndex == idx,
                                onClick = { onSelectConfigIndex(idx) },
                                label = { Text(name, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = yamlDraft,
                        onValueChange = { yamlDraft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 360.dp),
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = KdfSilverBright
                        )
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "📋 Copiar YAML",
                            icon = Icons.Default.ContentCopy,
                            onClick = { copyToClipboard(context, "kdf_config.yaml", yamlDraft) },
                            modifier = Modifier.weight(1f)
                        )
                        KdfGoldSilverButton(
                            text = "Guardar YAML",
                            icon = Icons.Default.Save,
                            onClick = { onSaveYaml(uiState.selectedConfigIndex, yamlDraft) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleAndArchitectureTab(
    uiState: KdfUiState,
    voiceRecognizedDraft: String,
    onConsumeVoiceDraft: () -> Unit,
    onExecuteCustomCommand: (String) -> Unit,
    onAskDiagnosticAi: (String) -> Unit,
    onSelectLocalAiModel: (String) -> Unit,
    onQueryOrchestratorModels: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onClearAttachedFile: () -> Unit,
    onStartVoiceRecognition: () -> Unit,
    onSpeakText: (String) -> Unit,
    onExportConversation: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    var cmdInput by remember { mutableStateOf("getprop ro.product.model") }
    var aiPromptInput by remember { mutableStateOf("") }

    LaunchedEffect(voiceRecognizedDraft) {
        if (voiceRecognizedDraft.isNotBlank()) {
            aiPromptInput = voiceRecognizedDraft
            onConsumeVoiceDraft()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Node C from Architecture Diagram: Consola de salida / Chatbot Orquestador Maestro + [📎] [🎤] [EditText] [▶]
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, LocalKdfColors.current.cardBorderBrush, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KdfGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Orquestador Maestro (/api/orchestrator/chat)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KdfGold
                                )
                                Text(
                                    text = "app_id: ${KdfRepositoryData.KDF_APP_ID} • IAs Locales Puerto :${KdfRepositoryData.INTERNAL_AI_PORT}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfSilver
                                )
                            }
                        }

                        KdfSilverGoldButton(
                            text = "📤 Exportar",
                            onClick = onExportConversation,
                            height = 36.dp
                        )
                    }

                    // Control de Modelos de IA Locales en el puerto interno 4250 (/api/orchestrator/models)
                    Surface(
                        color = KdfBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🧠 Modelos IA Locales (Puerto ${KdfRepositoryData.INTERNAL_AI_PORT} • /api/orchestrator/models)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KdfGold
                                )
                                Text(
                                    text = "GET Models",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MewtwoPurpleBright,
                                    modifier = Modifier
                                        .clickable { onQueryOrchestratorModels() }
                                        .padding(4.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KdfRepositoryData.localAiModels.forEach { model ->
                                    val selected = uiState.activeLocalAiModelId == model.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectLocalAiModel(model.id) },
                                        label = {
                                            Text(
                                                text = "${model.id} • ${model.name}",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = KdfGold,
                                            selectedLabelColor = KdfBlack
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Bypass FRP / MDM / PayJoy por USB",
                            "Reparación de IMEI / Baseband / NVRAM / EFS",
                            "Rescate Qualcomm EDL 9008 / MediaTek Brom",
                            "Diagnóstico Hardware: PMIC, eMMC/UFS y Cortos"
                        ).forEach { suggestion ->
                            AssistChip(
                                onClick = { onAskDiagnosticAi(suggestion) },
                                label = { Text(suggestion, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Base64 File Attachment Preview Card before sending
                    uiState.attachedFile?.let { file ->
                        Surface(
                            color = KdfBlack.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KdfGold, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "📎 Vista Previa Base64: ${file.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = KdfGold
                                    )
                                    IconButton(
                                        onClick = onClearAttachedFile,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Quitar adjunto", tint = KdfDanger)
                                    }
                                }
                                Text(
                                    text = "Tipo: ${file.mimeType} • Tamaño: ${file.sizeBytes} bytes",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfSilverBright
                                )
                                SelectionContainer {
                                    Text(
                                        text = file.previewSnippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MewtwoPurpleBright,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Barra inferior 3D con botones: [📎] [🎤] [EditText] [▶]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "📎",
                            onClick = onOpenFilePicker,
                            height = 52.dp,
                            modifier = Modifier.testTag("attach_file_button")
                        )
                        KdfSilverGoldButton(
                            text = "🎤",
                            onClick = onStartVoiceRecognition,
                            height = 52.dp,
                            modifier = Modifier.testTag("voice_stt_button")
                        )
                        OutlinedTextField(
                            value = aiPromptInput,
                            onValueChange = { aiPromptInput = it },
                            label = { Text("Mensaje o consulta KDF...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_prompt_input")
                        )
                        KdfGoldSilverButton(
                            text = "▶",
                            onClick = {
                                onAskDiagnosticAi(aiPromptInput)
                                aiPromptInput = ""
                            },
                            height = 52.dp,
                            modifier = Modifier.testTag("send_chat_button")
                        )
                    }

                    // Conversation History Cards with 🔊 Audio, 📋 Copiar, 📤 Compartir
                    uiState.aiExchanges.take(6).forEach { exchange ->
                        Surface(
                            color = KdfBlack.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectionContainer {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Tú: ${exchange.userPrompt}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = KdfGold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = exchange.timestamp,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = KdfSilver
                                            )
                                        }
                                        if (exchange.attachedFileName != null) {
                                            Text(
                                                text = "📎 Archivo Base64 enviado: ${exchange.attachedFileName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MewtwoPurpleBright
                                            )
                                        }
                                        Text(
                                            text = exchange.aiResponse,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KdfSilverBright
                                        )
                                        Text(
                                            text = "Sugerido: ${exchange.suggestedCommand}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MewtwoPurpleBright
                                        )
                                    }
                                }

                                // Action Row per response: 🔊 Audio | 📋 Copiar | 📤 Compartir | Ejecutar
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    KdfSilverGoldButton(
                                        text = "🔊 Audio",
                                        onClick = { onSpeakText(exchange.aiResponse) },
                                        height = 36.dp
                                    )
                                    KdfSilverGoldButton(
                                        text = "📋 Copiar",
                                        onClick = {
                                            copyToClipboard(
                                                context,
                                                "Respuesta KDF",
                                                "${exchange.aiResponse}\n${exchange.suggestedCommand}"
                                            )
                                        },
                                        height = 36.dp
                                    )
                                    KdfSilverGoldButton(
                                        text = "📤 Compartir",
                                        onClick = {
                                            sharePlainText(
                                                context,
                                                "Diagnóstico KDF-Tools",
                                                "Consulta: ${exchange.userPrompt}\n\nRespuesta: ${exchange.aiResponse}\nComando: ${exchange.suggestedCommand}"
                                            )
                                        },
                                        height = 36.dp
                                    )
                                    KdfGoldSilverButton(
                                        text = "Ejecutar Script",
                                        icon = Icons.Default.PlayArrow,
                                        onClick = { onExecuteCustomCommand(exchange.suggestedCommand) },
                                        height = 36.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Terminal Execution Box
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "💻 Consola Interactiva /api/execute & Shell Local",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "getprop ro.product.model",
                            "uname -a",
                            "df -h",
                            "adb devices -l",
                            "fastboot getvar all",
                            "./scripts/disable_blocker.sh com.ejemplo.blocker"
                        ).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    cmdInput = preset
                                    onExecuteCustomCommand(preset)
                                },
                                label = { Text(preset, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = cmdInput,
                            onValueChange = { cmdInput = it },
                            label = { Text("Comando ADB / Fastboot / Shell") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("terminal_command_input")
                        )
                        KdfGoldSilverButton(
                            text = "Enviar",
                            icon = Icons.Default.Send,
                            onClick = { onExecuteCustomCommand(cmdInput) },
                            height = 54.dp
                        )
                    }
                }
            }
        }

        // Architecture Diagram Card (Section 6 of user's spec)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = KdfBlack),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "6️⃣ Diagrama de Arquitectura Final KDF-LuX",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KdfGold
                        )
                        Text(
                            text = """
                                [UI: A Sidebar 6 Categorías | B Panel Operaciones | C Consola & Chat IA]
                                        │  (Selecciona categoría / Ejecuta operación)
                                        ▼
                                [Backend (/api/execute & /api/chat) + E Gestor Permisos (adb/fastboot/edl)]
                                        ├──► Config: C1 categories.yaml | C2 device_modules.yaml | C3 operations.yaml
                                        ├──► Scripts: S1 enter_safe_mode.sh | S2 disable_blocker.sh | S3 clean_memory.sh
                                        └──► Boot/EDL: S4 unlock_bootloader.sh | S5 edl_flasher.sh | S6 flash_aosp_gsi.sh
                                        │
                                        ▼
                                [Dispositivo Android] ──► Responde Telemetría & Auditoría logs/
                            """.trimIndent(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            color = KdfSilverBright
                        )
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📋 Registro de Auditoría (logs/)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KdfWhite
                )
                KdfSilverGoldButton(
                    text = "Limpiar",
                    icon = Icons.Default.DeleteSweep,
                    onClick = onClearLogs,
                    height = 38.dp
                )
            }
        }

        items(uiState.consoleLogs, key = { it.id }) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0A12)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KdfSilverDark.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                SelectionContainer {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "[${entry.module}]",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = entry.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSilver
                            )
                        }
                        Text(
                            text = "$ ${entry.command}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MewtwoPurpleBright
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        entry.outputLines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = KdfSilverBright,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

fun categoryIcon(id: String): ImageVector = when (id) {
    "smartphones" -> Icons.Default.Smartphone
    "tablets" -> Icons.Default.TabletAndroid
    "laptops" -> Icons.Default.LaptopChromebook
    "smart_tv" -> Icons.Default.Tv
    "wearables" -> Icons.Default.Watch
    "automotriz" -> Icons.Default.DirectionsCar
    else -> Icons.Default.Devices
}

fun operationIcon(id: String): ImageVector = when (id) {
    "mode_safe" -> Icons.Default.VerifiedUser
    "app_blocker" -> Icons.Default.Block
    "mem_cleaner" -> Icons.Default.CleaningServices
    "bootloader_unlock" -> Icons.Default.LockOpen
    "edl_flasher" -> Icons.Default.FlashOn
    else -> Icons.Default.Build
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}
