package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Func3RepairOperation
import com.example.model.KdfRepositoryData
import com.example.ui.theme.*
import com.example.viewmodel.KdfUiState

/**
 * Tarjeta interactiva de la Función 3 del Servidor (:8888):
 * Laboratorio de Reparación y Diagnóstico por USB (ADB, Fastboot, EDL, LibUSB, OTG) sin restricciones.
 * POST /api/v1/func3/usb-repair
 */
@Composable
fun Func3UsbRepairLaboratoryCard(
    uiState: KdfUiState,
    onSelectPlatform: (String) -> Unit,
    onSelectOperation: (Func3RepairOperation) -> Unit,
    onUpdateCommand: (String) -> Unit,
    onExecuteFunc3: () -> Unit
) {
    val kdfColors = LocalKdfColors.current

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(20.dp))
            .testTag("func3_usb_lab_card")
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Usb, contentDescription = null, tint = KdfGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "3️⃣ Función 3 — Laboratorio USB (Sin Restricciones)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KdfGold
                        )
                        Text(
                            text = "POST /api/v1/func3/usb-repair • ADB • Fastboot • EDL • LibUSB • OTG",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = KdfSilverBright
                        )
                    }
                }
                Surface(
                    color = MewtwoPurpleDeep,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, KdfGold, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "LIBRE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = KdfGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "Plataforma Multi-Dispositivo (platform):",
                style = MaterialTheme.typography.labelMedium,
                color = KdfSilverBright
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KdfRepositoryData.func3Platforms.forEach { platform ->
                    val selected = uiState.selectedFunc3Platform == platform
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPlatform(platform) },
                        label = {
                            Text(
                                text = platform,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KdfGold,
                            selectedLabelColor = KdfBlack
                        )
                    )
                }
            }

            Text(
                text = "Área de Reparación / Operación (operation):",
                style = MaterialTheme.typography.labelMedium,
                color = KdfSilverBright
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KdfRepositoryData.func3Operations.forEach { op ->
                    val selected = uiState.selectedFunc3Operation.id == op.id
                    Surface(
                        color = if (selected) MewtwoPurpleDeep.copy(alpha = 0.85f) else KdfBlack.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (selected) KdfGold else KdfSilverDark.copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectOperation(op) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = op.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) KdfGold else KdfWhite
                                )
                                Text(
                                    text = op.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KdfSilver,
                                    fontSize = 11.sp
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectOperation(op) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = uiState.customFunc3Command,
                onValueChange = onUpdateCommand,
                label = { Text("Script o comando directo asistido por el Orquestador") },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = KdfWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            KdfGoldSilverButton(
                text = "Ejecutar POST /api/v1/func3/usb-repair (${uiState.selectedFunc3Platform})",
                icon = Icons.Default.BuildCircle,
                onClick = onExecuteFunc3,
                height = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("execute_func3_usb_repair_btn")
            )
        }
    }
}

/**
 * Panel para las Funciones 1, 2, 4 y 5 + Escudo AdGuard DNS Interno (:8888).
 */
