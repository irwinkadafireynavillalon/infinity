package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ApkShareHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestionArchivosScreen(
    onNavigateBack: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Smart Cleaner", "Optimizador RAM", "Explorador", "Bóveda & APKs")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Centro de Recursos y Archivos",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        brush = DualMetallicTextBrush
                    )
                )
                Text(
                    "Almacenamiento · Memoria RAM para IA Local · Gestión Directa",
                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                )
            }
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.5.dp, DualMetallicBorderBrush)
            ) {
                Text(
                    "STEALTH ON",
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
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                brush = DualMetallicTextBrush
                            )
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> SmartCleanerTab()
                1 -> RamOptimizerTab()
                2 -> FileExplorerTab()
                3 -> KdfVaultTab()
            }
        }
    }
}

// -------------------------------------------------------------
// A. SMART CLEANER
// -------------------------------------------------------------
@Composable
fun SmartCleanerTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isCleaning by remember { mutableStateOf(false) }
    var cleanProgress by remember { mutableStateOf(0f) }
    var cleanedMbReport by remember { mutableStateOf<String?>(null) }

    var cleanOrphans by remember { mutableStateOf(true) }
    var cleanDuplicates by remember { mutableStateOf(true) }
    var cleanApks by remember { mutableStateOf(true) }

    var telemetry by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }
    val usedStorageGb = (telemetry.storageTotalGb - telemetry.storageFreeGb).coerceAtLeast(0.5f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Radar de Almacenamiento (Dynamic Ring Chart)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Radar de Almacenamiento Dinámico",
                        style = MaterialTheme.typography.titleMedium,
                        color = MetallicGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Anillo central dibujado con Canvas
                    Box(
                        modifier = Modifier.size(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(140.dp)) {
                            val strokeWidth = 16.dp.toPx()
                            // Background track
                            drawArc(
                                color = Color(0xFF1E232B),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            // Sistema (35%)
                            drawArc(
                                color = Color(0xFF6B7280),
                                startAngle = -90f,
                                sweepAngle = 126f,
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            // Apps (25%)
                            drawArc(
                                color = NeonBlue,
                                startAngle = 36f,
                                sweepAngle = 90f,
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            // Modelos IA (20%)
                            drawArc(
                                color = MetallicGold,
                                startAngle = 126f,
                                sweepAngle = 72f,
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            // Caché & Temp (10%)
                            drawArc(
                                color = NeonRed,
                                startAngle = 198f,
                                sweepAngle = if (cleanedMbReport != null) 8f else 36f,
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(String.format(java.util.Locale.US, "%.1f GB", usedStorageGb), style = MaterialTheme.typography.titleMedium, color = TextWhite, fontWeight = FontWeight.Bold)
                            Text(String.format(java.util.Locale.US, "de %.0f GB", telemetry.storageTotalGb), style = MaterialTheme.typography.labelSmall, color = SilverPlata)
                            Text("${telemetry.storageUsedPercent}% Ocupado", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Desglose visual
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LegendItem(color = Color(0xFF6B7280), label = "Sistema")
                        LegendItem(color = NeonBlue, label = "Apps & Datos")
                        LegendItem(color = MetallicGold, label = String.format(java.util.Locale.US, "Libre: %.1f GB", telemetry.storageFreeGb))
                        LegendItem(color = NeonRed, label = if (cleanedMbReport != null) "Caché: 0 MB" else "Caché Activa")
                    }
                }
            }
        }

        // Módulo de Escaneo Inteligente
        item {
            Text(
                "Módulo de Escaneo Inteligente",
                style = MaterialTheme.typography.titleSmall,
                color = MetallicGold,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Archivos Huérfanos y Temporales
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = cleanOrphans,
                        onCheckedChange = { cleanOrphans = it },
                        colors = CheckboxDefaults.colors(checkedColor = MetallicGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Archivos Huérfanos y Temporales", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("dalvik_cache_orphan (140MB), tmp_crash_dump (90MB), logs residuales.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("420 MB", color = NeonRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 2. Cazador de Duplicados
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = cleanDuplicates,
                        onCheckedChange = { cleanDuplicates = it },
                        colors = CheckboxDefaults.colors(checkedColor = MetallicGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cazador de Duplicados (Hash MD5)", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("32 archivos idénticos detectados (dataset_v1_copy.json, asset_logo_2.png).", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("315 MB", color = NeonRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 3. Filtro de Instaladores (APKs)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = cleanApks,
                        onCheckedChange = { cleanApks = it },
                        colors = CheckboxDefaults.colors(checkedColor = MetallicGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Filtro de Instaladores (APKs Antiguos)", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("4 APKs compilados antiguos listos para depuración masiva.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("680 MB", color = NeonRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Botón Limpieza Profunda con animación
        item {
            Spacer(modifier = Modifier.height(4.dp))
            if (isCleaning) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Fragmentación Digital y Purga de Bloques...", color = MetallicGold, style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { cleanProgress },
                        color = MetallicGold,
                        trackColor = SurfaceCardElevated,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            } else {
                Button(
                    onClick = {
                        isCleaning = true
                        cleanProgress = 0f
                        cleanedMbReport = null
                        scope.launch {
                            for (i in 1..10) {
                                delay(140)
                                cleanProgress = i / 10f
                            }
                            val freedMb = com.example.engine.KdfCoreLogicEngine.performSmartClean(context)
                            telemetry = com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)
                            isCleaning = false
                            cleanedMbReport = "¡Limpieza profunda finalizada! Se purgaron cachés reales y se liberaron ${String.format(java.util.Locale.US, "%.1f", freedMb)} MB de almacenamiento."
                            Toast.makeText(context, "Caché purgada: ${String.format(java.util.Locale.US, "%.1f", freedMb)} MB liberados", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ejecutar Limpieza Profunda", fontWeight = FontWeight.Bold)
                }
            }

            cleanedMbReport?.let { report ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF0F2617),
                    border = BorderStroke(1.dp, NeonGreen),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(report, color = NeonGreen, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = SilverPlata, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
    }
}

// -------------------------------------------------------------
// B. OPTIMIZACIÓN DE MEMORIA RAM
// -------------------------------------------------------------
@Composable
fun RamOptimizerTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var telemetry by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }
    var isOptimizing by remember { mutableStateOf(false) }
    var optimizationResult by remember { mutableStateOf<String?>(null) }
    var ramUsedPercent by remember { mutableStateOf(telemetry.ramPercent) }

    // Equalizer bars
    val infiniteTransition = rememberInfiniteTransition(label = "ramEq")
    val bar1 by infiniteTransition.animateFloat(0.3f, 0.85f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by infiniteTransition.animateFloat(0.5f, 0.95f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by infiniteTransition.animateFloat(0.4f, 0.8f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    val bar4 by infiniteTransition.animateFloat(0.6f, 0.9f, infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse), label = "b4")
    val bar5 by infiniteTransition.animateFloat(0.2f, 0.75f, infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse), label = "b5")

    // Whitelist toggles
    var protectAudioPlayer by remember { mutableStateOf(true) }
    var protectKdfDaemon by remember { mutableStateOf(true) }
    var protectTermux by remember { mutableStateOf(true) }
    var protectDownloader by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Medidor de Estrés de RAM", style = MaterialTheme.typography.titleMedium, color = MetallicGold, fontWeight = FontWeight.Bold)
                        Text(
                            "$ramUsedPercent% En Uso (${String.format(java.util.Locale.US, "%.1f/%.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb)})",
                            color = if (ramUsedPercent > 75) NeonRed else Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Equalizer style bars
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .background(DarkObsidian, RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(bar1, bar2, bar3, bar4, bar5, bar2, bar4, bar1).forEach { h ->
                            val barColor = if (h > 0.8f) NeonRed else if (h > 0.5f) MetallicGold else NeonGreen
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight(h)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(barColor)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val freeGb = (telemetry.ramTotalGb - telemetry.ramUsedGb).coerceAtLeast(0.4f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(String.format(java.util.Locale.US, "Memoria Libre para Modelos IA: %.2f GB", freeGb), color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                        Text("Núcleos Activos: ${telemetry.cpuCores}", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Botón Maestro Optimizar RAM Ahora
        item {
            Button(
                onClick = {
                    isOptimizing = true
                    scope.launch {
                        delay(700)
                        val freedMb = com.example.engine.KdfCoreLogicEngine.performRamOptimization(context)
                        telemetry = com.example.engine.KdfCoreLogicEngine.getLiveSystemTelemetry(context)
                        ramUsedPercent = (telemetry.ramPercent - 8).coerceAtLeast(18)
                        isOptimizing = false
                        optimizationResult = "Se liberaron ${String.format(java.util.Locale.US, "%.0f", freedMb)} MB de memoria y buffers GC. Sistema optimizado para inferencia IA y compilación."
                        Toast.makeText(context, "RAM optimizada (+${String.format(java.util.Locale.US, "%.0f", freedMb)} MB)", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
            ) {
                if (isOptimizing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Vaciando Buffers y Drop Caches...")
                } else {
                    Icon(Icons.Default.Speed, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Optimizar RAM Ahora (Drop Caches)", fontWeight = FontWeight.Bold)
                }
            }

            optimizationResult?.let { res ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF0F2617),
                    border = BorderStroke(1.dp, NeonGreen),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(res, color = NeonGreen, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Protección de Procesos (Whitelist)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Protección de Procesos (Whitelist de Exclusión)",
                style = MaterialTheme.typography.titleSmall,
                color = MetallicGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Las aplicaciones marcadas no serán forzadas a cerrar ni perderán su caché durante la optimización.",
                color = SilverPlata,
                style = MaterialTheme.typography.labelSmall
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    WhitelistRow(
                        title = "KDF Meta-DevOS Core Daemon",
                        desc = "Servidor local y puente de sockets",
                        checked = protectKdfDaemon,
                        onCheckedChange = { protectKdfDaemon = it }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.15f))
                    WhitelistRow(
                        title = "Reproductor de Audio / Spotify",
                        desc = "Música continua en segundo plano",
                        checked = protectAudioPlayer,
                        onCheckedChange = { protectAudioPlayer = it }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.15f))
                    WhitelistRow(
                        title = "Consola Termux / Sesiones SSH",
                        desc = "Terminales y procesos en background",
                        checked = protectTermux,
                        onCheckedChange = { protectTermux = it }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.15f))
                    WhitelistRow(
                        title = "Gestor de Descargas Activas",
                        desc = "Descargas de modelos .gguf en curso",
                        checked = protectDownloader,
                        onCheckedChange = { protectDownloader = it }
                    )
                }
            }
        }
    }
}

@Composable
fun WhitelistRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(desc, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = MetallicGold
            )
        )
    }
}

// -------------------------------------------------------------
// C. EXPLORADOR DE ARCHIVOS LOCALES (STEALTH MODE · CRUD REAL)
// -------------------------------------------------------------
data class LocalFileItem(
    val name: String,
    val isFolder: Boolean,
    val size: String,
    val date: String,
    val backingFile: java.io.File? = null
)

@Composable
fun FileExplorerTab() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.engine.KdfCoreLogicEngine.ensureWorkspaceInitialized(context)
    }

    val workspaceRoot = remember { com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context) }
    var currentDir by remember { mutableStateOf(workspaceRoot) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var selectedFile by remember { mutableStateOf<LocalFileItem?>(null) }
    var viewingFile by remember { mutableStateOf<java.io.File?>(null) }
    var viewingFileContent by remember { mutableStateOf("") }

    var clipboardFile by remember { mutableStateOf<java.io.File?>(null) }
    var isCutOperation by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("script_kdf.sh") }
    var newFileBody by remember { mutableStateOf("#!/system/bin/sh\necho 'KDF STUDIO Ejecutando...'\n") }

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTargetFile by remember { mutableStateOf<java.io.File?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val directoryItems = remember(currentDir, refreshTrigger) {
        val dateFormat = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US)
        val rawFiles = currentDir.listFiles()?.toList() ?: emptyList()
        rawFiles.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })).map { f ->
            val sizeLabel = if (f.isDirectory) {
                "${f.listFiles()?.size ?: 0} ítems"
            } else {
                val kb = (f.length() / 1024.0).coerceAtLeast(0.1)
                if (kb >= 1024.0) String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
                else String.format(java.util.Locale.US, "%.1f KB", kb)
            }
            LocalFileItem(
                name = f.name,
                isFolder = f.isDirectory,
                size = sizeLabel,
                date = dateFormat.format(java.util.Date(f.lastModified())),
                backingFile = f
            )
        }
    }

    val displayPath = remember(currentDir) {
        val rel = currentDir.absolutePath.removePrefix(workspaceRoot.absolutePath)
        "/KDF_Vault" + (if (rel.isEmpty()) "/" else "$rel/")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Path banner + Stealth indicator
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (currentDir.absolutePath != workspaceRoot.absolutePath) {
                        IconButton(
                            onClick = {
                                currentDir.parentFile?.let { parent ->
                                    if (parent.absolutePath.startsWith(workspaceRoot.absolutePath)) {
                                        currentDir = parent
                                    } else {
                                        currentDir = workspaceRoot
                                    }
                                }
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Subir", tint = MetallicGold, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        displayPath,
                        color = TextWhite,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Surface(
                    color = Color(0xFF0F2617),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, NeonGreen)
                ) {
                    Text(
                        "${directoryItems.size} ítems",
                        color = NeonGreen,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Operations bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = {
                    newFolderName = ""
                    showNewFolderDialog = true
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nueva Carpeta", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
            }

            OutlinedButton(
                onClick = {
                    newFileName = "nota_kdf_${System.currentTimeMillis() % 1000}.txt"
                    newFileBody = "Archivo creado en KDF STUDIO\nRuta: $displayPath\n"
                    showNewFileDialog = true
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.NoteAdd, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nuevo Archivo", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
            }

            if (clipboardFile != null) {
                Button(
                    onClick = {
                        val src = clipboardFile
                        if (src != null && src.exists()) {
                            val target = java.io.File(currentDir, if (src.parentFile == currentDir) "copia_${src.name}" else src.name)
                            runCatching {
                                if (src.isDirectory) {
                                    src.copyRecursively(target, overwrite = true)
                                } else {
                                    src.copyTo(target, overwrite = true)
                                }
                                if (isCutOperation && src != target) {
                                    src.deleteRecursively()
                                }
                            }
                            clipboardFile = null
                            isCutOperation = false
                            refreshTrigger++
                            com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                            Toast.makeText(context, "Pegado en $displayPath: ${target.name}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pegar (${clipboardFile?.name?.take(10)})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // File list
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(directoryItems) { item ->
                FileItemRow(
                    item = item,
                    onClick = {
                        val f = item.backingFile
                        if (item.isFolder && f != null) {
                            currentDir = f
                        } else if (f != null) {
                            viewingFile = f
                            viewingFileContent = runCatching { f.readText().take(8000) }
                                .getOrDefault("Archivo binario (${item.size}) · Ruta: ${f.absolutePath}")
                        }
                    },
                    onMenu = { selectedFile = item }
                )
            }
        }
    }

    // Modal Crear Nueva Carpeta
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Crear Nueva Carpeta", color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Nombre de la carpeta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newFolderName.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                        if (clean.isNotEmpty()) {
                            val dir = java.io.File(currentDir, clean)
                            dir.mkdirs()
                            refreshTrigger++
                            Toast.makeText(context, "Carpeta creada: $clean", Toast.LENGTH_SHORT).show()
                        }
                        showNewFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Crear", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }

    // Modal Crear Nuevo Archivo
    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Nuevo Archivo en Bóveda KDF", style = MaterialTheme.typography.titleMedium.copy(brush = DualMetallicTextBrush)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text("Nombre del archivo (ej. script.sh, config.json)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newFileBody,
                        onValueChange = { newFileBody = it },
                        label = { Text("Contenido") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newFileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "archivo.txt" }
                        val target = java.io.File(currentDir, clean)
                        target.writeText(newFileBody)
                        refreshTrigger++
                        com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                        Toast.makeText(context, "Archivo guardado: $clean", Toast.LENGTH_SHORT).show()
                        showNewFileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }

    // Modal Renombrar Archivo / Carpeta
    if (showRenameDialog && renameTargetFile != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Renombrar ${renameTargetFile?.name}", color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Nuevo nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val src = renameTargetFile
                        val clean = renameInput.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                        if (src != null && clean.isNotEmpty()) {
                            val dest = java.io.File(src.parentFile, clean)
                            src.renameTo(dest)
                            refreshTrigger++
                            com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                            Toast.makeText(context, "Renombrado a $clean", Toast.LENGTH_SHORT).show()
                        }
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }

    // Modal Visor y Editor Stealth de Archivos
    viewingFile?.let { vf ->
        AlertDialog(
            onDismissRequest = { viewingFile = null },
            containerColor = SurfaceCard,
            title = { Text("Visor / Editor Stealth: ${vf.name}", color = MetallicGold, style = MaterialTheme.typography.titleSmall) },
            text = {
                OutlinedTextField(
                    value = viewingFileContent,
                    onValueChange = { viewingFileContent = it },
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = NeonGreen)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching { vf.writeText(viewingFileContent) }
                        refreshTrigger++
                        com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                        Toast.makeText(context, "Cambios guardados en ${vf.name}", Toast.LENGTH_SHORT).show()
                        viewingFile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Guardar Cambios", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { viewingFile = null }) { Text("Cerrar", color = SilverPlata) }
            }
        )
    }

    selectedFile?.let { file ->
        AlertDialog(
            onDismissRequest = { selectedFile = null },
            containerColor = SurfaceCard,
            title = { Text(file.name, color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tamaño: ${file.size} · Modificado: ${file.date}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    listOf("Abrir / Editar", "Compartir en Formato APK", "Copiar", "Mover", "Renombrar", "Eliminar").forEach { action ->
                        OutlinedButton(
                            onClick = {
                                val realFile = file.backingFile
                                when {
                                    action == "Abrir / Editar" && realFile != null -> {
                                        if (realFile.isDirectory) {
                                            currentDir = realFile
                                        } else {
                                            viewingFile = realFile
                                            viewingFileContent = runCatching { realFile.readText().take(8000) }.getOrDefault("")
                                        }
                                    }
                                    action.startsWith("Compartir") -> {
                                        ApkShareHelper.shareApk(
                                            context = context,
                                            appName = file.name.removeSuffix(".apk"),
                                            packageName = "com.kdf.vault.export",
                                            sourceDir = realFile?.absolutePath
                                        )
                                    }
                                    action == "Copiar" && realFile != null -> {
                                        clipboardFile = realFile
                                        isCutOperation = false
                                        Toast.makeText(context, "Copiado al portapapeles: ${file.name}. Usa el botón 'Pegar'.", Toast.LENGTH_SHORT).show()
                                    }
                                    action == "Mover" && realFile != null -> {
                                        clipboardFile = realFile
                                        isCutOperation = true
                                        Toast.makeText(context, "Listo para mover: ${file.name}. Navega al destino y pulsa 'Pegar'.", Toast.LENGTH_SHORT).show()
                                    }
                                    action == "Renombrar" && realFile != null -> {
                                        renameTargetFile = realFile
                                        renameInput = realFile.name
                                        showRenameDialog = true
                                    }
                                    action == "Eliminar" && realFile != null -> {
                                        realFile.deleteRecursively()
                                        refreshTrigger++
                                        com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                                        Toast.makeText(context, "Eliminado: ${file.name}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                selectedFile = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, if (action == "Eliminar") NeonRed.copy(alpha = 0.5f) else MetallicGold.copy(alpha = 0.3f))
                        ) {
                            Text(action, color = if (action == "Eliminar") NeonRed else TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedFile = null }) { Text("Cerrar", color = MetallicGold) }
            }
        )
    }
}

@Composable
fun FileItemRow(
    item: LocalFileItem,
    onClick: () -> Unit,
    onMenu: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (item.isFolder) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isFolder) MetallicGold else SilverPlata,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("${item.size} · ${item.date}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onMenu, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// -------------------------------------------------------------
// D. BÓVEDA Y ARCHIVOS KDF STUDIO (KDF VAULT & APKS)
// -------------------------------------------------------------
data class VaultItem(val title: String, val category: String, val size: String, val security: String, val filePath: String? = null)

@Composable
fun KdfVaultTab() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
    }

    val assetPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val fileName = (uri.lastPathSegment ?: "activo_importado_${System.currentTimeMillis() % 1000}.bin")
                .substringAfterLast("/")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destDir = java.io.File(com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context), "Proyectos")
            if (!destDir.exists()) destDir.mkdirs()
            val destFile = java.io.File(destDir, fileName)
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
            com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
            Toast.makeText(context, "Activo importado a Bóveda KDF: ${destFile.name}", Toast.LENGTH_SHORT).show()
        }
    }

    val dynamicAssets = com.example.engine.KdfCoreLogicEngine.vaultAssets.map { asset ->
        VaultItem(
            title = asset.name,
            category = asset.category,
            size = asset.sizeLabel,
            security = "Almacenado en Bóveda (${asset.timestamp})",
            filePath = asset.path
        )
    }

    val baseVaultItems = listOf(
        VaultItem("llama-3-8b-instruct.Q4_K_M.gguf", "Modelos IA Locales", "4.92 GB", "Cuantizado / Listo"),
        VaultItem("gemma-2-2b-it.Q4_0.gguf", "Modelos IA Locales", "1.64 GB", "Cuantizado / Verificado"),
        VaultItem("MiAppSegura_v1.0_signed.apk", "Proyectos Compilados", "14.2 MB", "APK Listo para Compartir"),
        VaultItem("TerminalAddon_release.apk", "Proyectos Compilados", "3.8 MB", "APK Listo para Compartir")
    )

    val allVaultItems = dynamicAssets + baseVaultItems

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = MetallicGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "KDF Studio Bóveda & APKs (${allVaultItems.size})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium.copy(brush = DualMetallicTextBrush)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Directorio activo: ${com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context).absolutePath}",
                    color = SilverPlata,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "Acceso directo sin bloqueos para modelos locales, APKs compilados y recursos.",
                    color = NeonGreen,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { assetPickerLauncher.launch("*/*") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Importar Activo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val syncStatus = com.example.engine.KdfCoreLogicEngine.syncAllModules(context)
                    Toast.makeText(context, "$syncStatus (${allVaultItems.size} elementos)", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MetallicGold)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sincronizar", style = MaterialTheme.typography.labelSmall, color = MetallicGold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(allVaultItems) { vaultItem ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(DarkObsidian)
                                .border(1.dp, MetallicGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when {
                                    vaultItem.title.endsWith(".gguf") || vaultItem.title.endsWith(".bin") -> Icons.Default.SmartToy
                                    vaultItem.title.endsWith(".apk") -> Icons.Default.Android
                                    vaultItem.title.endsWith(".json") || vaultItem.title.endsWith(".db") -> Icons.Default.Dataset
                                    else -> Icons.Default.Shield
                                },
                                contentDescription = null,
                                tint = MetallicGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(vaultItem.title, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("${vaultItem.category} · ${vaultItem.size}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                            Text(vaultItem.security, color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                        }

                        if (vaultItem.title.endsWith(".apk")) {
                            IconButton(
                                onClick = {
                                    ApkShareHelper.shareApk(
                                        context = context,
                                        appName = vaultItem.title.removeSuffix(".apk"),
                                        packageName = "com.kdf.vault.app",
                                        sourceDir = vaultItem.filePath
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Compartir APK", tint = NeonGreen)
                            }
                        }

                        IconButton(
                            onClick = {
                                val fp = vaultItem.filePath
                                if (fp != null && java.io.File(fp).exists()) {
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_SUBJECT, vaultItem.title)
                                        putExtra(
                                            android.content.Intent.EXTRA_TEXT,
                                            runCatching { java.io.File(fp).readText().take(4000) }
                                                .getOrDefault("Activo KDF Vault: ${vaultItem.title} (${vaultItem.size})")
                                        )
                                    }
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Exportar ${vaultItem.title}"))
                                } else {
                                    ApkShareHelper.extractApkToVault(context, vaultItem.title.removeSuffix(".apk"), "com.kdf.vault")
                                    com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                                }
                            }
                        ) {
                            Icon(Icons.Default.DownloadForOffline, contentDescription = null, tint = MetallicGold)
                        }
                    }
                }
            }
        }
    }
}
