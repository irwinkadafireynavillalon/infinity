package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Pestaña 1: KDF-Tools Laboratorio USB
 */
@Composable
fun KdfToolsUsbLabScreen(
    onExecuteAction: (String) -> Unit
) {
    var selectedBrand by remember { mutableStateOf("Motorola Moto G / Edge") }
    var selectedCategory by remember { mutableStateOf("Smartphones") }
    var selectedProcessor by remember { mutableStateOf("MediaTek Helio G85 / Dimensity") }
    var consoleLogs by remember { mutableStateOf("[$] Laboratorio USB KDF-Tools inicializado. Conecta dispositivo por cable OTG.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tarjeta de Dispositivo Objetivo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurfaceElevated)
                .border(1.dp, StatusOnlineGreen, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "📱 DISPOSITIVO OBJETIVO USB",
                color = StatusOnlineGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "• Categoría: $selectedCategory\n• Marca: $selectedBrand\n• Chip: $selectedProcessor",
                color = Color.White,
                fontSize = 13.sp
            )
        }

        // Operaciones Rápidas USB
        Text(
            text = "⚡ OPERACIONES POR USB (FUNCIÓN 1 & 3):",
            color = CyberGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )

        val usbOps = listOf(
            "🔍 Diagnóstico USB Completo (lsusb / adb / fastboot)" to "ejecuta kdf-studio func1 diag",
            "🔓 Bypass FRP Universal (Cuenta Google)" to "ejecuta kdf-studio func3 usb frp_bypass",
            "📡 Reparación de Red / IMEI / NVRAM" to "ejecuta kdf-studio func3 usb imei_network",
            "🛡️ Desbloqueo PayJoy / MDM Lock" to "ejecuta kdf-studio func3 usb payjoy_mdm_unlock",
            "🍎 Bypass iCloud / iOS USB" to "ejecuta kdf-studio func3 usb icloud_ios_bypass",
            "⚡ Qualcomm EDL 9008 Sahara Flasher" to "ejecuta kdf-studio func3 usb edl_flasher",
            "🔥 Flasheo de Firmware / GSI AOSP" to "ejecuta kdf-studio func3 usb flash_firmware",
            "🔓 Desbloqueo de Bootloader" to "ejecuta kdf-studio func3 usb bootloader_unlock",
            "🧹 Limpieza de Memoria y Particiones Caché" to "ejecuta kdf-studio func3 usb clean_memory",
            "🛡️ Activar Modo Seguro USB" to "ejecuta kdf-studio func3 usb enter_safe_mode"
        )

        usbOps.forEach { (label, cmd) ->
            Button(
                onClick = {
                    consoleLogs += "\n[Ejecutando] $label..."
                    onExecuteAction(cmd)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberSurfaceDark,
                    contentColor = StatusOnlineGreen
                )
            ) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Terminal de Auditoría USB
        Text(
            text = "📟 CONSOLA DE AUDITORÍA USB EN VIVO:",
            color = StatusOnlineGreen,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF050811))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Text(
                text = consoleLogs,
                color = StatusOnlineGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
}

/**
 * Pestaña 2: KDF-Studio Workspace & Editor de Código
 */
@Composable
fun KdfStudioWorkspaceScreen(
    onExecuteAction: (String) -> Unit
) {
    var currentFilePath by remember { mutableStateOf("/data/data/com.termux/files/home/servidor_eterno/app.py") }
    var codeText by remember { mutableStateOf("# KDF-Studio Workspace & Editor de Código\n# Servidor :8888 y Orquestador :4250\nimport os\nimport sys\n\nprint('KDF-Studio listo.')") }
    var studioConsole by remember { mutableStateOf("[$] Workspace de proyectos activo.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra de Archivos Rápidos
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val quickFiles = listOf(
                "📄 app.py" to "/data/data/com.termux/files/home/servidor_eterno/app.py",
                "📄 kdf_orchestrator_core.py" to "/data/data/com.termux/files/home/servidor_eterno/kdf_orchestrator_core.py",
                "⚙️ .env" to "/data/data/com.termux/files/home/.kdf-studio/.env",
                "🔑 Licencias" to "/data/data/com.termux/files/home/Enpresa-O/05_Boveda_y_Documentacion/KDF_CONFIG_VAULT/kdf_app_licenses.json",
                "🛠️ build.sh" to "/data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/build_kdf_nexus.sh"
            )
            quickFiles.forEach { (name, path) ->
                Button(
                    onClick = {
                        currentFilePath = path
                        studioConsole += "\n[Abriendo] $path..."
                        onExecuteAction("head -n 80 $path")
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberSurfaceElevated,
                        contentColor = CyberGold
                    ),
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Text(name, fontSize = 11.sp)
                }
            }
        }

        // Editor de Código
        OutlinedTextField(
            value = codeText,
            onValueChange = { codeText = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            textStyle = LocalTextStyle.current.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Color(0xFFE2E8F0)
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF070911),
                unfocusedContainerColor = Color(0xFF070911),
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberSurfaceElevated
            )
        )

        // Botones de Acción (Guardar, Compilar APK, Comando CLI)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    studioConsole += "\n[Guardando cambios] $currentFilePath"
                    onExecuteAction("guardar $currentFilePath")
                },
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusOnlineGreen,
                    contentColor = Color.Black
                )
            ) {
                Text("💾 Guardar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    studioConsole += "\n[Iniciando compilación nativa APK] aapt2 + javac + dx + apksigner..."
                    onExecuteAction("bash /data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/KDF_AI_Studio_Suite/build_kdf_nexus.sh")
                },
                modifier = Modifier.weight(1.3f).height(42.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberPurple,
                    contentColor = CyberGold
                )
            ) {
                Text("📦 Compilar APK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    onExecuteAction("ejecuta kdf-studio status")
                },
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberSurfaceDark,
                    contentColor = CyberCyan
                )
            ) {
                Text("🛠️ CLI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Consola KDF-Studio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF04060C))
                .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            Text(
                text = studioConsole,
                color = CyberCyan,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
}

/**
 * Pestaña 3: Servidor (:8888), Orquestador (:4250) y Control de Termux
 */
@Composable
fun KdfServerTermuxScreen(
    onExecuteAction: (String) -> Unit
) {
    var termuxConsole by remember { mutableStateOf("[$] Termux Controller listo en segundo plano.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberDeepBlack)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tarjeta de Estado Servidor & Orquestador
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurfaceElevated)
                .border(1.dp, CyberCyan, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "⚡ SERVIDOR MAESTRO & ORQUESTADOR IA",
                color = CyberCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "• Servidor: Puerto :8888 (Multi-Enlace 127.0.0.1, 192.168.100.17, 10.88.0.1)\n• Orquestador IA Local: Puerto :4250 (5 Modelos GGUF)\n• KDF Enhancer: Flux-Prompt-Enhance.Q4_K_M + EDSR_x4 (Activo)\n• Orquestador Cloud: Gemini 2.5 Flash (5 Cuentas en Rotación)\n• Escudo DNS: AdGuard 94.140.14.14 (Anti-Rastreo Blindado)",
                color = Color.White,
                fontSize = 12.sp
            )
        }

        // Acciones Rápidas en Segundo Plano
        Text(
            text = "🐧 ACCIONES Y DAEMONS EN TERMUX (2º PLANO):",
            color = CyberGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )

        val serverActions = listOf(
            "⚙️ Ajustes & Administración del Servidor (:8888/:4250)" to "servidor admin",
            "🧠 Cambiar Modelo Local en :4250 (qwen2.5-1.5b / gemma-2-2b / llama-3.2-1b)" to "cambiar modelo",
            "✨ KDF Enhancer: Mejorar Calidad 4K (EDSR_x4 + LapSRN_x4)" to "kdf enhancer",
            "⚡ Activar Antigravity CLI (agy) en 2º Plano" to "activar agy",
            "🚀 Levantar Servidor en Termux en 2º Plano" to "levantar servidor",
            "🛡️ Verificar Escudo Interno AdGuard DNS (94.140.14.14)" to "verificar dns",
            "🔒 Auditar Función 5 (Candados y Arquitectura)" to "auditar func5",
            "🐧 Auto-Setup Termux (Verificar e Instalar Paquetes Faltantes)" to "termux auto setup",
            "👑 Vincular mis 5 Cuentas Maestras Google AI Studio" to "vincular cuentas"
        )

        serverActions.forEach { (label, cmd) ->
            Button(
                onClick = {
                    termuxConsole += "\n[Comando] $label..."
                    onExecuteAction(cmd)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberSurfaceDark,
                    contentColor = CyberCyan
                )
            ) {
                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Consola de Salida de Termux
        Text(
            text = "📟 SALIDA EN TIEMPO REAL DE TERMUX:",
            color = CyberCyan,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF050811))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Text(
                text = termuxConsole,
                color = CyberCyan,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
}
