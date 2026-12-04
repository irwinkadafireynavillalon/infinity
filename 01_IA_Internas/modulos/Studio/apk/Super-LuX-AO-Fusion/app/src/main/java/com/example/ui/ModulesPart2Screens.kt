package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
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
import java.util.Locale

// =============================================================================
// 5. MÓDULO DEVELOPERS (CENTRO INTEGRAL PARA SUBIR APLICACIONES A GOOGLE PLAY)
// =============================================================================
@Composable
fun DevelopersPublishScreen() {
    val context = LocalContext.current
    var appTitleInput by remember { mutableStateOf(KdfAgentHubEngine.devAppTitle) }
    var appIdInput by remember { mutableStateOf(KdfAgentHubEngine.devApplicationId) }
    var versionCodeInput by remember { mutableIntStateOf(KdfAgentHubEngine.devVersionCode) }
    var versionNameInput by remember { mutableStateOf(KdfAgentHubEngine.devVersionName) }
    var shortDescInput by remember { mutableStateOf(KdfAgentHubEngine.storeShortDescription) }
    var privacyUrlInput by remember { mutableStateOf(KdfAgentHubEngine.storePrivacyPolicyUrl) }
    var deleteUrlInput by remember { mutableStateOf(KdfAgentHubEngine.storeAccountDeletionUrl) }
    var selectedTrack by remember { mutableStateOf(KdfAgentHubEngine.activeReleaseTrack) }
    var keyAliasInput by remember { mutableStateOf(KdfAgentHubEngine.keystoreAlias) }

    val releaseTracks = listOf(
        "Producción (Despliegue Gradual 100%)",
        "Prueba Cerrada (20 Testers x 14 Días)",
        "Prueba Abierta (Beta Pública)",
        "Prueba Interna (Equipo QA)"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera Developers
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Developers · Publicación en Google Play Console",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium.copy(brush = DualMetallicTextBrush)
                            )
                            Text(
                                "Configurador AAB, Keystore JKS, Data Safety, Target SDK 35 y Ficha de Tienda",
                                color = SilverPlata,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Parámetros Principales de la App (AAB / Manifest)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Parámetros del Paquete Android & Ficha Play Store:",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = appTitleInput,
                            onValueChange = { if (it.length <= 30) appTitleInput = it },
                            label = { Text("Título App (${appTitleInput.length}/30)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = appIdInput,
                            onValueChange = { appIdInput = it },
                            label = { Text("applicationId") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = versionCodeInput.toString(),
                            onValueChange = { versionCodeInput = it.toIntOrNull() ?: versionCodeInput },
                            label = { Text("versionCode") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = versionNameInput,
                            onValueChange = { versionNameInput = it },
                            label = { Text("versionName") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = shortDescInput,
                        onValueChange = { if (it.length <= 80) shortDescInput = it },
                        label = { Text("Descripción Breve ASO (${shortDescInput.length}/80)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = privacyUrlInput,
                            onValueChange = { privacyUrlInput = it },
                            label = { Text("URL Política Privacidad") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = deleteUrlInput,
                            onValueChange = { deleteUrlInput = it },
                            label = { Text("URL Borrado de Cuenta") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Text("Canal de Lanzamiento (Release Track):", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        releaseTracks.forEach { track ->
                            val isSelected = selectedTrack == track
                            OutlinedButton(
                                onClick = {
                                    selectedTrack = track
                                    KdfAgentHubEngine.activeReleaseTrack = track
                                    KdfAgentHubEngine.saveAll(context)
                                },
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(track, color = if (isSelected) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                KdfAgentHubEngine.devAppTitle = appTitleInput
                                KdfAgentHubEngine.devApplicationId = appIdInput
                                KdfAgentHubEngine.devVersionCode = versionCodeInput
                                KdfAgentHubEngine.devVersionName = versionNameInput
                                KdfAgentHubEngine.storeShortDescription = shortDescInput
                                KdfAgentHubEngine.storePrivacyPolicyUrl = privacyUrlInput
                                KdfAgentHubEngine.storeAccountDeletionUrl = deleteUrlInput
                                KdfAgentHubEngine.activeReleaseTrack = selectedTrack
                                KdfAgentHubEngine.saveAll(context)
                                Toast.makeText(context, "Configuración de Publicación Guardada", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Text("Guardar Parámetros", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfAgentHubEngine.devAppTitle = appTitleInput
                                KdfAgentHubEngine.devApplicationId = appIdInput
                                KdfAgentHubEngine.devVersionCode = versionCodeInput
                                KdfAgentHubEngine.devVersionName = versionNameInput
                                KdfAgentHubEngine.storeShortDescription = shortDescInput
                                KdfAgentHubEngine.storePrivacyPolicyUrl = privacyUrlInput
                                KdfAgentHubEngine.storeAccountDeletionUrl = deleteUrlInput
                                KdfAgentHubEngine.activeReleaseTrack = selectedTrack
                                KdfAgentHubEngine.saveAll(context)
                                val manifestJson = KdfAgentHubEngine.generatePlayReleaseManifestJson()
                                KdfAgentHubEngine.exportAndShareTextFile(
                                    context,
                                    "play-store-release-manifest.json",
                                    manifestJson,
                                    "Play Store Release Manifest"
                                )
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar Manifest .JSON", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Firma Criptográfica Keystore JKS & Play App Signing
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Certificado Upload Keystore (.JKS) & Play App Signing:",
                        color = MetallicGold,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = keyAliasInput,
                            onValueChange = { keyAliasInput = it },
                            label = { Text("Key Alias") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                KdfAgentHubEngine.regenerateSigningKeystoreAndHashes(context, keyAliasInput, appIdInput)
                                Toast.makeText(context, "Keystore JKS y huellas SHA regeneradas", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generar JKS", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Archivo: ${KdfAgentHubEngine.keystoreFileName} · Validez: ${KdfAgentHubEngine.keystoreValidityYears} años", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Text("SHA-1: ${KdfAgentHubEngine.sha1Fingerprint}", color = TextWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text("SHA-256: ${KdfAgentHubEngine.sha256Fingerprint}", color = SilverPlata, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Checklist de 12 Pasos Obligatorios para Subir Apps
        item {
            val doneCount = KdfAgentHubEngine.publishChecklist.count { it.isCompleted }
            Text(
                "Checklist de Requisitos Google Play Console ($doneCount/${KdfAgentHubEngine.publishChecklist.size} listos):",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        items(KdfAgentHubEngine.publishChecklist) { step ->
            Surface(
                color = SurfaceCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, if (step.isCompleted) MetallicGold.copy(alpha = 0.5f) else Color.Gray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (step.isCompleted) NeonGreen.copy(alpha = 0.2f) else Color.DarkGray,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${step.stepNumber}",
                                color = if (step.isCompleted) NeonGreen else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(step.title, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text(step.description, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Checkbox(
                        checked = step.isCompleted,
                        onCheckedChange = { isChecked ->
                            val index = KdfAgentHubEngine.publishChecklist.indexOf(step)
                            if (index >= 0) {
                                KdfAgentHubEngine.publishChecklist[index] = step.copy(isCompleted = isChecked)
                                KdfAgentHubEngine.saveAll(context)
                            }
                        },
                        colors = CheckboxDefaults.colors(checkedColor = MetallicGold, checkmarkColor = Color.Black)
                    )
                }
            }
        }
    }
}

// =============================================================================
// 6. MÓDULO FACTURAS (BILLING, TAX & IMPUESTOS)
// =============================================================================
@Composable
fun FacturasModuleScreen() {
    val context = LocalContext.current
    var businessNameInput by remember { mutableStateOf(KdfAgentHubEngine.taxBusinessName) }
    var taxIdInput by remember { mutableStateOf(KdfAgentHubEngine.taxIdRfc) }
    var newConceptInput by remember { mutableStateOf("Servicios Cloud & Licencias Agente Gemini") }
    var newAmountInput by remember { mutableStateOf("45.00") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera Facturas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Receipt, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Facturas, Impuestos & Perfil Fiscal",
                                color = MetallicGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Facturación de Google Cloud, Workspace, Play Merchant y comprobantes fiscales",
                                color = SilverPlata,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Perfil Fiscal y Emisión de Facturas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Perfil Fiscal del Desarrollador (Merchant):",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = businessNameInput,
                            onValueChange = { businessNameInput = it },
                            label = { Text("Razón Social") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = taxIdInput,
                            onValueChange = { taxIdInput = it },
                            label = { Text("RFC / Tax ID / W-8BEN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newConceptInput,
                            onValueChange = { newConceptInput = it },
                            label = { Text("Concepto de Factura") },
                            modifier = Modifier.weight(1.4f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newAmountInput,
                            onValueChange = { newAmountInput = it },
                            label = { Text("Subtotal USD") },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                KdfAgentHubEngine.taxBusinessName = businessNameInput
                                KdfAgentHubEngine.taxIdRfc = taxIdInput
                                KdfAgentHubEngine.saveAll(context)
                                Toast.makeText(context, "Perfil Fiscal Actualizado", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Text("Guardar Perfil Fiscal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                val subtotal = newAmountInput.toFloatOrNull()?.coerceAtLeast(1f) ?: 45.00f
                                val primaryCard = KdfAgentHubEngine.paymentCardsList.firstOrNull { it.isPrimary }
                                    ?: KdfAgentHubEngine.paymentCardsList.firstOrNull()
                                val cardAlias = if (primaryCard != null) "${primaryCard.brand} ••${primaryCard.last4}" else "Mastercard ••9014"
                                KdfAgentHubEngine.addInvoice(
                                    context = context,
                                    concept = newConceptInput.ifBlank { "Servicios Cloud & IA" },
                                    module = "Google Cloud",
                                    subtotalUsd = subtotal,
                                    cardAlias = cardAlias
                                )
                                Toast.makeText(context, "Nueva Factura Emitida y Guardada", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SilverPlata)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Emitir Factura", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val csvHeader = "Folio,Fecha,Modulo,Concepto,SubtotalUSD,ImpuestoUSD,TotalUSD,Estado,MetodoPago\n"
                            val csvBody = KdfAgentHubEngine.invoicesList.joinToString("\n") { inv ->
                                "${inv.folio},${inv.date},\"${inv.module}\",\"${inv.concept}\",${inv.subtotalUsd},${inv.taxUsd},${inv.totalUsd},${inv.status},\"${inv.cardAlias}\""
                            }
                            KdfAgentHubEngine.exportAndShareTextFile(
                                context,
                                "reporte_facturas_kdf.csv",
                                csvHeader + csvBody,
                                "Reporte de Facturas Fiscales KDF"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar Reporte Contable (.CSV)", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Historial de Facturas
        item {
            Text(
                "Historial de Facturas y Comprobantes Fiscales (${KdfAgentHubEngine.invoicesList.size}):",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        items(KdfAgentHubEngine.invoicesList) { inv ->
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
                            Text(inv.folio, color = MetallicGold, fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(inv.module, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(inv.concept, color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("Método: ${inv.cardAlias} · Fecha: ${inv.date}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "$${String.format(Locale.US, "%.2f", inv.totalUsd)} USD",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(inv.status, color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =============================================================================
// 7. MÓDULO TARJETAS (BÓVEDA DE TARJETAS, MÉTODOS DE PAGO & PAYOUTS)
// =============================================================================
@Composable
fun TarjetasModuleScreen() {
    val context = LocalContext.current
    var bankNameInput by remember { mutableStateOf(KdfAgentHubEngine.payoutBankName) }
    var clabeInput by remember { mutableStateOf(KdfAgentHubEngine.payoutClabeIban) }
    var newCardAlias by remember { mutableStateOf("Visa Virtual Dev") }
    var newCardLast4 by remember { mutableStateOf("4512") }
    var newCardLimit by remember { mutableStateOf("120") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera Tarjetas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Tarjetas, Métodos de Pago & Payouts",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium.copy(brush = DualMetallicTextBrush)
                            )
                            Text(
                                "Pagos en Google Cloud, Firebase, Play Console y Cuenta Bancaria Receptora",
                                color = SilverPlata,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Cuenta Receptora de Regalías de Apps (Payout Bank)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Cuenta Bancaria Receptora de Regalías Google Play:",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bankNameInput,
                            onValueChange = { bankNameInput = it },
                            label = { Text("Banco Receptor") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = clabeInput,
                            onValueChange = { clabeInput = it },
                            label = { Text("CLABE / IBAN / SWIFT") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            KdfAgentHubEngine.payoutBankName = bankNameInput
                            KdfAgentHubEngine.payoutClabeIban = clabeInput
                            KdfAgentHubEngine.saveAll(context)
                            Toast.makeText(context, "Cuenta Bancaria Receptora Guardada", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Text("Guardar Cuenta de Cobro", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Agregar Nueva Tarjeta Virtual / Corporativa
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Vincular Nueva Tarjeta a Bóveda:",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newCardAlias,
                            onValueChange = { newCardAlias = it },
                            label = { Text("Alias Tarjeta") },
                            modifier = Modifier.weight(1.2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newCardLast4,
                            onValueChange = { if (it.length <= 16) newCardLast4 = it },
                            label = { Text("Últimos 4 / Número") },
                            modifier = Modifier.weight(0.9f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newCardLimit,
                            onValueChange = { newCardLimit = it },
                            label = { Text("Límite USD") },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val limit = newCardLimit.toFloatOrNull()?.coerceAtLeast(10f) ?: 120.0f
                            KdfAgentHubEngine.addPaymentCard(
                                context = context,
                                alias = newCardAlias,
                                holderName = "SUPERLUX DEVELOPER",
                                cardNumberRaw = newCardLast4,
                                brand = "Visa",
                                expiry = "09/30",
                                assignedModule = "Google Cloud & Gemini Gema",
                                monthlyLimitUsd = limit
                            )
                            Toast.makeText(context, "Tarjeta vinculada exitosamente", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MetallicGold)
                    ) {
                        Icon(Icons.Default.AddCard, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Agregar Tarjeta a Bóveda", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Tarjetas Vinculadas
        item {
            Text(
                "Tarjetas de Crédito/Débito en Bóveda (${KdfAgentHubEngine.paymentCardsList.size}):",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }

        items(KdfAgentHubEngine.paymentCardsList) { card ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                border = BorderStroke(1.dp, if (card.isPrimary) MetallicGold else SilverPlata.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = if (card.isActive) MetallicGold else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${card.alias} (••${card.last4})",
                                color = if (card.isActive) TextWhite else Color.Gray,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text("Asignada a: ${card.assignedModule}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        if (card.isPrimary) {
                            Surface(
                                color = MetallicGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, MetallicGold)
                            ) {
                                Text(
                                    "PRINCIPAL",
                                    color = MetallicGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    for (i in KdfAgentHubEngine.paymentCardsList.indices) {
                                        val c = KdfAgentHubEngine.paymentCardsList[i]
                                        KdfAgentHubEngine.paymentCardsList[i] = c.copy(isPrimary = c.id == card.id)
                                    }
                                    KdfAgentHubEngine.saveAll(context)
                                    Toast.makeText(context, "${card.alias} establecida como Principal", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                border = BorderStroke(0.8.dp, SilverPlata)
                            ) {
                                Text("Hacer Principal", color = SilverPlata, fontSize = 9.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Titular: ${card.holderName} · Exp: ${card.expiry}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                            Text(
                                "Gasto: $${card.currentSpendUsd} / $${card.monthlyLimitUsd.toInt()} USD",
                                color = MetallicGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (card.isActive) "ACTIVA" else "CONGELADA",
                                color = if (card.isActive) NeonGreen else NeonRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = card.isActive,
                                onCheckedChange = { active ->
                                    val idx = KdfAgentHubEngine.paymentCardsList.indexOf(card)
                                    if (idx >= 0) {
                                        KdfAgentHubEngine.paymentCardsList[idx] = card.copy(isActive = active)
                                        KdfAgentHubEngine.saveAll(context)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonGreen)
                            )
                        }
                    }
                }
            }
        }
    }
}
