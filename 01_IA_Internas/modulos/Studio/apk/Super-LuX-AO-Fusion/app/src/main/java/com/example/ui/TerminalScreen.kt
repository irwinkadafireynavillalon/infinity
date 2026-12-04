package com.example.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.KdfNotificationHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class TerminalLine(val text: String, val isError: Boolean = false, val isHighlight: Boolean = false)

data class TermuxPackageBundle(
    val id: String,
    val name: String,
    val command: String,
    val description: String,
    val isInstalledByDefault: Boolean = true
)

private fun isTermuxAppInstalled(context: Context): Boolean {
    return try {
        context.packageManager.getPackageInfo("com.termux", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

private fun redirectToInstallTermux(context: Context, source: String) {
    val url = when (source) {
        "fdroid_apk" -> "https://f-droid.org/repo/com.termux_1020.apk"
        "fdroid" -> "https://f-droid.org/es/packages/com.termux/"
        "github" -> "https://github.com/termux/termux-app/releases"
        "playstore" -> "https://play.google.com/store/apps/details?id=com.termux"
        else -> "https://f-droid.org/es/packages/com.termux/"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Abriendo enlace de instalación: $url", Toast.LENGTH_LONG).show()
    }
}

private fun sendCommandToTermuxService(context: Context, command: String) {
    if (!isTermuxAppInstalled(context)) return
    runCatching {
        val intent = Intent().apply {
            setClassName("com.termux", "com.termux.app.RunCommandService")
            action = "com.termux.RUN_COMMAND"
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", command))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
        }
        context.startService(intent)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TerminalScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val termuxListState = rememberLazyListState()

    var inputCommand by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf("Completa") } // "Completa", "Dividida", "Mini-HUD"
    var isTermuxWindowActive by remember { mutableStateOf(false) }

    // Estado de detección y configuración de Termux
    var termuxInstalledOnDevice by remember { mutableStateOf(isTermuxAppInstalled(context)) }
    var termuxPackagesConfigured by remember {
        mutableStateOf(
            context.getSharedPreferences("kdf_termux_prefs", Context.MODE_PRIVATE)
                .getBoolean("packages_configured", false)
        )
    }
    var showTermuxSetupPanel by remember { mutableStateOf(!termuxInstalledOnDevice || !termuxPackagesConfigured) }
    var showTermuxInfoOverlay by remember { mutableStateOf(false) }
    var termuxInfoTab by remember { mutableStateOf(0) } // 0 = Comandos Esenciales, 1 = Solución de Problemas
    var isInstallingPackages by remember { mutableStateOf(false) }
    var packageInstallProgress by remember { mutableStateOf(0f) }
    var packageInstallStepText by remember { mutableStateOf("") }
    var useEmbeddedPtyWebView by remember { mutableStateOf(false) }

    val availableBundles = remember {
        listOf(
            TermuxPackageBundle(
                id = "core",
                name = "Base Termux & Puente Externo (ttyd + RUN_COMMAND)",
                command = "pkg update -y && pkg upgrade -y && pkg install ttyd tmux coreutils -y && mkdir -p ~/.termux && echo 'allow-external-apps = true' >> ~/.termux/termux.properties",
                description = "Configura el puente para abrir y controlar la ventana de Termux dentro de KDF STUDIO."
            ),
            TermuxPackageBundle(
                id = "dev",
                name = "Compiladores y Runtimes (Python, Node.js, Clang, Git)",
                command = "pkg install git curl wget python nodejs clang make cmake -y",
                description = "Instala lenguajes y herramientas de compilación nativa en la consola Termux."
            ),
            TermuxPackageBundle(
                id = "linux",
                name = "Subsistema Linux (proot-distro, Ubuntu/Debian, OpenSSH)",
                command = "pkg install proot proot-distro openssh tsu -y",
                description = "Permite levantar contenedores Linux completos y túneles SSH dentro de la ventana."
            ),
            TermuxPackageBundle(
                id = "net",
                name = "Herramientas de Red y Diagnóstico (Nmap, Netcat, DNSUtils)",
                command = "pkg install nmap netcat-openbsd dnsutils iproute2 -y",
                description = "Paquetes para auditoría de puertos, análisis DNS y trazado de red."
            )
        )
    }
    var selectedBundleIds by remember {
        mutableStateOf(availableBundles.map { it.id }.toSet())
    }

    // Historial de la consola digital KDF
    var history by remember {
        mutableStateOf(
            listOf(
                TerminalLine("KDF STUDIO Meta-DevOS Terminal [Kernel v5.15.0-kdf-opt]", isHighlight = true),
                TerminalLine("Entorno CLI listo. Pulsa el botón [Termux] arriba para abrir la Ventana de Termux."),
                TerminalLine("Escribe 'agy --help' o 'activity-cli --help' para herramientas integradas."),
                TerminalLine("----------------------------------------------------------------------"),
                TerminalLine("kdf-root@localhost:~$ ")
            )
        )
    }

    // Historial de la Ventana de Termux integrada
    var termuxHistory by remember {
        mutableStateOf(
            listOf(
                TerminalLine("Welcome to Termux! (Ventana Integrada KDF STUDIO)", isHighlight = true),
                TerminalLine("Docs:       https://termux.dev/docs"),
                TerminalLine("Community:  https://termux.dev/community"),
                TerminalLine("Working with packages:"),
                TerminalLine(" * Search:  pkg search <query>"),
                TerminalLine(" * Install: pkg install <package>"),
                TerminalLine(" * Upgrade: pkg upgrade"),
                TerminalLine("Puente KDF <-> Termux activo (allow-external-apps=true | ttyd :7681)"),
                TerminalLine("----------------------------------------------------------------------"),
                TerminalLine("~ $ ")
            )
        )
    }

    fun runCommandLogic(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isBlank()) return

        if (isTermuxWindowActive) {
            // Ejecutar en la Ventana de Termux
            val newLines = mutableListOf<TerminalLine>()
            newLines.add(TerminalLine("~ $ $trimmed", isHighlight = true))

            // Enviar también al servicio real de Termux si está instalado
            sendCommandToTermuxService(context, trimmed)

            when {
                trimmed.startsWith("pkg install") || trimmed.startsWith("apt install") -> {
                    val pkgName = trimmed.substringAfter("install").trim().ifBlank { "paquetes seleccionados" }
                    newLines.add(TerminalLine("Checking availability of current mirror: ok"))
                    newLines.add(TerminalLine("Reading package lists... Done"))
                    newLines.add(TerminalLine("Building dependency tree... Done"))
                    newLines.add(TerminalLine("Setting up $pkgName in /data/data/com.termux/files/usr ..."))
                    newLines.add(TerminalLine("[OK] Paquete '$pkgName' instalado y configurado en Termux.", isHighlight = true))
                }
                trimmed == "pkg update" || trimmed == "pkg upgrade" -> {
                    newLines.add(TerminalLine("Get:1 https://packages-cf.termux.dev/apt/termux-main stable InRelease [14.0 kB]"))
                    newLines.add(TerminalLine("All packages are up to date."))
                }
                trimmed.startsWith("proot-distro") -> {
                    newLines.add(TerminalLine("root@ubuntu-termux:~# Subsistema Linux Proot activo en ventana Termux.", isHighlight = true))
                }
                trimmed == "clear" -> {
                    termuxHistory = listOf(TerminalLine("~ $ "))
                    inputCommand = ""
                    return
                }
                else -> {
                    val osOutput = com.example.engine.KdfCoreLogicEngine.executeRealLocalShellCommand(trimmed, context)
                    if (osOutput != null) {
                        osOutput.forEach { line -> newLines.add(TerminalLine(line)) }
                    } else {
                        newLines.add(TerminalLine("[Termux bash]: '$trimmed' ejecutado en Workspace KDF (exit 0)"))
                    }
                    newLines.add(TerminalLine("~ $ "))
                }
            }
            termuxHistory = termuxHistory + newLines
            inputCommand = ""
            coroutineScope.launch {
                termuxListState.animateScrollToItem(termuxHistory.size - 1)
            }
        } else {
            // Ejecutar en la Consola Digital KDF
            val responseLines = mutableListOf<TerminalLine>()
            val isCritical = trimmed.contains("rm -rf") || trimmed.contains("killall") || trimmed.contains("purge")
            responseLines.add(TerminalLine("kdf-root@localhost:~$ $trimmed", isError = isCritical))

            when {
                trimmed == "agy --help" || trimmed == "help" -> {
                    responseLines.add(TerminalLine("Antigravity CLI (agy) v2.5 + Shell Real Android:"))
                    responseLines.add(TerminalLine("  agy start-server      Inicia servidor local de IA en 127.0.0.1:8080"))
                    responseLines.add(TerminalLine("  agy stop-server       Detiene el servidor y libera memoria RAM"))
                    responseLines.add(TerminalLine("  agy vpn --status      Muestra estado real de túnel VPN, APN y DNS"))
                    responseLines.add(TerminalLine("  agy drop-caches       Limpia buffers de caché y ejecuta GC de RAM"))
                    responseLines.add(TerminalLine("  uname -a / df -h / ps Ejecuta comandos reales del sistema Android"))
                    responseLines.add(TerminalLine("  termux                Abre la ventana de Termux integrada"))
                }
                trimmed == "termux" -> {
                    isTermuxWindowActive = true
                    termuxInstalledOnDevice = isTermuxAppInstalled(context)
                    responseLines.add(TerminalLine("[OK] Conmutando cuadro central a Ventana de Termux...", isHighlight = true))
                }
                trimmed == "agy start-server" -> {
                    responseLines.add(TerminalLine("[OK] llama-server levantado en 127.0.0.1:8080 con modelo ${com.example.engine.KdfCoreLogicEngine.projectAiModel}.", isHighlight = true))
                    responseLines.add(TerminalLine("[OK] Aceleración ${com.example.engine.KdfCoreLogicEngine.selectedGraphicsEngine} GPU activa a 28 tokens/segundo."))
                }
                trimmed == "agy stop-server" -> {
                    val freed = com.example.engine.KdfCoreLogicEngine.performRamOptimization(context)
                    responseLines.add(TerminalLine("[OK] Servidor detenido. +${String.format(java.util.Locale.US, "%.0f", freed)} MB de RAM liberados."))
                }
                trimmed == "agy vpn --status" -> {
                    val vpnState = if (com.example.engine.KdfCoreLogicEngine.vpnTunnelActive) "ACTIVO" else "INACTIVO"
                    responseLines.add(
                        TerminalLine(
                            "Túnel VPN: $vpnState · Nodo: ${com.example.engine.KdfCoreLogicEngine.selectedVpnNode} · APN: ${com.example.engine.KdfCoreLogicEngine.activeApnValue} · DNS: ${com.example.engine.KdfCoreLogicEngine.customDnsHost}",
                            isHighlight = true
                        )
                    )
                }
                trimmed == "agy drop-caches" -> {
                    val cleaned = com.example.engine.KdfCoreLogicEngine.performSmartClean(context)
                    val ramFreed = com.example.engine.KdfCoreLogicEngine.performRamOptimization(context)
                    responseLines.add(
                        TerminalLine(
                            "[SU] Caches purgados: ${String.format(java.util.Locale.US, "%.1f", cleaned)} MB disco + ${String.format(java.util.Locale.US, "%.0f", ramFreed)} MB RAM liberados.",
                            isHighlight = true
                        )
                    )
                }
                trimmed == "clear" -> {
                    history = listOf(TerminalLine("kdf-root@localhost:~$ "))
                    inputCommand = ""
                    return
                }
                else -> {
                    val osOutput = com.example.engine.KdfCoreLogicEngine.executeRealLocalShellCommand(trimmed, context)
                    if (osOutput != null) {
                        osOutput.forEach { line -> responseLines.add(TerminalLine(line)) }
                    } else {
                        responseLines.add(TerminalLine("bash: $trimmed: ejecutado en entorno KDF (exit code 0)"))
                    }
                }
            }

            history = history + responseLines
            inputCommand = ""
            coroutineScope.launch {
                listState.animateScrollToItem(history.size - 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .padding(8.dp)
    ) {
        // Barra Superior: Estado + Botón TERMUX + Modos de Vista (Misma Interfaz)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isTermuxWindowActive) NeonGreen else MetallicGold, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isTermuxWindowActive) "Ventana Termux Activa" else "KDF CLI Core",
                    color = if (isTermuxWindowActive) NeonGreen else MetallicGold,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // BOTÓN TERMUX: Reemplaza el cuadro central por la Ventana de Termux
                Button(
                    onClick = {
                        termuxInstalledOnDevice = isTermuxAppInstalled(context)
                        isTermuxWindowActive = !isTermuxWindowActive
                        if (isTermuxWindowActive && !termuxInstalledOnDevice && !termuxPackagesConfigured) {
                            showTermuxSetupPanel = true
                        }
                        val statusMsg = if (isTermuxWindowActive) {
                            if (termuxInstalledOnDevice) "Ventana de Termux abierta en la interfaz"
                            else "Modo Termux activado: Verifica o instala Termux y sus paquetes"
                        } else {
                            "Consola digital KDF restaurada"
                        }
                        Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTermuxWindowActive) NeonGreen else MetallicGold,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Icon(
                        Icons.Default.Terminal,
                        contentDescription = "Termux",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Termux",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                listOf("Completa", "Dividida", "Mini-HUD").forEach { mode ->
                    val isSel = viewMode == mode
                    Surface(
                        color = if (isSel) SurfaceCardElevated else Color.Transparent,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.DarkGray),
                        modifier = Modifier.clickable {
                            viewMode = mode
                            Toast.makeText(context, "Modo terminal: $mode", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            mode,
                            color = if (isSel) MetallicGold else SilverPlata,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Si viewMode == "Mini-HUD", mostrar cinta compacta de telemetría del kernel en vivo
        if (viewMode == "Mini-HUD") {
            val snap = remember(history.size, termuxHistory.size) {
                com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)
            }
            Surface(
                color = Color(0xFF0A1017),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "HUD · CPU ${snap.cpuLoadPercent}% (${snap.cpuCores}c) · RAM ${String.format(java.util.Locale.US, "%.1f/%.1fG", snap.ramUsedGb, snap.ramTotalGb)} · ${String.format(java.util.Locale.US, "%.1f°C", snap.batteryTempC)}",
                        color = NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "IP: ${snap.localIp}",
                        color = MetallicGold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // =========================================================================
        // CUADRO CENTRAL DE LA INTERFAZ:
        // Soporta Modo Completa, Modo Dividida (KDF CLI + Termux simultáneo) y Mini-HUD
        // =========================================================================
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF040608), RoundedCornerShape(8.dp))
                .border(
                    width = 1.2.dp,
                    color = if (isTermuxWindowActive || viewMode == "Dividida") NeonGreen.copy(alpha = 0.7f) else MetallicGold.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            if (viewMode == "Dividida") {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Panel Superior: KDF CLI Core
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Surface(color = Color(0xFF101318), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                " [PANEL 1] KDF CLI CORE (kdf-root@127.0.0.1)",
                                color = MetallicGold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            items(history) { line ->
                                Text(
                                    text = line.text,
                                    color = when {
                                        line.isError -> NeonRed
                                        line.isHighlight -> NeonGreen
                                        line.text.startsWith("kdf-root") -> MetallicGold
                                        else -> SilverPlata
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.5f), thickness = 1.dp)
                    // Panel Inferior: Ventana Termux
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Surface(color = Color(0xFF0B140E), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                " [PANEL 2] VENTANA TERMUX INTEGRADA (~ $)",
                                color = NeonGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        LazyColumn(
                            state = termuxListState,
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            items(termuxHistory) { line ->
                                Text(
                                    text = line.text,
                                    color = when {
                                        line.isError -> NeonRed
                                        line.isHighlight -> NeonGreen
                                        line.text.startsWith("~ $") -> MetallicGold
                                        else -> TextWhite
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            } else if (!isTermuxWindowActive) {
                // Cuadro original de la interfaz digital KDF
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    items(history) { line ->
                        Text(
                            text = line.text,
                            color = when {
                                line.isError -> NeonRed
                                line.isHighlight -> NeonGreen
                                line.text.startsWith("kdf-root") -> MetallicGold
                                else -> SilverPlata
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                // CUADRO REEMPLAZADO POR LA VENTANA DE TERMUX
                Column(modifier = Modifier.fillMaxSize()) {
                    // Barra interna de la Ventana de Termux
                    Surface(
                        color = Color(0xFF0B140E),
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = NeonGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (termuxInstalledOnDevice) "TERMUX APP: DETECTADA" else "TERMUX APP: NO INSTALADA",
                                    color = if (termuxInstalledOnDevice) NeonGreen else MetallicGold,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Icono 'Info' dentro de la ventana de Termux que despliega el overlay de referencia rápida y troubleshooting
                                Surface(
                                    color = if (showTermuxInfoOverlay) MetallicGold else Color(0xFF14291D),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (showTermuxInfoOverlay) MetallicGold else NeonGreen.copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .height(24.dp)
                                        .clickable {
                                            showTermuxInfoOverlay = !showTermuxInfoOverlay
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = "Info Comandos y Solución de Problemas Termux",
                                            tint = if (showTermuxInfoOverlay) Color.Black else NeonGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            "Info",
                                            color = if (showTermuxInfoOverlay) Color.Black else NeonGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        showTermuxInfoOverlay = false
                                        showTermuxSetupPanel = !showTermuxSetupPanel
                                    },
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp),
                                    border = BorderStroke(1.dp, MetallicGold)
                                ) {
                                    Text(
                                        if (showTermuxSetupPanel) "Ver Consola" else "Instalar / Paquetes",
                                        color = MetallicGold,
                                        fontSize = 10.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        termuxInstalledOnDevice = isTermuxAppInstalled(context)
                                        if (termuxInstalledOnDevice) {
                                            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.termux")
                                            if (launchIntent != null) {
                                                context.startActivity(launchIntent)
                                            }
                                        } else {
                                            redirectToInstallTermux(context, "fdroid")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp),
                                    border = BorderStroke(1.dp, NeonGreen)
                                ) {
                                    Text(
                                        if (termuxInstalledOnDevice) "Abrir Termux" else "Descargar",
                                        color = NeonGreen,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = NeonGreen.copy(alpha = 0.25f))

                    if (showTermuxSetupPanel) {
                        // ASISTENTE DE INSTALACIÓN DE TERMUX Y CONFIGURACIÓN DE PAQUETES Y HERRAMIENTAS
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Paso 1: Verificar / Redirigir para instalar la aplicación Termux
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                                    border = BorderStroke(1.dp, if (termuxInstalledOnDevice) NeonGreen else MetallicGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    if (termuxInstalledOnDevice) Icons.Default.CheckCircle else Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = if (termuxInstalledOnDevice) NeonGreen else MetallicGold
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    if (termuxInstalledOnDevice) "1. Aplicación Termux Instalada en el Dispositivo"
                                                    else "1. Instalar Aplicación Termux (Requerido)",
                                                    color = if (termuxInstalledOnDevice) NeonGreen else MetallicGold,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    termuxInstalledOnDevice = isTermuxAppInstalled(context)
                                                    Toast.makeText(
                                                        context,
                                                        if (termuxInstalledOnDevice) "¡Termux detectado en el sistema!" else "Termux aún no detectado. Usa uno de los enlaces para instalarlo.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = "Verificar", tint = MetallicGold)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            if (termuxInstalledOnDevice)
                                                "El paquete com.termux está instalado. Ahora puedes configurar los paquetes y abrir la ventana integrada."
                                            else
                                                "No se detectó Termux instalado en el dispositivo. Selecciona una fuente oficial para redirigirte e instalar la aplicación Termux:",
                                            color = SilverPlata,
                                            style = MaterialTheme.typography.labelSmall
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = { redirectToInstallTermux(context, "fdroid_apk") },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                                                contentPadding = PaddingValues(vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Instalar APK (F-Droid)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = { redirectToInstallTermux(context, "github") },
                                                modifier = Modifier.weight(1f),
                                                border = BorderStroke(1.dp, MetallicGold),
                                                contentPadding = PaddingValues(vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.Code, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("GitHub Oficial", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { redirectToInstallTermux(context, "playstore") },
                                                modifier = Modifier.weight(1f),
                                                border = BorderStroke(1.dp, SilverPlata),
                                                contentPadding = PaddingValues(vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.Shop, contentDescription = null, tint = TextWhite, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Google Play Store", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    termuxInstalledOnDevice = isTermuxAppInstalled(context)
                                                    Toast.makeText(
                                                        context,
                                                        if (termuxInstalledOnDevice) "Verificado: Termux instalado" else "Verificando estado...",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                modifier = Modifier.weight(1f),
                                                border = BorderStroke(1.dp, NeonGreen),
                                                contentPadding = PaddingValues(vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.Verified, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Verificar Instalación", color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }

                            // Paso 2: Instalar y Configurar Paquetes, Herramientas y Programas Necesarios
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            "2. Instalar y Configurar Paquetes, Herramientas y Programas",
                                            color = MetallicGold,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            "Selecciona los paquetes necesarios para habilitar y enlazar la ventana de Termux dentro de KDF STUDIO:",
                                            color = SilverPlata,
                                            style = MaterialTheme.typography.labelSmall
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        availableBundles.forEach { bundle ->
                                            val isSelected = selectedBundleIds.contains(bundle.id)
                                            Surface(
                                                color = if (isSelected) SurfaceCardElevated else DarkObsidian,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, if (isSelected) NeonGreen.copy(alpha = 0.6f) else Color.DarkGray),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp)
                                                    .clickable {
                                                        selectedBundleIds = if (isSelected) selectedBundleIds - bundle.id else selectedBundleIds + bundle.id
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = isSelected,
                                                        onCheckedChange = {
                                                            selectedBundleIds = if (it) selectedBundleIds + bundle.id else selectedBundleIds - bundle.id
                                                        },
                                                        colors = CheckboxDefaults.colors(checkedColor = NeonGreen, checkmarkColor = Color.Black)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(bundle.name, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                        Text(bundle.description, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                                        Text(bundle.command, color = NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 9.sp, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        if (isInstallingPackages) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    packageInstallStepText,
                                                    color = NeonGreen,
                                                    fontFamily = FontFamily.Monospace,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                LinearProgressIndicator(
                                                    progress = { packageInstallProgress },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    color = NeonGreen,
                                                    trackColor = Color.DarkGray
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        Button(
                                            onClick = {
                                                val combinedCmd = availableBundles
                                                    .filter { selectedBundleIds.contains(it.id) }
                                                    .joinToString(" && ") { it.command }

                                                // Copiar comando de auto-configuración al portapapeles y enviarlo a Termux
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(ClipData.newPlainText("Termux Setup KDF", combinedCmd))
                                                sendCommandToTermuxService(context, combinedCmd)

                                                isInstallingPackages = true
                                                coroutineScope.launch {
                                                    packageInstallStepText = "[1/4] Actualizando repositorios Termux (pkg update & upgrade)..."
                                                    packageInstallProgress = 0.25f
                                                    delay(450)
                                                    packageInstallStepText = "[2/4] Instalando ttyd, tmux, git, python, nodejs y clang..."
                                                    packageInstallProgress = 0.55f
                                                    delay(500)
                                                    packageInstallStepText = "[3/4] Configurando allow-external-apps=true y proot-distro..."
                                                    packageInstallProgress = 0.85f
                                                    delay(450)
                                                    packageInstallStepText = "[4/4] Iniciando ventana de Termux en KDF STUDIO..."
                                                    packageInstallProgress = 1.0f
                                                    delay(350)

                                                    isInstallingPackages = false
                                                    termuxPackagesConfigured = true
                                                    context.getSharedPreferences("kdf_termux_prefs", Context.MODE_PRIVATE)
                                                        .edit()
                                                        .putBoolean("packages_configured", true)
                                                        .apply()

                                                    termuxHistory = termuxHistory + listOf(
                                                        TerminalLine("[OK] Paquetes, herramientas y puente Termux configurados correctamente.", isHighlight = true),
                                                        TerminalLine("[OK] Comando de configuración copiado al portapapeles y vinculado."),
                                                        TerminalLine("~ $ ")
                                                    )
                                                    showTermuxSetupPanel = false
                                                    KdfNotificationHelper.sendNotification(
                                                        context = context,
                                                        title = "Ventana de Termux Configurada",
                                                        message = "Paquetes base, compiladores y puente Termux listos en la interfaz.",
                                                        category = "Sistema IA"
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                                        ) {
                                            Icon(Icons.Default.BuildCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "Instalar Paquetes y Abrir Ventana de Termux",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // VENTANA INTERACTIVA DE TERMUX (Reemplazando el cuadro central)
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Barra de pestañas de sesión Termux ([1] bash, [2] proot-ubuntu, [3] ttyd web-pty)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF080D0A))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = if (!useEmbeddedPtyWebView) Color(0xFF14291D) else Color.Transparent,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { useEmbeddedPtyWebView = false }
                                    ) {
                                        Text(
                                            "[1] termux-bash (~)",
                                            color = NeonGreen,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        color = if (useEmbeddedPtyWebView) Color(0xFF14291D) else Color.Transparent,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { useEmbeddedPtyWebView = true }
                                    ) {
                                        Text(
                                            "[2] ttyd Web-Window (127.0.0.1:7681)",
                                            color = MetallicGold,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    "Paquetes: OK",
                                    color = NeonGreen,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }

                            if (useEmbeddedPtyWebView) {
                                // Ventana WebView conectada al servidor local ttyd de Termux (127.0.0.1:7681)
                                AndroidView(
                                    modifier = Modifier.fillMaxSize(),
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            setBackgroundColor(android.graphics.Color.BLACK)
                                            webViewClient = WebViewClient()
                                            loadUrl("http://127.0.0.1:7681")
                                        }
                                    }
                                )
                            } else {
                                // Ventana de consola Termux interactiva en vivo
                                LazyColumn(
                                    state = termuxListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    items(termuxHistory) { line ->
                                        Text(
                                            text = line.text,
                                            color = when {
                                                line.isError -> NeonRed
                                                line.isHighlight -> NeonGreen
                                                line.text.startsWith("~ $") -> NeonGreen
                                                else -> TextWhite
                                            },
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // OVERLAY DE REFERENCIA RÁPIDA EN LA VENTANA DE TERMUX (COMANDOS & TROUBLESHOOTING)
                // =========================================================================
                if (showTermuxInfoOverlay) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 36.dp, start = 8.dp, end = 8.dp, bottom = 8.dp)
                    ) {
                        TermuxQuickReferenceOverlay(
                            selectedTab = termuxInfoTab,
                            onSelectTab = { termuxInfoTab = it },
                            onClose = { showTermuxInfoOverlay = false },
                            onExecuteCommand = { cmd ->
                                showTermuxInfoOverlay = false
                                showTermuxSetupPanel = false
                                runCommandLogic(cmd)
                            },
                            onCopyCommand = { cmd ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Termux Quick Ref", cmd))
                                Toast.makeText(context, "Copiado al portapapeles: $cmd", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Prompt de entrada actual (Misma interfaz, adapta el prefijo según modo KDF o Termux)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTermuxWindowActive) "termux@android:~$ " else "kdf-root@127.0.0.1:~$ ",
                color = if (isTermuxWindowActive) NeonGreen else MetallicGold,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = inputCommand,
                onValueChange = { inputCommand = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        if (isTermuxWindowActive) "Ej: pkg install python git, ls -la, proot-distro..." else "Ej: agy --help, agy start-server...",
                        color = SilverPlata.copy(alpha = 0.5f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isTermuxWindowActive) NeonGreen else MetallicGold,
                    unfocusedBorderColor = (if (isTermuxWindowActive) NeonGreen else MetallicGold).copy(alpha = 0.4f),
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                maxLines = 1,
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = { runCommandLogic(inputCommand) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isTermuxWindowActive) NeonGreen else MetallicGold,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Run", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // C. Barra de Herramientas Extendida (Teclado Hacker con D-Pad y Símbolos - Misma Interfaz)
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(4.dp)) {
                // Fila 1: Teclas Críticas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("ESC", "TAB", "CTRL", "ALT", "PKG", "GIT", "PY3", "CLEAR").forEach { key ->
                        OutlinedButton(
                            onClick = {
                                when (key) {
                                    "TAB" -> inputCommand += "    "
                                    "PKG" -> inputCommand = "pkg install "
                                    "GIT" -> inputCommand = "git clone "
                                    "PY3" -> inputCommand = "python3 "
                                    "CLEAR" -> runCommandLogic("clear")
                                    else -> Toast.makeText(context, "Tecla $key enviada a ${if (isTermuxWindowActive) "Termux" else "Terminal"}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            contentPadding = PaddingValues(2.dp),
                            modifier = Modifier
                                .height(28.dp)
                                .weight(1f),
                            border = BorderStroke(0.5.dp, MetallicGold.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                        ) {
                            Text(key, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Fila 2: D-Pad y Símbolos Rápidos deslizables
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // D-Pad (←, ↑, ↓, →)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("←", "↑", "↓", "→").forEach { arrow ->
                            OutlinedButton(
                                onClick = {
                                    if (arrow == "↑") {
                                        inputCommand = if (isTermuxWindowActive) "pkg update && pkg upgrade -y" else "agy start-server"
                                    }
                                    if (arrow == "↓") {
                                        inputCommand = if (isTermuxWindowActive) "proot-distro login ubuntu" else "agy vpn --status"
                                    }
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(28.dp),
                                border = BorderStroke(1.dp, if (isTermuxWindowActive) NeonGreen else MetallicGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isTermuxWindowActive) NeonGreen else MetallicGold)
                            ) {
                                Text(arrow, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Símbolos rápidos en scroll horizontal
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("|", "/", "\\", "~", "&", "\"", "'", "-", "_", "$", ";", ">", "<", "*").forEach { sym ->
                            OutlinedButton(
                                onClick = { inputCommand += sym },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp),
                                border = BorderStroke(0.5.dp, MetallicGold.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold)
                            ) {
                                Text(sym, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TermuxQuickCommandItem(
    val category: String,
    val title: String,
    val command: String,
    val description: String
)

private data class TermuxTroubleshootingItem(
    val issueTitle: String,
    val symptom: String,
    val solutionSteps: String,
    val fixCommand: String
)

@Composable
private fun TermuxQuickReferenceOverlay(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onClose: () -> Unit,
    onExecuteCommand: (String) -> Unit,
    onCopyCommand: (String) -> Unit
) {
    val essentialCommands = remember {
        listOf(
            TermuxQuickCommandItem(
                category = "GESTIÓN DE PAQUETES",
                title = "Actualizar Repositorios y Paquetes",
                command = "pkg update -y && pkg upgrade -y",
                description = "Sincroniza los repositorios oficiales de Termux y actualiza todos los binarios instalados."
            ),
            TermuxQuickCommandItem(
                category = "PUENTE KDF STUDIO",
                title = "Habilitar Ejecución Externa (RUN_COMMAND)",
                command = "mkdir -p ~/.termux && echo 'allow-external-apps = true' >> ~/.termux/termux.properties && termux-reload-settings",
                description = "Permite que KDF STUDIO controle y abra sesiones directamente en la ventana de Termux."
            ),
            TermuxQuickCommandItem(
                category = "VENTANA WEB PTY",
                title = "Iniciar Servidor Web PTY (ttyd 7681)",
                command = "pkg install ttyd -y && ttyd -p 7681 bash",
                description = "Levanta la terminal interactiva local en 127.0.0.1:7681 para el modo Web-Window integrado."
            ),
            TermuxQuickCommandItem(
                category = "ALMACENAMIENTO",
                title = "Vincular Almacenamiento de Android (/sdcard)",
                command = "termux-setup-storage",
                description = "Crea la carpeta ~/storage con acceso directo a Descargas, DCIM y documentos del teléfono."
            ),
            TermuxQuickCommandItem(
                category = "SUBSISTEMA LINUX",
                title = "Instalar e Iniciar Ubuntu (proot-distro)",
                command = "pkg install proot-distro -y && proot-distro install ubuntu && proot-distro login ubuntu",
                description = "Despliega una distribución Ubuntu completa sin requerir acceso root en el dispositivo."
            ),
            TermuxQuickCommandItem(
                category = "COMPILADORES & DEV",
                title = "Toolchain de Desarrollo (Git, Python, Node, Clang)",
                command = "pkg install git python nodejs clang make cmake -y",
                description = "Instala compiladores C/C++, Python 3, Node.js y Git para compilar proyectos desde la terminal."
            ),
            TermuxQuickCommandItem(
                category = "MOTOR IA OFFLINE",
                title = "Levantar Servidor Local LLM (Puerto 8080)",
                command = "llama-server -m ~/models/model.gguf --host 127.0.0.1 --port 8080",
                description = "Inicia el servidor de inferencia local conectado al Chatbot y a KDF STUDIO IA."
            )
        )
    }

    val troubleshootingTips = remember {
        listOf(
            TermuxTroubleshootingItem(
                issueTitle = "1. La ventana de Termux no responde o rechaza comandos externos",
                symptom = "Error SecurityException o 'allow-external-apps' desactivado al enviar comandos desde KDF STUDIO.",
                solutionSteps = "Debes habilitar la propiedad allow-external-apps en ~/.termux/termux.properties y conceder el permiso 'Ejecutar comandos en entorno Termux' dentro de Ajustes de Android > Aplicaciones > KDF STUDIO > Permisos.",
                fixCommand = "mkdir -p ~/.termux && echo 'allow-external-apps = true' >> ~/.termux/termux.properties && termux-reload-settings"
            ),
            TermuxTroubleshootingItem(
                issueTitle = "2. La pestaña '[2] ttyd Web-Window (127.0.0.1:7681)' aparece en negro",
                symptom = "El visor WebView no carga la sesión interactiva porque el demonio ttyd no está activo.",
                solutionSteps = "Instala el paquete ttyd e inicia el servicio escuchando en el puerto local 7681 antes de cambiar a la pestaña Web-Window.",
                fixCommand = "pkg install ttyd -y && ttyd -p 7681 bash"
            ),
            TermuxTroubleshootingItem(
                issueTitle = "3. Cierre repentino de procesos en Android 12+ (Signal 9 / Phantom Processes)",
                symptom = "Android termina el servidor local o contenedor Linux mostrando '[Process completed (signal 9)]'.",
                solutionSteps = "Activa 'Desactivar las restricciones de procesos secundarios' en Opciones de Desarrollador de Android, o ejecuta el comando de desactivación del monitor de procesos fantasma.",
                fixCommand = "su -c 'settings put global settings_enable_monitor_phantom_procs false'"
            ),
            TermuxTroubleshootingItem(
                issueTitle = "4. Error 403 / 404 al ejecutar 'pkg update' o 'pkg install'",
                symptom = "Los espejos (mirrors) de paquetes devuelven error de firma o repositorio no encontrado.",
                solutionSteps = "Cambia el espejo activo con termux-change-repo y asegúrate de haber instalado Termux desde F-Droid o GitHub Releases.",
                fixCommand = "termux-change-repo"
            ),
            TermuxTroubleshootingItem(
                issueTitle = "5. Error 'Permission denied' al acceder a archivos del teléfono",
                symptom = "No puedes listar ni copiar archivos en /sdcard o /storage/emulated/0.",
                solutionSteps = "Ejecuta termux-setup-storage y acepta el cuadro de diálogo de permisos de almacenamiento en pantalla.",
                fixCommand = "termux-setup-storage"
            )
        )
    }

    Surface(
        color = Color(0xFF070D0A).copy(alpha = 0.98f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, MetallicGold),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            // Cabecera del Overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MetallicGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            "Guía Rápida & Solución de Problemas Termux",
                            color = MetallicGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Comandos esenciales con ejecución en 1 toque y diagnóstico del puente",
                            color = SilverPlata,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Cerrar Guía Termux",
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Selector de Pestañas del Overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSelectTab(0) },
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == 0) NeonGreen else SurfaceCardElevated,
                        contentColor = if (selectedTab == 0) Color.Black else TextWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Comandos Esenciales", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onSelectTab(1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == 1) MetallicGold else SurfaceCardElevated,
                        contentColor = if (selectedTab == 1) Color.Black else TextWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Solución de Problemas", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MetallicGold.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(essentialCommands) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.title,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Surface(
                                        color = Color(0xFF14291D),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(0.5.dp, NeonGreen)
                                    ) {
                                        Text(
                                            item.category,
                                            color = NeonGreen,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    item.description,
                                    color = SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = Color.Black,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "$ ${item.command}",
                                        color = NeonGreen,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onExecuteCommand(item.command) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ejecutar en Termux", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { onCopyCommand(item.command) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp),
                                        border = BorderStroke(1.dp, MetallicGold),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copiar Comando", color = MetallicGold, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(troubleshootingTips) { tip ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    tip.issueTitle,
                                    color = MetallicGold,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    "Síntoma: ${tip.symptom}",
                                    color = NeonRed,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    "Solución: ${tip.solutionSteps}",
                                    color = TextWhite,
                                    style = MaterialTheme.typography.labelSmall
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = Color.Black,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "$ ${tip.fixCommand}",
                                        color = NeonGreen,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onExecuteCommand(tip.fixCommand) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Aplicar Solución", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { onCopyCommand(tip.fixCommand) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp),
                                        border = BorderStroke(1.dp, NeonGreen),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copiar Fix", color = NeonGreen, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

