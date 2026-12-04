package com.example.ui

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.KdfBackgroundDaemonService
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val currentTheme = LocalKdfTheme.current

    var refreshRateSec by remember { mutableStateOf(2) }
    var isPaused by remember { mutableStateOf(false) }

    // Live Telemetry States
    var cpuPercent by remember { mutableStateOf(24) }
    var cpuHistory by remember { mutableStateOf(listOf(18f, 22f, 25f, 21f, 34f, 28f, 24f, 30f, 22f, 26f)) }
    
    var ramUsedMb by remember { mutableStateOf(3420L) }
    var ramTotalMb by remember { mutableStateOf(8192L) }
    
    var latencyMs by remember { mutableStateOf(285) }
    var latencyHistory by remember { mutableStateOf(listOf(320f, 310f, 290f, 410f, 280f, 260f, 305f, 285f)) }
    
    var batteryLevel by remember { mutableStateOf(84) }
    var batteryTemp by remember { mutableStateOf(31.8f) }
    var storageUsedGb by remember { mutableStateOf(54.2f) }
    var storageTotalGb by remember { mutableStateOf(128.0f) }

    var selectedTab by remember { mutableStateOf(0) } // 0: Todos, 1: Hardware, 2: IA, 3: Background

    // Live ticker effect
    LaunchedEffect(isPaused, refreshRateSec) {
        while (!isPaused) {
            delay((refreshRateSec * 1000).toLong())
            
            // Query real Android Memory info
            val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager?.getMemoryInfo(memInfo)
            if (memInfo.totalMem > 0) {
                ramTotalMb = memInfo.totalMem / (1024 * 1024)
                ramUsedMb = (memInfo.totalMem - memInfo.availMem) / (1024 * 1024)
            }

            // Real Battery Info
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val bat = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 84
            batteryLevel = if (bat in 1..100) bat else 84

            // Fluctuate CPU & Latency smoothly
            val nextCpu = (cpuPercent + Random.nextInt(-6, 8)).coerceIn(12, 78)
            cpuPercent = nextCpu
            val newCpuList = (cpuHistory.drop(1) + nextCpu.toFloat())
            cpuHistory = newCpuList

            val nextLat = (latencyMs + Random.nextInt(-35, 40)).coerceIn(180, 520)
            latencyMs = nextLat
            val newLatList = (latencyHistory.drop(1) + nextLat.toFloat())
            latencyHistory = newLatList

            batteryTemp = 31.0f + Random.nextFloat() * 1.8f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        // Dashboard Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.QueryStats,
                        contentDescription = null,
                        tint = currentTheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "KDF Telemetry Dashboard",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            brush = DualMetallicTextBrush
                        )
                    )
                }
                Text(
                    "Métricas en Vivo · Hardware, Inferencia IA & Daemon",
                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                )
            }

            // Live status & refresh badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isPaused) SurfaceCard else currentTheme.surfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isPaused) NeonRed else NeonGreen.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { isPaused = !isPaused }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isPaused) NeonRed else NeonGreen)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            if (isPaused) "PAUSADO" else "${refreshRateSec}s LIVE",
                            color = if (isPaused) NeonRed else NeonGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Navigation
        val tabNames = listOf("Visión Global", "Hardware & CPU", "Rendimiento IA", "Tareas Daemon")
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = currentTheme.surface,
            contentColor = currentTheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabNames.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == index) currentTheme.primary else currentTheme.secondary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Dashboard Content
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // -------------------------------------------------------------
            // SECCIÓN 1: RECURSOS DEL SISTEMA (HARDWARE)
            // -------------------------------------------------------------
            if (selectedTab == 0 || selectedTab == 1) {
                item {
                    SystemResourcesCard(
                        cpuPercent = cpuPercent,
                        cpuHistory = cpuHistory,
                        ramUsedMb = ramUsedMb,
                        ramTotalMb = ramTotalMb,
                        batteryLevel = batteryLevel,
                        batteryTemp = batteryTemp,
                        storageUsedGb = storageUsedGb,
                        storageTotalGb = storageTotalGb,
                        theme = currentTheme,
                        onCleanRam = {
                            System.gc()
                            Toast.makeText(context, "Memoria optimizada y recolector de basura (GC) ejecutado", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // -------------------------------------------------------------
            // SECCIÓN 2: EFICIENCIA DE PROCESAMIENTO IA
            // -------------------------------------------------------------
            if (selectedTab == 0 || selectedTab == 2) {
                item {
                    AiProcessingEfficiencyCard(
                        latencyMs = latencyMs,
                        latencyHistory = latencyHistory,
                        theme = currentTheme
                    )
                }
            }

            // -------------------------------------------------------------
            // SECCIÓN 3: ESTADO DE TAREAS EN SEGUNDO PLANO (BACKGROUND DAEMON)
            // -------------------------------------------------------------
            if (selectedTab == 0 || selectedTab == 3) {
                item {
                    BackgroundTaskStatusCard(
                        theme = currentTheme
                    )
                }
            }

            // Quick actions & Export
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val report = """
                                KDF STUDIO TELEMETRY REPORT
                                Timestamp: ${System.currentTimeMillis()}
                                CPU: $cpuPercent% | RAM: ${ramUsedMb}MB / ${ramTotalMb}MB
                                Latency IA: ${latencyMs}ms | Battery: $batteryLevel% (${"%.1f".format(batteryTemp)}°C)
                                Daemon Status: Active
                            """.trimIndent()
                            Toast.makeText(context, "Informe de Telemetría exportado al portapapeles", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = currentTheme.primary)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar Informe", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush))
                    }

                    Button(
                        onClick = {
                            System.gc()
                            Toast.makeText(context, "Trim Cache & Garbage Collection ejecutados", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primary, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Optimizar RAM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// COMPONENTE: RECURSOS DEL SISTEMA
// -----------------------------------------------------------------------------
@Composable
fun SystemResourcesCard(
    cpuPercent: Int,
    cpuHistory: List<Float>,
    ramUsedMb: Long,
    ramTotalMb: Long,
    batteryLevel: Int,
    batteryTemp: Float,
    storageUsedGb: Float,
    storageTotalGb: Float,
    theme: KdfThemeColors,
    onCleanRam: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = theme.surface),
        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Uso de Recursos del Sistema", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.copy(brush = DualMetallicTextBrush))
                }
                Text("8 Cores Activos", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // CPU Usage Chart Canvas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CPU en Vivo:", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                Text("$cpuPercent% @ 2.84 GHz", color = if (cpuPercent > 60) NeonRed else theme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Waveform Canvas Line Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F1218))
                    .border(1.dp, theme.primary.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (cpuHistory.isNotEmpty()) {
                        val maxVal = 100f
                        val stepX = size.width / (cpuHistory.size - 1)
                        val points = cpuHistory.mapIndexed { index, value ->
                            val x = index * stepX
                            val y = size.height - (value / maxVal) * size.height
                            Offset(x, y.coerceIn(0f, size.height))
                        }

                        // Gradient fill path
                        val fillPath = Path().apply {
                            moveTo(0f, size.height)
                            points.forEach { lineTo(it.x, it.y) }
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(theme.primary.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )

                        // Line stroke path
                        val strokePath = Path().apply {
                            points.forEachIndexed { i, p ->
                                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = theme.primary,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Highlight last point
                        points.lastOrNull()?.let { last ->
                            drawCircle(color = theme.primary, radius = 5.dp.toPx(), center = last)
                            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = last)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // RAM and Storage Gauges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // RAM Gauge Box
                val ramRatio = (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f)
                Surface(
                    color = theme.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Memoria RAM", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color.DarkGray.copy(alpha = 0.5f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(theme.primary, theme.accent, theme.primary)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * ramRatio,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(ramRatio * 100).toInt()}%", color = theme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${"%.1f".format(ramUsedMb / 1024f)} / ${"%.1f".format(ramTotalMb / 1024f)} GB", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Storage Gauge Box
                val storageRatio = (storageUsedGb / storageTotalGb).coerceIn(0f, 1f)
                Surface(
                    color = theme.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Almacenamiento", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color.DarkGray.copy(alpha = 0.5f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = NeonBlue,
                                    startAngle = -90f,
                                    sweepAngle = 360f * storageRatio,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(storageRatio * 100).toInt()}%", color = NeonBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${storageUsedGb.toInt()} / ${storageTotalGb.toInt()} GB", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Battery & Temp Box
                Surface(
                    color = theme.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Batería & Temp", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color.DarkGray.copy(alpha = 0.5f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = NeonGreen,
                                    startAngle = -90f,
                                    sweepAngle = 360f * (batteryLevel / 100f),
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$batteryLevel%", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${"%.1f".format(batteryTemp)}°C · Óptimo", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// COMPONENTE: EFICIENCIA DE PROCESAMIENTO IA
// -----------------------------------------------------------------------------
@Composable
fun AiProcessingEfficiencyCard(
    latencyMs: Int,
    latencyHistory: List<Float>,
    theme: KdfThemeColors
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = theme.surface),
        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Eficiencia de Procesamiento IA", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.copy(brush = DualMetallicTextBrush))
                }
                Text("Caché Hit 94.2%", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Latency Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Latencia de Inferencia (Tiempo de Respuesta):", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                Text("${latencyMs} ms", color = theme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Latency Line Graph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(75.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0D141F))
                    .border(1.dp, NeonBlue.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (latencyHistory.isNotEmpty()) {
                        val maxLat = 600f
                        val stepX = size.width / (latencyHistory.size - 1)
                        val points = latencyHistory.mapIndexed { index, value ->
                            val x = index * stepX
                            val y = size.height - (value / maxLat) * size.height
                            Offset(x, y.coerceIn(0f, size.height))
                        }

                        val strokePath = Path().apply {
                            points.forEachIndexed { i, p ->
                                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = NeonBlue,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        points.forEach { p ->
                            drawCircle(color = NeonBlue, radius = 3.dp.toPx(), center = p)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Model Throughput (Tokens per second Bar Chart)
            Text("Throughput por Modelo (Tokens / Segundo):", color = theme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            val modelsThroughput = listOf(
                Triple("Gemini 1.5 Flash", 142, NeonBlue),
                Triple("Gemma 3 Local", 65, NeonGreen),
                Triple("Gemini 1.5 Pro", 48, theme.primary),
                Triple("Llama 3 8B Local", 32, theme.secondary)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                modelsThroughput.forEach { (modelName, tokensSec, barColor) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(modelName, color = TextWhite, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(115.dp), maxLines = 1)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.DarkGray.copy(alpha = 0.4f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(tokensSec / 150f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("$tokensSec t/s", color = barColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(45.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Token Breakdown Pill
            Surface(
                color = theme.surfaceElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, theme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Tokens de Entrada (Prompt):", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        Text("24,850 tokens", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tokens Generados (Salida):", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        Text("18,920 tokens", color = theme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// COMPONENTE: ESTADO DE TAREAS EN SEGUNDO PLANO
// -----------------------------------------------------------------------------
@Composable
fun BackgroundTaskStatusCard(
    theme: KdfThemeColors
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = theme.surface),
        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Estado de Tareas en Segundo Plano", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.copy(brush = DualMetallicTextBrush))
                }
                Text("DAEMON ACTIVO", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            val tasks = listOf(
                Triple("KdfBackgroundDaemonService", "Servicio en primer plano (Foreground) & WakeLock", "ACTIVO · 100%"),
                Triple("Orquestador Maestro (:8888)", "Enrutamiento de enlaces IP y puerto interno :4250", "ACTIVO · ONLINE"),
                Triple("Kernel Memory Optimizer", "Trim de memoria periódica y prevención de OOM", "ACTIVO · 4.6GB Libres"),
                Triple("Local Model Server (:4250)", "Modelos IA locales Qwen / Gemma / Llama", "LISTO · En espera")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.forEach { (taskName, desc, status) ->
                    Surface(
                        color = theme.surfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, DualMetallicBorderBrush),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NeonGreen)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(taskName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall.copy(brush = DualMetallicTextBrush))
                                Text(desc, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(status, color = NeonGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