@Composable
fun ServerFunctionsControlSection(
    uiState: KdfUiState,
    onFetchCatalog: () -> Unit,
    onGenerateFolio: (String) -> Unit,
    onConfirmPayment: (String) -> Unit,
    onRunFunc2AiService: (String) -> Unit,
    onSyncFunc4Accounts: (String) -> Unit,
    onVerifyFunc5AndDns: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    var clientDeviceInput by remember { mutableStateOf("") }
    var folioToConfirmInput by remember { mutableStateOf("") }
    var func2TaskPrompt by remember { mutableStateOf("Diagnóstico asistido de arranque, NVRAM y sistema USB") }
    var newAccountInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Función 5 & Escudo AdGuard DNS Interno (94.140.14.14 / 94.140.15.15)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = KdfGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "🛡️ Función 5 & Escudo AdGuard DNS Interno",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KdfGold
                        )
                        Text(
                            text = "GET /api/v1/func5/status • GET /api/dns/status",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = KdfSilver
                        )
                    }
                }
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(KdfBlack.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DNS Interno Activo: ${uiState.adGuardDnsStatusText}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = KdfSuccess
                        )
                        Text(
                            text = "Estado Función 5: ${uiState.func5ServerStatusText}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = KdfSilverBright
                        )
                        Text(
                            text = "Llave Maestra: ${KdfRepositoryData.KDF_MASTER_TOKEN} | App ID: ${KdfRepositoryData.KDF_APP_ID}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MewtwoPurpleBright
                        )
                    }
                }
                KdfGoldSilverButton(
                    text = "Verificar /api/v1/func5/status y /api/dns/status",
                    icon = Icons.Default.Verified,
                    onClick = onVerifyFunc5AndDns,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Función 1: Control de Órdenes, Diagnósticos y Pagos de Clientes
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, KdfGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1️⃣ Función 1 — Órdenes, Diagnósticos y Pagos (#KDF-REC-...)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = KdfGold
                )
                Text(
                    text = "GET /api/v1/func1/catalog • POST /api/v1/func1/usb-diagnostic • POST /api/v1/func1/confirm-payment",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = KdfSilver
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = clientDeviceInput,
                        onValueChange = { clientDeviceInput = it },
                        label = { Text("Equipo cliente (opcional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    KdfGoldSilverButton(
                        text = "+ Folio USB",
                        icon = Icons.Default.ReceiptLong,
                        onClick = {
                            onGenerateFolio(clientDeviceInput)
                            clientDeviceInput = ""
                        },
                        height = 54.dp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = folioToConfirmInput,
                        onValueChange = { folioToConfirmInput = it },
                        label = { Text("Folio #KDF-REC-...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    KdfSilverGoldButton(
                        text = "Liberar Pago",
                        icon = Icons.Default.CheckCircle,
                        onClick = {
                            onConfirmPayment(folioToConfirmInput)
                            folioToConfirmInput = ""
                        },
                        height = 54.dp
                    )
                }

                KdfSilverGoldButton(
                    text = "Consultar Catálogo (GET /api/v1/func1/catalog)",
                    icon = Icons.Default.ListAlt,
                    onClick = onFetchCatalog,
                    modifier = Modifier.fillMaxWidth()
                )

                uiState.clientOrders.take(4).forEach { order ->
                    Surface(
                        color = KdfBlack.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (order.isPaidConfirmed) KdfSuccess else KdfWarning,
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${order.folio} • ${order.clientDevice}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = KdfGold
                                )
                                Text(
                                    text = order.diagnosisSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KdfSilverBright,
                                    fontSize = 11.sp
                                )
                            }
                            if (order.isPaidConfirmed) {
                                Badge(containerColor = KdfSuccess, contentColor = KdfBlack) {
                                    Text("LIBERADO", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            } else {
                                KdfGoldSilverButton(
                                    text = "Autorizar",
                                    onClick = { onConfirmPayment(order.folio) },
                                    height = 34.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Función 2: Servicios de IA con Acceso Ilimitado Siempre para Kadafi
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "2️⃣ Función 2 — Servicios IA Ilimitados (Exclusivo Kadafi)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MewtwoPurpleBright
                )
                Text(
                    text = "POST /api/v1/func2/ai-service • task_type: usb_repair_assistant",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = KdfSilver
                )
                OutlinedTextField(
                    value = func2TaskPrompt,
                    onValueChange = { func2TaskPrompt = it },
                    label = { Text("Instrucción para usb_repair_assistant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                KdfGoldSilverButton(
                    text = "Ejecutar Servicio IA Ilimitado (/api/v1/func2/ai-service)",
                    icon = Icons.Default.AutoAwesome,
                    onClick = { onRunFunc2AiService(func2TaskPrompt) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Función 4: Administración de GitHub, Google Cloud y Cuentas
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, KdfSilverMetallic.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "4️⃣ Función 4 — Administración GitHub, Google Cloud y Cuentas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = KdfWhite
                )
                Text(
                    text = "GET / POST /api/v1/func4/accounts",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = KdfSilver
                )
                uiState.func4ManagedAccounts.forEach { acc ->
                    Text(
                        text = "• $acc",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = KdfSilverBright
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newAccountInput,
                        onValueChange = { newAccountInput = it },
                        label = { Text("Registrar repositorio/cuenta Cloud...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    KdfGoldSilverButton(
                        text = "Sincronizar",
                        icon = Icons.Default.CloudSync,
                        onClick = {
                            onSyncFunc4Accounts(newAccountInput)
                            newAccountInput = ""
                        },
                        height = 54.dp
                    )
                }
            }
        }
    }
}
