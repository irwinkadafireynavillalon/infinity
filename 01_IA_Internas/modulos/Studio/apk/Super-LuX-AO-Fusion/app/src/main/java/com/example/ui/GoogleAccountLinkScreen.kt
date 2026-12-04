package com.example.ui

import android.accounts.AccountManager
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.KdfOrchestratorClient
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Pantalla de bloqueo de seguridad HTTP 403 cuando en Caso A (KDF-Studio o KDF-Tools Completa)
 * se intenta vincular un correo de Google que NO pertenece a las 5 cuentas maestras de Kadafi.
 */
@Composable
fun KdfHttp403AccessBlockedOverlay(
    onOpenAccountModule: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF50A0608))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E0A0E)),
            border = BorderStroke(2.dp, NeonRed),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(NeonRed.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = NeonRed, modifier = Modifier.size(34.dp))
                }

                Text(
                    "HTTP 403 · ACCESO BLOQUEADO",
                    color = NeonRed,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    "El servidor en :8888 rechazó el correo '${KdfOrchestratorClient.linkedGoogleEmail}' porque NO pertenece a las 5 cuentas maestras de Kadafi en ${KdfOrchestratorClient.appIdHeader} (Caso A).",
                    color = TextWhite,
                    style = MaterialTheme.typography.bodySmall
                )

                Surface(
                    color = DarkObsidian,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("RESPUESTA DEL SERVIDOR (:8888):", color = MetallicGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "• HTTP Status: 403 Forbidden\n" +
                                "• role: CLIENT\n" +
                                "• is_owner_kadafi: false\n" +
                                "• chatbot_orchestrator_enabled: false\n" +
                                "• Función 3 y Función 4: BLOQUEADAS",
                            color = NeonRed,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    "Selecciona una de las 5 Cuentas Maestras de Kadafi para restaurar el acceso:",
                    color = MetallicGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                KdfOrchestratorClient.kadafiMasterEmails.take(3).forEach { masterMail ->
                    Button(
                        onClick = {
                            scope.launch {
                                val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                    context = context,
                                    email = masterMail,
                                    name = "Kadafi Master Owner",
                                    targetAppId = KdfOrchestratorClient.appIdHeader
                                )
                                Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Vincular Cuenta Maestra: $masterMail", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            KdfOrchestratorClient.linkGoogleAccountWithServer(
                                context = context,
                                email = KdfOrchestratorClient.linkedGoogleEmail,
                                name = KdfOrchestratorClient.linkedGoogleName,
                                targetAppId = "kdf-tools-public"
                            )
                            onOpenAccountModule()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SilverPlata)
                ) {
                    Text("Cambiar a Caso B (KDF-Tools Pública · Modo Cliente)", color = TextWhite, fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Módulo completo de Inicio de Sesión y Vinculación de Cuenta Google ("Vincular con Google" /
 * Android AccountManager / OAuth) conectado directamente a POST /api/v1/auth/google-link en :8888.
 */
@Composable
fun GoogleAccountLinkCard(
    onOpenFullModule: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var emailInput by remember(KdfOrchestratorClient.linkedGoogleEmail) {
        mutableStateOf(KdfOrchestratorClient.linkedGoogleEmail)
    }
    var nameInput by remember(KdfOrchestratorClient.linkedGoogleName) {
        mutableStateOf(KdfOrchestratorClient.linkedGoogleName)
    }
    var tokenInput by remember(KdfOrchestratorClient.linkedGoogleIdToken) {
        mutableStateOf(KdfOrchestratorClient.linkedGoogleIdToken)
    }
    var selectedAppId by remember(KdfOrchestratorClient.appIdHeader) {
        mutableStateOf(KdfOrchestratorClient.appIdHeader)
    }
    var lastRawServerJson by remember { mutableStateOf("") }

    // Selector Nativo de Cuenta Google de Android (AccountManager.newChooseAccountIntent)
    val googleAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pickedAccountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        val finalEmail = if (!pickedAccountName.isNullOrBlank()) {
            pickedAccountName
        } else {
            emailInput.ifBlank { "superluxmax@gmail.com" }
        }
        emailInput = finalEmail
        val displayName = if (KdfOrchestratorClient.isKadafiMasterEmail(finalEmail)) {
            "Kadafi Master Owner"
        } else {
            finalEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
        }
        nameInput = displayName
        scope.launch {
            val linkRes = KdfOrchestratorClient.linkGoogleAccountWithServer(
                context = context,
                email = finalEmail,
                name = displayName,
                googleToken = tokenInput,
                targetAppId = selectedAppId
            )
            lastRawServerJson = linkRes.rawJson
            Toast.makeText(context, linkRes.statusMessage, Toast.LENGTH_LONG).show()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
        border = BorderStroke(
            1.5.dp,
            if (KdfOrchestratorClient.isAccessBlockedBy403) NeonRed
            else if (KdfOrchestratorClient.isOwnerKadafi) MetallicGold
            else NeonGreen
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Cabecera de Vinculación Google (:8888)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = if (KdfOrchestratorClient.isOwnerKadafi) MetallicGold else NeonGreen,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "Vincular con Google · Auth :8888",
                            color = MetallicGold,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "POST /api/v1/auth/google-link (127.0.0.1 / 192.168.100.17 / 43.1)",
                            color = SilverPlata,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Surface(
                    color = when {
                        KdfOrchestratorClient.isAccessBlockedBy403 -> NeonRed.copy(alpha = 0.2f)
                        KdfOrchestratorClient.isOwnerKadafi -> MetallicGold.copy(alpha = 0.2f)
                        else -> NeonGreen.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            KdfOrchestratorClient.isAccessBlockedBy403 -> NeonRed
                            KdfOrchestratorClient.isOwnerKadafi -> MetallicGold
                            else -> NeonGreen
                        }
                    )
                ) {
                    Text(
                        when {
                            KdfOrchestratorClient.isAccessBlockedBy403 -> "HTTP 403"
                            KdfOrchestratorClient.isOwnerKadafi -> "MASTER_OWNER"
                            KdfOrchestratorClient.appFullVersionUnlocked -> "CLIENT PRO"
                            else -> "DEMO FUNC 1"
                        },
                        color = when {
                            KdfOrchestratorClient.isAccessBlockedBy403 -> NeonRed
                            KdfOrchestratorClient.isOwnerKadafi -> MetallicGold
                            else -> NeonGreen
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // Selector de Caso A (KDF-Studio / KDF-Tools Completa) vs Caso B (KDF-Tools Pública)
            Text(
                "Modo de Aplicación (app_id enviado a /api/v1/auth/google-link):",
                color = SilverPlata,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    "kdf-studio" to "Caso A: KDF-Studio (Exclusivo Kadafi)",
                    "kdf-tools-full" to "Caso A: KDF-Tools Completa (Exclusivo Kadafi)",
                    "kdf-tools-public" to "Caso B: KDF-Tools Pública (Clientes)"
                )
                modes.forEach { (appIdVal, label) ->
                    val isSelected = selectedAppId == appIdVal
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedAppId = appIdVal
                            scope.launch {
                                val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                    context = context,
                                    email = emailInput,
                                    name = nameInput,
                                    googleToken = tokenInput,
                                    targetAppId = appIdVal
                                )
                                lastRawServerJson = res.rawJson
                                Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                        label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MetallicGold.copy(alpha = 0.25f),
                            selectedLabelColor = MetallicGold
                        )
                    )
                }
            }

            // Botón Principal "Vincular con Google" (Android AccountManager / Google Sign-In)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        runCatching {
                            @Suppress("DEPRECATION")
                            val intent = AccountManager.newChooseAccountIntent(
                                null,
                                null,
                                arrayOf("com.google"),
                                false,
                                null,
                                null,
                                null,
                                null
                            )
                            googleAccountPickerLauncher.launch(intent)
                        }.onFailure {
                            scope.launch {
                                val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                    context = context,
                                    email = emailInput,
                                    name = nameInput,
                                    googleToken = tokenInput,
                                    targetAppId = selectedAppId
                                )
                                lastRawServerJson = res.rawJson
                                Toast.makeText(context, res.statusMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("btn_vincular_con_google"),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vincular con Google", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                }

                if (onOpenFullModule != null) {
                    OutlinedButton(
                        onClick = onOpenFullModule,
                        modifier = Modifier.weight(0.9f),
                        border = BorderStroke(1.dp, NeonGreen)
                    ) {
                        Icon(Icons.Default.ManageAccounts, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Panel Google :8888", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Selección rápida de las 5 Cuentas Maestras de Kadafi o Cuenta Cliente
            Text(
                "Cuentas Rápidas (5 Cuentas Maestras de Kadafi + Prueba Cliente):",
                color = MetallicGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KdfOrchestratorClient.kadafiMasterEmails.forEachIndexed { idx, mail ->
                    val isCurrent = KdfOrchestratorClient.linkedGoogleEmail.equals(mail, ignoreCase = true)
                    FilterChip(
                        selected = isCurrent,
                        onClick = {
                            emailInput = mail
                            nameInput = "Kadafi Master #${idx + 1}"
                            scope.launch {
                                val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                    context = context,
                                    email = mail,
                                    name = nameInput,
                                    googleToken = tokenInput,
                                    targetAppId = selectedAppId
                                )
                                lastRawServerJson = res.rawJson
                                Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                        label = {
                            Text(
                                "★ Kadafi #${idx + 1} ($mail)",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen.copy(alpha = 0.22f),
                            selectedLabelColor = NeonGreen
                        )
                    )
                }

                // Chip para probar un correo externo que NO es de Kadafi (Verifica HTTP 403 en Caso A y Modo Demo en Caso B)
                val testClientMail = "cliente.externo@gmail.com"
                FilterChip(
                    selected = KdfOrchestratorClient.linkedGoogleEmail.equals(testClientMail, ignoreCase = true),
                    onClick = {
                        emailInput = testClientMail
                        nameInput = "Cliente Externo USB"
                        scope.launch {
                            val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                context = context,
                                email = testClientMail,
                                name = nameInput,
                                googleToken = "ya29.client-token-demo",
                                targetAppId = selectedAppId
                            )
                            lastRawServerJson = res.rawJson
                            Toast.makeText(context, res.statusMessage, Toast.LENGTH_LONG).show()
                        }
                    },
                    label = {
                        Text(
                            "Probar Correo No-Kadafi ($testClientMail)",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonRed.copy(alpha = 0.22f),
                        selectedLabelColor = NeonRed
                    )
                )
            }

            // Campos editables de Correo Google, Nombre y Token OAuth
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Correo Google (email)") },
                    modifier = Modifier.weight(1.3f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Nombre (name)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("google_token (ID Token Opcional)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        scope.launch {
                            val res = KdfOrchestratorClient.linkGoogleAccountWithServer(
                                context = context,
                                email = emailInput,
                                name = nameInput,
                                googleToken = tokenInput,
                                targetAppId = selectedAppId
                            )
                            lastRawServerJson = res.rawJson
                            Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                ) {
                    Text("POST /google-link", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            // Resumen de Estado del Servidor (:8888) y Headers Activos
            SelectionContainer {
                Surface(
                    color = DarkObsidian,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "RESPUESTA DE /api/v1/auth/google-link & HEADERS ACTIVOS:",
                            color = MetallicGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "• Header X-KDF-Email: ${KdfOrchestratorClient.linkedGoogleEmail}\n" +
                                "• Header X-KDF-App: ${KdfOrchestratorClient.appIdHeader}\n" +
                                "• Header X-KDF-Token: ${KdfOrchestratorClient.masterTokenHeader.ifBlank { "(No asignado - Cuenta Cliente)" }}\n" +
                                "• role: ${KdfOrchestratorClient.authRole} | is_owner_kadafi: ${KdfOrchestratorClient.isOwnerKadafi}\n" +
                                "• app_full_version_unlocked: ${KdfOrchestratorClient.appFullVersionUnlocked}\n" +
                                "• chatbot_orchestrator_enabled: ${KdfOrchestratorClient.chatbotOrchestratorEnabled}\n" +
                                "• Función 3 y Función 4: ${if (KdfOrchestratorClient.func3AndFunc4Enabled) "HABILITADAS" else "RESTRINGIDAS"}",
                            color = TextWhite,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            KdfOrchestratorClient.lastGoogleAuthStatus,
                            color = if (KdfOrchestratorClient.isAccessBlockedBy403) NeonRed else NeonGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Folios de Diagnóstico / Reparación USB asociados al correo (user_folios)
            if (KdfOrchestratorClient.userFolios.isNotEmpty()) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SilverPlata.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Folios de Diagnóstico / Reparación USB (user_folios de ${KdfOrchestratorClient.linkedGoogleEmail}):",
                            color = MetallicGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        KdfOrchestratorClient.userFolios.forEach { folio ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Usb, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(folio, color = TextWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            // En Caso B cuando app_full_version_unlocked es false -> Modo Demostración (Función 1) con botón para adquirir la versión completa
            if (!KdfOrchestratorClient.isPrivateKadafiAppId(selectedAppId) && !KdfOrchestratorClient.appFullVersionUnlocked) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF241B08)),
                    border = BorderStroke(1.5.dp, MetallicGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "MODO DEMOSTRACIÓN (Función 1 Activa · Caso B)",
                            color = MetallicGold,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Tu cuenta de Google (${KdfOrchestratorClient.linkedGoogleEmail}) tiene app_full_version_unlocked = false. Adquiere la Versión Completa asociada a tu cuenta de Google para desbloquear POST /api/v1/func2/ai-service.",
                            color = TextWhite,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = KdfOrchestratorClient.purchaseFullVersionForLinkedGoogleAccount(context)
                                    lastRawServerJson = res.rawJson
                                    Toast.makeText(context, res.statusMessage, Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Adquirir Versión Completa para ${KdfOrchestratorClient.linkedGoogleEmail}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleAccountLinkScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoogleAccountLinkCard()
        }
    }
}
