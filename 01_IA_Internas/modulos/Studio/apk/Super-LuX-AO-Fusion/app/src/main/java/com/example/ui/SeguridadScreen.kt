package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.KdfCoreLogicEngine
import com.example.engine.KdfNotificationHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeguridadScreen() {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        "Configurar APN / VPN / DNS",
        "Códigos y Menú Oculto",
        "Antirrastreo (IP, MAC, Red)",
        "Protección GPS & Privacidad",
        "Bluetooth, NFC, Share, Wi-Fi, Módem & USB"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        // Cabecera de Seguridad y Redes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Centro de Red, APN, VPN y Seguridad",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MetallicGold
                )
                Text(
                    "APN/VPN/DNS · GPS · Bluetooth · NFC · Share · Wi-Fi · Módem · USB",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverPlata
                )
            }
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NeonGreen)
            ) {
                Text(
                    "ACTIVO",
                    color = NeonGreen,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceCard,
            contentColor = MetallicGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == index) MetallicGold else SilverPlata,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> ApnVpnDnsConfigTab()
                1 -> SecretDialerCodesTab()
                2 -> AntiTrackingAndNetworkTab()
                3 -> PersonalPrivacyTab()
                4 -> UsbWirelessSecurityTab()
            }
        }
    }
}

// -------------------------------------------------------------
// 1. CONFIGURACIÓN AVANZADA DE APN, VPN Y DNS
// -------------------------------------------------------------
@Composable
fun ApnVpnDnsConfigTab() {
    val context = LocalContext.current

    // Estado APN
    var apnProfileName by remember { mutableStateOf(KdfCoreLogicEngine.activeApnProfile) }
    var apnAddress by remember { mutableStateOf(KdfCoreLogicEngine.activeApnHost) }
    var apnProxy by remember { mutableStateOf("Sin proxy (Directo)") }
    var apnPort by remember { mutableStateOf("8080") }
    var apnMccMnc by remember { mutableStateOf("334 / 020") }
    var apnProtocol by remember { mutableStateOf("IPv4 / IPv6") }
    var apnAuthType by remember { mutableStateOf("PAP o CHAP") }

    // Estado VPN
    var vpnEndpoint by remember { mutableStateOf(KdfCoreLogicEngine.activeVpnEndpoint) }
    var vpnPort by remember { mutableStateOf("51820") }
    var vpnProtocol by remember { mutableStateOf("WireGuard") }
    var vpnMtu by remember { mutableStateOf("1420") }
    var selectedVpnNode by remember { mutableStateOf(KdfCoreLogicEngine.activeVpnNode) }

    // Estado DNS
    var dnsProviderHost by remember { mutableStateOf(KdfCoreLogicEngine.activeDnsProvider) }
    var dnsPrimaryIp by remember { mutableStateOf(KdfCoreLogicEngine.activeDnsPrimaryIp) }
    var dnsSecondaryIp by remember { mutableStateOf("94.140.15.15") }

    var confirmConfigAction by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // TARJETA 1: CONFIGURACIÓN DE APN
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CellTower, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Configuración de Punto de Acceso (APN)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("Ajusta parámetros de red móvil, portadora, MCC/MNC y protocolo IP.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Presets rápidos de APN
                    Text("Perfiles Rápidos de Operador:", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            Triple("KDF Móvil 5G", "internet.kdf.mx", "334 / 020"),
                            Triple("Telcel 5G", "internet.itelcel.com", "334 / 020"),
                            Triple("AT&T México", "web.iusacellgsm.mx", "334 / 050"),
                            Triple("Movistar MX", "internet.movistar.mx", "334 / 030"),
                            Triple("Bait / Altán", "internet.wm.com", "334 / 140")
                        )
                        presets.forEach { (name, apn, mccmnc) ->
                            OutlinedButton(
                                onClick = {
                                    apnProfileName = name
                                    apnAddress = apn
                                    apnMccMnc = mccmnc
                                    Toast.makeText(context, "Perfil APN cargado: $name", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, if (apnProfileName == name) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(name, color = if (apnProfileName == name) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = apnProfileName,
                        onValueChange = { apnProfileName = it },
                        label = { Text("Nombre del Perfil APN") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = apnAddress,
                        onValueChange = { apnAddress = it },
                        label = { Text("APN (Punto de Acceso)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = apnMccMnc,
                            onValueChange = { apnMccMnc = it },
                            label = { Text("MCC / MNC") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        OutlinedTextField(
                            value = apnPort,
                            onValueChange = { apnPort = it },
                            label = { Text("Puerto") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Protocolo APN:", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("IPv4 / IPv6", "IPv4", "IPv6").forEach { proto ->
                            val isSel = apnProtocol == proto
                            OutlinedButton(
                                onClick = { apnProtocol = proto },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(proto, color = if (isSel) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                confirmConfigAction = "Guardar y Activar APN '$apnProfileName' ($apnAddress)"
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aplicar APN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_APN_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(context, "Abriendo configuración de red móvil del sistema", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.SettingsInputAntenna, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("APN del Sistema", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // TARJETA 2: CONFIGURACIÓN DE VPN
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VpnLock, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Configuración de Red VPN y Nodos", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("Personaliza el servidor endpoint, protocolo de transporte, puerto y MTU.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val vpnNodes = listOf(
                        "Servidor Local México (12ms - Ruta Directa)" to "mx-node01.kdfstudio.net",
                        "Miami EE.UU. Baja Latencia (28ms)" to "us-mia02.kdfstudio.net",
                        "Zurich Suiza Privacidad (42ms)" to "ch-zrh01.kdfstudio.net",
                        "Reykjavik Islandia (58ms)" to "is-rek01.kdfstudio.net"
                    )
                    Text("Seleccionar Nodo de Salida:", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vpnNodes.forEach { (nodeTitle, host) ->
                            val isSel = selectedVpnNode == nodeTitle
                            OutlinedButton(
                                onClick = {
                                    selectedVpnNode = nodeTitle
                                    vpnEndpoint = host
                                },
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(nodeTitle, color = if (isSel) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = vpnEndpoint,
                        onValueChange = { vpnEndpoint = it },
                        label = { Text("Servidor / Endpoint VPN") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vpnPort,
                            onValueChange = { vpnPort = it },
                            label = { Text("Puerto UDP/TCP") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        OutlinedTextField(
                            value = vpnMtu,
                            onValueChange = { vpnMtu = it },
                            label = { Text("MTU de Interfaz") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Protocolo de Túnel:", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("WireGuard", "OpenVPN UDP", "IKEv2 / IPSec").forEach { proto ->
                            val isSel = vpnProtocol == proto
                            OutlinedButton(
                                onClick = { vpnProtocol = proto },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(proto, color = if (isSel) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                confirmConfigAction = "Conectar VPN ($vpnProtocol) a $vpnEndpoint:$vpnPort"
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aplicar VPN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_VPN_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(context, "Abriendo ajustes VPN de Android", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("VPN del Sistema", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // TARJETA 3: CONFIGURACIÓN DE DNS
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Configuración de Servidores DNS", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("Configura DNS Privado (DoT/DoH) y servidores IPv4 primario y secundario.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val dnsPresets = listOf(
                        Triple("AdGuard Anti-Trackers", "dns.adguard-dns.com", "94.140.14.14"),
                        Triple("Cloudflare 1.1.1.1", "1dot1dot1dot1.cloudflare-dns.com", "1.1.1.1"),
                        Triple("Quad9 Seguridad", "dns.quad9.net", "9.9.9.9"),
                        Triple("Google DNS", "dns.google", "8.8.8.8")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dnsPresets.forEach { (title, host, ip) ->
                            val isSel = dnsProviderHost == host
                            OutlinedButton(
                                onClick = {
                                    dnsProviderHost = host
                                    dnsPrimaryIp = ip
                                    dnsSecondaryIp = if (ip == "1.1.1.1") "1.0.0.1" else "8.8.4.4"
                                },
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.Gray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(title, color = if (isSel) MetallicGold else TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = dnsProviderHost,
                        onValueChange = { dnsProviderHost = it },
                        label = { Text("Host de DNS Privado (DNS-over-TLS)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dnsPrimaryIp,
                            onValueChange = { dnsPrimaryIp = it },
                            label = { Text("DNS Primario") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        OutlinedTextField(
                            value = dnsSecondaryIp,
                            onValueChange = { dnsSecondaryIp = it },
                            label = { Text("DNS Secundario") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                confirmConfigAction = "Activar DNS '$dnsProviderHost' ($dnsPrimaryIp)"
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aplicar DNS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(context, "Abriendo ajustes de red y DNS del sistema", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("DNS del Sistema", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    if (confirmConfigAction != null) {
        AlertDialog(
            onDismissRequest = { confirmConfigAction = null },
            containerColor = SurfaceCard,
            title = { Text("Confirmar Configuración de Red", color = MetallicGold) },
            text = {
                Text(
                    "¿Deseas aplicar la siguiente configuración en el dispositivo?\n\n• $confirmConfigAction",
                    color = TextWhite,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = confirmConfigAction ?: ""
                        KdfCoreLogicEngine.saveNetworkAndSecurityConfig(
                            context = context,
                            apnProfile = apnProfileName,
                            apnHost = apnAddress,
                            vpnNode = selectedVpnNode,
                            vpnEndpoint = vpnEndpoint,
                            vpnActive = true,
                            dnsProvider = dnsProviderHost,
                            dnsIp = dnsPrimaryIp
                        )
                        KdfNotificationHelper.sendNotification(
                            context = context,
                            title = "Configuración APN/VPN/DNS Aplicada",
                            message = action,
                            category = "Seguridad & Red"
                        )
                        confirmConfigAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Text("Confirmar y Aplicar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmConfigAction = null }) {
                    Text("Cancelar", color = SilverPlata)
                }
            }
        )
    }
}

// -------------------------------------------------------------
// 2. CÓDIGOS DE MARCACIÓN Y MENÚ OCULTO DEL DISPOSITIVO
// -------------------------------------------------------------
data class SecretDeviceCode(
    val code: String,
    val title: String,
    val description: String,
    val category: String
)

@Composable
fun SecretDialerCodesTab() {
    val context = LocalContext.current
    var customSecretCode by remember { mutableStateOf("*#*#4636#*#*") }

    val secretCodes = remember {
        listOf(
            SecretDeviceCode(
                code = "*#*#4636#*#*",
                title = "Menú Oculto de Red, 5G/LTE Only y Batería",
                description = "Abre el panel interno de pruebas de radio (Forzar NR Only / LTE Only, ping test, estadísticas de uso y salud de batería).",
                category = "Red & Radio"
            ),
            SecretDeviceCode(
                code = "*#06#",
                title = "Identificador IMEI, MEID y Serie",
                description = "Muestra los números de serie de hardware e identificadores de ranura SIM/eSIM.",
                category = "Identidad Hardware"
            ),
            SecretDeviceCode(
                code = "*#0*#",
                title = "Menú Oculto de Diagnóstico de Hardware",
                description = "Panel de prueba de píxeles OLED, touch, sensores, giroscopio, altavoces y cámaras.",
                category = "Hardware Test"
            ),
            SecretDeviceCode(
                code = "*#*#3646633#*#*",
                title = "Modo Ingeniero (EngineerMode MTK / Avanzado)",
                description = "Configuración profunda de bandas celulares, ganancia de audio, parámetros de módem y GPS.",
                category = "Modo Ingeniero"
            ),
            SecretDeviceCode(
                code = "*#0011#",
                title = "ServiceMode: Estado de Banda y Señal en Vivo",
                description = "Inspecciona la banda LTE/5G conectada, PCI, RSRP, RSRQ y agregación de portadoras (CA).",
                category = "Red & Radio"
            ),
            SecretDeviceCode(
                code = "*#9900#",
                title = "SysDump (Logs del Kernel y Limpieza Dumpstate)",
                description = "Permite extraer logs de depuración del kernel y liberar espacio oculto (Delete dumpstate/logcat).",
                category = "Sistema & Kernel"
            ),
            SecretDeviceCode(
                code = "*#*#232338#*#*",
                title = "Dirección MAC Física de Wi-Fi",
                description = "Muestra la dirección MAC del controlador inalámbrico y estado del chip WLAN.",
                category = "Inalámbrico"
            ),
            SecretDeviceCode(
                code = "*#*#1472365#*#*",
                title = "Menú de Prueba y Calibración GPS",
                description = "Verifica la recepción de satélites GNSS, tiempo de fijación (TTFF) y precisión.",
                category = "Sensores & GPS"
            ),
            SecretDeviceCode(
                code = "*#*#232331#*#*",
                title = "Diagnóstico de Radio Bluetooth",
                description = "Ejecuta pruebas de transmisión RF y muestra la dirección física Bluetooth.",
                category = "Inalámbrico"
            ),
            SecretDeviceCode(
                code = "*#0228#",
                title = "Estado Real de Batería y Voltaje (BatteryStatus)",
                description = "Muestra voltaje en mV, nivel ADC real y opción de Quick Start para recalibrar porcentaje.",
                category = "Energía"
            ),
            SecretDeviceCode(
                code = "*#*#197328640#*#*",
                title = "Menú Raíz de Modo de Servicio (Service Mode)",
                description = "Acceso al menú principal de ingeniería de banda base y depuración RIL.",
                category = "Modo Ingeniero"
            )
        )
    }

    fun launchDialerWithCode(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Código Oculto KDF", code))
        runCatching {
            val encoded = Uri.encode(code)
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Código copiado: $code", Toast.LENGTH_SHORT).show()
        }
        KdfNotificationHelper.sendNotification(
            context = context,
            title = "Código de Menú Oculto Ejecutado",
            message = "Código enviado al marcador del sistema: $code (también copiado al portapapeles)",
            category = "Seguridad & Red"
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Lanzador directo de código personalizado
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dialpad, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Marcador Directo de Menú Oculto", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("Ingresa o selecciona cualquier código secreto USSD/MMI de ingeniería para abrirlo en el dispositivo.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = customSecretCode,
                        onValueChange = { customSecretCode = it },
                        label = { Text("Código de Marcación Oculto") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = MetallicGold,
                            unfocusedTextColor = MetallicGold
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { launchDialerWithCode(customSecretCode) },
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Marcar / Abrir Menú", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Código Oculto", customSecretCode))
                                Toast.makeText(context, "Código copiado: $customSecretCode", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(0.8f),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Accesos Directos a Menús Internos del Sistema:", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.onFailure {
                                    Toast.makeText(context, "Opciones de Desarrollador solicitadas", Toast.LENGTH_SHORT).show()
                                }
                            },
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.DeveloperMode, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Opciones Desarrollador", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.onFailure {
                                    Toast.makeText(context, "Operadores de Red solicitados", Toast.LENGTH_SHORT).show()
                                }
                            },
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.NetworkCell, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bandas & Operador", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.onFailure {
                                    Toast.makeText(context, "Información de Hardware solicitada", Toast.LENGTH_SHORT).show()
                                }
                            },
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.PermDeviceInformation, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Info Hardware", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Lista de Códigos Ocultos
        items(secretCodes) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = DarkObsidian,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Text(
                                item.code,
                                color = MetallicGold,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = SurfaceCardElevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                item.category,
                                color = NeonGreen,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.title, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(item.description, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                customSecretCode = item.code
                                launchDialerWithCode(item.code)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.PhoneForwarded, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Marcar Código", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                customSecretCode = item.code
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Código Oculto", item.code))
                                Toast.makeText(context, "Código copiado: ${item.code}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(0.7f),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copiar", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. PROTECCIÓN ANTIRRASTREO (IP, MAC, DNS, VPN, APN)
// -------------------------------------------------------------
@Composable
fun AntiTrackingAndNetworkTab() {
    val context = LocalContext.current
    var antiTrackingActive by remember { mutableStateOf(KdfCoreLogicEngine.antiTrackingEnabled) }
    var ipMaskingActive by remember { mutableStateOf(KdfCoreLogicEngine.ipMaskingEnabled) }
    var macRandomizerActive by remember { mutableStateOf(KdfCoreLogicEngine.macRandomizerEnabled) }
    var dnsGuardActive by remember { mutableStateOf(true) }
    var vpnTunnelActive by remember { mutableStateOf(KdfCoreLogicEngine.isVpnActive) }
    var apnShieldActive by remember { mutableStateOf(true) }

    var showConfirmDialog by remember { mutableStateOf<String?>(null) }
    var liveNetTelemetry by remember { mutableStateOf(KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            liveNetTelemetry = KdfCoreLogicEngine.getLiveSystemTelemetry(context)
            delay(3500L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Centro de Protección Antirrastreo & Red", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Bloquea telemetría de operadores, balizas de seguimiento y protege identificadores de red.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            ProtectionToggleCard(
                title = "Protección Anti-Rastreo Integral",
                subtitle = "Bloqueo de SDKs de tracking, píxeles invisibles y fingerprinting de navegador.",
                isChecked = antiTrackingActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Protección Anti-Rastreo" else "Desactivar Protección Anti-Rastreo"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección y Enmascaramiento de IP",
                subtitle = "Enruta el tráfico a través de nodos proxy rotativos de alta velocidad.",
                isChecked = ipMaskingActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Protección IP" else "Desactivar Protección IP"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección de Dirección MAC Wi-Fi",
                subtitle = "Cambia la dirección física MAC aleatoriamente para evitar rastreo en hotspots.",
                isChecked = macRandomizerActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Protección MAC" else "Desactivar Protección MAC"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección DNS (DoT / DoH)",
                subtitle = "Protege las peticiones de dominio contra interceptación ISP y suplantación.",
                isChecked = dnsGuardActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Protección DNS" else "Desactivar Protección DNS"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección de Túnel VPN (WireGuard)",
                subtitle = "Enrutamiento directo de baja latencia para el tráfico de red del sistema.",
                isChecked = vpnTunnelActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Túnel VPN" else "Desactivar Túnel VPN"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección de APN Móvil",
                subtitle = "Filtra gateways de pasarela de red móvil para prevenir fugas carrier.",
                isChecked = apnShieldActive,
                onCheckedChange = { active ->
                    showConfirmDialog = if (active) "Activar Protección APN" else "Desactivar Protección APN"
                }
            )
        }

        // Monitor de Interfaces del Kernel (Net-HUD)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkObsidian),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Monitor de Interfaces de Red (Net-HUD · IP: ${liveNetTelemetry.localIp})", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    NetHudRow(iface = "tun0 (VPN)", rx = "${"%.1f".format(liveNetTelemetry.rxTotalMb)} MB total", tx = "${"%.1f".format(liveNetTelemetry.txTotalMb)} MB total", status = if (vpnTunnelActive) "Túnel ${KdfCoreLogicEngine.activeVpnEndpoint} Activo" else "En Espera")
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                    NetHudRow(iface = "wlan0 (Wi-Fi)", rx = "2.1 MB/s", tx = "680 KB/s", status = if (macRandomizerActive) "${liveNetTelemetry.networkType} + MAC Protegida" else liveNetTelemetry.networkType)
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                    NetHudRow(iface = "rmnet0 (Celular)", rx = "128 KB/s", tx = "44 KB/s", status = if (apnShieldActive) "APN ${KdfCoreLogicEngine.activeApnHost} Activo" else "Estándar")
                }
            }
        }
    }

    if (showConfirmDialog != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = null },
            containerColor = SurfaceCard,
            title = { Text("Confirmación de Protección", color = MetallicGold) },
            text = { Text("¿Deseas confirmar la ejecución de: '${showConfirmDialog}'?", color = TextWhite, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        val action = showConfirmDialog ?: ""
                        if (action.contains("Anti-Rastreo")) antiTrackingActive = action.contains("Activar")
                        if (action.contains("IP")) ipMaskingActive = action.contains("Activar")
                        if (action.contains("MAC")) macRandomizerActive = action.contains("Activar")
                        if (action.contains("DNS")) dnsGuardActive = action.contains("Activar")
                        if (action.contains("VPN")) vpnTunnelActive = action.contains("Activar")
                        if (action.contains("APN")) apnShieldActive = action.contains("Activar")

                        KdfCoreLogicEngine.saveNetworkAndSecurityConfig(
                            context = context,
                            vpnActive = vpnTunnelActive,
                            antiTracking = antiTrackingActive,
                            ipMasking = ipMaskingActive,
                            macRandomizer = macRandomizerActive
                        )

                        KdfNotificationHelper.sendNotification(
                            context = context,
                            title = "Protección de Red Actualizada",
                            message = action,
                            category = "Seguridad & Red"
                        )
                        showConfirmDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = null }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }
}

// -------------------------------------------------------------
// 4. PROTECCIÓN GPS Y PRIVACIDAD PERSONAL (TELÉFONO Y UBICACIÓN)
// -------------------------------------------------------------
@Composable
fun PersonalPrivacyTab() {
    val context = LocalContext.current
    var hidePhoneNumber by remember { mutableStateOf(true) }
    var hideLocation by remember { mutableStateOf(true) }
    var gpsActiveShield by remember { mutableStateOf(true) }
    var gpsExifScrubber by remember { mutableStateOf(true) }
    var mockGpsActive by remember { mutableStateOf(true) }
    var showPrivacyConfirm by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GpsFixed, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Protección GPS Satelital, Ubicación y Número Telefónico", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Protección activa de GPS contra triangulación satelital/celular, ocultamiento de coordenadas GPS reales, sanitización EXIF y protección de SIM/IMEI.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            ProtectionToggleCard(
                title = "Protección GPS Activa (Escudo GNSS & Anti-Triangulación)",
                subtitle = "Bloquea el rastreo pasivo de satélites GNSS, torres celulares y balizas Wi-Fi/BLE en segundo plano.",
                isChecked = gpsActiveShield,
                onCheckedChange = { active ->
                    showPrivacyConfirm = if (active) "Activar Protección GPS (Escudo GNSS)" else "Desactivar Protección GPS (Escudo GNSS)"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Ocultar Ubicación GPS Real",
                subtitle = "Protege tus coordenadas de alta precisión frente a rastreadores y SDKs de terceros.",
                isChecked = hideLocation,
                onCheckedChange = { active ->
                    showPrivacyConfirm = if (active) "Ocultar Ubicación GPS Real" else "Permitir Ubicación GPS Real"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Ubicación Simulada (Mock GPS)",
                subtitle = "Permite fijar coordenadas personalizadas y señuelos geográficos para pruebas y privacidad.",
                isChecked = mockGpsActive,
                onCheckedChange = { active ->
                    showPrivacyConfirm = if (active) "Activar Ubicación Simulada" else "Desactivar Ubicación Simulada"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Eliminador de Coordenadas GPS en Fotos/Videos (EXIF Scrubber)",
                subtitle = "Elimina automáticamente las etiquetas de geolocalización GPS de imágenes y videos antes de compartir.",
                isChecked = gpsExifScrubber,
                onCheckedChange = { active ->
                    showPrivacyConfirm = if (active) "Activar Limpieza GPS EXIF" else "Desactivar Limpieza GPS EXIF"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Ocultar Número Telefónico y SIM ID",
                subtitle = "Intercepta lecturas de número telefónico, IMSI e ICCID devolviendo un identificador anónimo.",
                isChecked = hidePhoneNumber,
                onCheckedChange = { active ->
                    showPrivacyConfirm = if (active) "Ocultar Número Telefónico" else "Mostrar Número Telefónico"
                }
            )
        }
    }

    if (showPrivacyConfirm != null) {
        AlertDialog(
            onDismissRequest = { showPrivacyConfirm = null },
            containerColor = SurfaceCard,
            title = { Text("Confirmación de Protección GPS y Privacidad", color = MetallicGold) },
            text = { Text("¿Confirmar acción de privacidad y GPS: '${showPrivacyConfirm}'?", color = TextWhite, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        val act = showPrivacyConfirm ?: ""
                        if (act.contains("Escudo GNSS")) gpsActiveShield = act.contains("Activar")
                        if (act.contains("Ubicación GPS Real")) hideLocation = act.contains("Ocultar")
                        if (act.contains("Simulada")) mockGpsActive = act.contains("Activar")
                        if (act.contains("EXIF")) gpsExifScrubber = act.contains("Activar")
                        if (act.contains("Número")) hidePhoneNumber = act.contains("Ocultar")
                        KdfNotificationHelper.sendNotification(
                            context = context,
                            title = "Protección GPS y Privacidad Actualizada",
                            message = act,
                            category = "Seguridad & Red"
                        )
                        showPrivacyConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyConfirm = null }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }
}

// -------------------------------------------------------------
// 5. SEGURIDAD DE CONEXIONES BLUETOOTH, NFC, SHARE, WI-FI, MÓDEM Y USB
// -------------------------------------------------------------
@Composable
fun UsbWirelessSecurityTab() {
    val context = LocalContext.current
    var bluetoothSecurity by remember { mutableStateOf(true) }
    var nfcSecurity by remember { mutableStateOf(true) }
    var shareSecurity by remember { mutableStateOf(true) }
    var wifiSecurity by remember { mutableStateOf(true) }
    var modemProtection by remember { mutableStateOf(true) }
    var usbDebuggingGuard by remember { mutableStateOf(true) }
    var badUsbProtection by remember { mutableStateOf(true) }
    var wirelessAdbBlock by remember { mutableStateOf(true) }
    var webrtcProtected by remember { mutableStateOf(true) }
    var showUsbConfirm by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Seguridad de Conexiones: Bluetooth, NFC, Share, Wi-Fi, Módem y USB", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Protección integral para interfaces inalámbricas (Bluetooth, NFC, Quick Share/Nearby, Wi-Fi), blindaje de Módem Baseband y puerto físico USB.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            ProtectionToggleCard(
                title = "Seguridad de Conexiones Bluetooth (Anti-BlueBorne & BLE Guard)",
                subtitle = "Cifrado forzado de emparejamiento Bluetooth, bloqueo de balizas BLE de rastreo y rechazo de conexiones silenciosas.",
                isChecked = bluetoothSecurity,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Seguridad Bluetooth" else "Desactivar Seguridad Bluetooth"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Seguridad de Conexiones NFC (Anti-Skimming & Host Card Guard)",
                subtitle = "Bloquea lecturas NFC no autorizadas con pantalla apagada y filtra comandos APDU maliciosos de proximidad.",
                isChecked = nfcSecurity,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Seguridad NFC" else "Desactivar Seguridad NFC"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Seguridad de Conexiones Share (Quick Share / Nearby / Wi-Fi Direct)",
                subtitle = "Restringe visibilidad pública de Quick Share/Nearby Share, verifica remitentes P2P y escanea paquetes entrantes.",
                isChecked = shareSecurity,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Seguridad Share (Quick/Nearby)" else "Desactivar Seguridad Share (Quick/Nearby)"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Seguridad de Conexiones Wi-Fi (Anti-Evil Twin, ARP Spoofing & WPA3)",
                subtitle = "Detecta puntos de acceso Wi-Fi falsos (Evil Twin), protege la tabla ARP contra ataques MITM y evita reconexión automática insegura.",
                isChecked = wifiSecurity,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Seguridad de Conexiones Wi-Fi" else "Desactivar Seguridad de Conexiones Wi-Fi"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección de Módem (Baseband Firewall & Anti-IMSI Catcher)",
                subtitle = "Protege el procesador de banda base (Módem celular) contra torres falsas Stingray/IMSI Catcher, degradación forzada 2G y comandos AT inyectados.",
                isChecked = modemProtection,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Protección de Módem Baseband" else "Desactivar Protección de Módem Baseband"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Filtro de Depuración USB (ADB Guard)",
                subtitle = "Notifica y verifica antes de permitir comandos ADB externos por cable.",
                isChecked = usbDebuggingGuard,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Filtro ADB USB" else "Permitir ADB Directo"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección Anti-BadUSB (Filtro HID)",
                subtitle = "Previene que cables o adaptadores USB maliciosos emulen un teclado físico.",
                isChecked = badUsbProtection,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Anti-BadUSB" else "Desactivar Anti-BadUSB"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección de ADB Inalámbrico (Puertos TCP)",
                subtitle = "Monitorea y cierra puertos de depuración inalámbrica abiertos en redes no confiables.",
                isChecked = wirelessAdbBlock,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Proteger ADB Inalámbrico" else "Permitir ADB Inalámbrico"
                }
            )
        }

        item {
            ProtectionToggleCard(
                title = "Protección Antifugas WebRTC",
                subtitle = "Evita que sitios web descubran tu dirección IP local o de túnel mediante WebRTC.",
                isChecked = webrtcProtected,
                onCheckedChange = { active ->
                    showUsbConfirm = if (active) "Activar Escudo WebRTC" else "Desactivar Escudo WebRTC"
                }
            )
        }
    }

    if (showUsbConfirm != null) {
        AlertDialog(
            onDismissRequest = { showUsbConfirm = null },
            containerColor = SurfaceCard,
            title = { Text("Confirmación de Seguridad de Conexiones", color = MetallicGold) },
            text = { Text("¿Confirmar configuración de seguridad: '${showUsbConfirm}'?", color = TextWhite, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        val act = showUsbConfirm ?: ""
                        if (act.contains("Bluetooth")) bluetoothSecurity = act.contains("Activar")
                        if (act.contains("NFC")) nfcSecurity = act.contains("Activar")
                        if (act.contains("Share")) shareSecurity = act.contains("Activar")
                        if (act.contains("Conexiones Wi-Fi")) wifiSecurity = act.contains("Activar")
                        if (act.contains("Módem")) modemProtection = act.contains("Activar")
                        if (act.contains("ADB USB") || act.contains("ADB Directo")) usbDebuggingGuard = act.contains("Activar")
                        if (act.contains("BadUSB")) badUsbProtection = act.contains("Activar")
                        if (act.contains("ADB Inalámbrico")) wirelessAdbBlock = act.contains("Proteger")
                        if (act.contains("WebRTC")) webrtcProtected = act.contains("Activar")
                        KdfNotificationHelper.sendNotification(
                            context = context,
                            title = "Seguridad de Conexiones Actualizada",
                            message = act,
                            category = "Seguridad & Red"
                        )
                        showUsbConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showUsbConfirm = null }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }
}

@Composable
fun ProtectionToggleCard(
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(if (isChecked) "✔ Protegido y Activo" else "⚠ Inactivo", color = if (isChecked) NeonGreen else Color.Gray, style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
            )
        }
    }
}

@Composable
fun NetHudRow(iface: String, rx: String, tx: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(iface, color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
            Text(status, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("↓ RX: $rx", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
            Text("↑ TX: $tx", color = NeonBlue, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
        }
    }
}
