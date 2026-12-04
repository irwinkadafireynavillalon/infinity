package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdfStudioIaScreen(
    onSendToCompiler: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var selectedModel by remember { mutableStateOf("Gemini 1.5 Pro (Nube - Razonamiento Complejo)") }
    var showModelMenu by remember { mutableStateOf(false) }

    var systemPrompt by remember {
        mutableStateOf("Eres un ingeniero de software senior experto en Kotlin y ciberseguridad. No des explicaciones, solo devuelve código funcional.")
    }
    var temperature by remember { mutableStateOf(0.70f) }
    var topK by remember { mutableStateOf(40f) }
    var topP by remember { mutableStateOf(0.95f) }
    var maxTokens by remember { mutableStateOf(8192f) }

    // Dialog states
    var showFileInjectorModal by remember { mutableStateOf(false) }
    var showLogcatModal by remember { mutableStateOf(false) }
    var showPromptLibraryModal by remember { mutableStateOf(false) }

    val modelsList = listOf(
        "Gemini 1.5 Pro (Nube - Razonamiento Complejo)",
        "Gemini 1.5 Flash (Nube - Baja Latencia / Rápido)",
        "Gemma 3 270M (Local - Termux 127.0.0.1:8080)",
        "Llama 3 8B (Local - Termux 127.0.0.1:8080)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        // Pestañas de Integración Dual
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceCard,
            contentColor = MetallicGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        "AI Studio (Parámetros & Inyección)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            brush = DualMetallicTextBrush
                        )
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        "Android Studio Suite (Visor Móvil)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            brush = DualMetallicTextBrush
                        )
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // B. Selector y Gestor de Modelos (Model Hub)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Model Hub (Cerebro Activo)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.copy(brush = DualMetallicTextBrush))
                                Text(if (selectedModel.contains("Local")) "OFFLINE" else "CLOUD", color = if (selectedModel.contains("Local")) NeonGreen else NeonBlue, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            Box {
                                OutlinedButton(
                                    onClick = { showModelMenu = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceCardElevated, contentColor = TextWhite)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(selectedModel, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MetallicGold)
                                    }
                                }

                                DropdownMenu(
                                    expanded = showModelMenu,
                                    onDismissRequest = { showModelMenu = false },
                                    modifier = Modifier.background(SurfaceCard)
                                ) {
                                    modelsList.forEach { model ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    model,
                                                    color = if (model == selectedModel) MetallicGold else TextWhite,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            },
                                            onClick = {
                                                selectedModel = model
                                                showModelMenu = false
                                                Toast.makeText(context, "Cerebro cambiado a: $model", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // C. Consola de Prompting Avanzado y Parámetros
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("System Instructions (Instrucción Base)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = systemPrompt,
                                onValueChange = { systemPrompt = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MetallicGold,
                                    unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedContainerColor = DarkObsidian,
                                    unfocusedContainerColor = DarkObsidian
                                ),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Hiperparámetros de Inferencia", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Temperatura (Creatividad vs Precisión):", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                                Text("${"%.2f".format(temperature)}", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            Slider(
                                value = temperature,
                                onValueChange = { temperature = it },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Top-K: ${topK.toInt()} | Top-P: ${"%.2f".format(topP)}", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                                Text("Antialucinación", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                            }
                            Slider(
                                value = topP,
                                onValueChange = { topP = it },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Límite de Tokens (Max Output Tokens):", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                                Text("${maxTokens.toInt()}", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            Slider(
                                value = maxTokens,
                                onValueChange = { maxTokens = it },
                                valueRange = 256f..32768f,
                                colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                            )
                        }
                    }
                }

                // D. Inyector de Contexto y Gestión de Datos
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Inyector de Contexto (Context Injection)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Alimenta a la IA con datos exactos del entorno de trabajo sin copiar ni pegar manualmente.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showFileInjectorModal = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = MetallicGold),
                                    border = BorderStroke(1.dp, MetallicGold)
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Inyectar Código", style = MaterialTheme.typography.labelSmall)
                                }

                                Button(
                                    onClick = { showLogcatModal = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = MetallicGold),
                                    border = BorderStroke(1.dp, MetallicGold)
                                ) {
                                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Inyectar Logcat", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // E. Bóveda de Prompts (Prompt Library)
                item {
                    Button(
                        onClick = { showPromptLibraryModal = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bóveda de Prompts (Biblioteca de Plantillas)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Android Studio Suite (Panel Derecho/Inferior - Visor de Esquemas)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = MetallicGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Árbol de Proyecto Móvil (Android App Scheme)", color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("5 Archivos", color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Tree View & Code Preview
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkObsidian),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("src/main/java/com/kdf/studio/MainActivity.kt", color = MetallicGold, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(modifier = Modifier.weight(1f)) {
                            item {
                                Text(
                                    """package com.kdf.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import com.kdf.core.security.GpgTunnel
import com.kdf.core.ai.OfflineEngine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GpgTunnel.initialize(this)
        OfflineEngine.loadModel("gemma-3-270m")
        setContent {
            KdfDevAppTheme {
                MainSecureDashboard()
            }
        }
    }
}""",
                                    color = Color(0xFF00FF7F),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        Toast.makeText(context, "Código enviado al Compilador APK (Botón 3)", Toast.LENGTH_SHORT).show()
                        onSendToCompiler()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar al Compilador APK", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Modal Inyector de Archivos
    if (showFileInjectorModal) {
        AlertDialog(
            onDismissRequest = { showFileInjectorModal = false },
            containerColor = SurfaceCard,
            title = { Text("Inyector de Archivos del Workspace", color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selecciona un archivo del gestor para anexar su código al prompt de forma invisible:", color = SilverPlata, style = MaterialTheme.typography.bodySmall)
                    listOf("MainActivity.kt (2.4 KB)", "AndroidManifest.xml (1.1 KB)", "build.gradle.kts (3.8 KB)", "schema_database.json (450 KB)").forEach { file ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                Toast.makeText(context, "Anexado: $file", Toast.LENGTH_SHORT).show()
                                showFileInjectorModal = false
                            }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(file, color = TextWhite, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFileInjectorModal = false }) { Text("Cerrar", color = MetallicGold) } }
        )
    }

    // Modal Inyector Logcat
    if (showLogcatModal) {
        AlertDialog(
            onDismissRequest = { showLogcatModal = false },
            containerColor = SurfaceCard,
            title = { Text("Captura Automática Logcat (Crash Logs)", color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Últimos 100 renglones de eventos capturados del sistema:", color = SilverPlata, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = Color.Black,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().height(140.dp).padding(4.dp)
                    ) {
                        Text(
                            """10-21 04:15:22.102 E/AndroidRuntime: FATAL EXCEPTION: main
    Process: com.kdf.studio, PID: 18294
    java.lang.NullPointerException: Attempt to invoke virtual method on a null object reference
    at com.kdf.studio.KernelService.onStartCommand(KernelService.kt:42)
    at android.app.ActivityThread.handleServiceArgs(ActivityThread.java:4628)""",
                            color = NeonRed,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                    Text("Instrucción anexada: 'Analiza este volcado de memoria/log y encuentra la causa del cierre inesperado.'", color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Toast.makeText(context, "Logcat inyectado al prompt con éxito", Toast.LENGTH_SHORT).show()
                        showLogcatModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Inyectar al Prompt") }
            },
            dismissButton = { TextButton(onClick = { showLogcatModal = false }) { Text("Cancelar", color = SilverPlata) } }
        )
    }

    // Modal Bóveda de Prompts
    if (showPromptLibraryModal) {
        AlertDialog(
            onDismissRequest = { showPromptLibraryModal = false },
            containerColor = SurfaceCard,
            title = { Text("Bóveda de Prompts Especializados", color = MetallicGold, style = MaterialTheme.typography.titleMedium) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(300.dp)) {
                    val promptTemplates = listOf(
                        Pair("Ingeniería Inversa", "Analiza el bytecode DEX de este APK, identifica puntos de entrada sospechosos y extrae cadenas cifradas."),
                        Pair("Auditoría de Vulnerabilidades", "Examina este AndroidManifest.xml buscando permisos de nivel peligroso, exported=true inseguros y canales de comunicación sin cifrar."),
                        Pair("Maquetación UI Jetpack Compose", "Crea una interfaz moderna y táctica en Jetpack Compose con paleta de colores Dark Obsidian y Metallic Gold, soporte Edge-to-Edge y animaciones fluidas."),
                        Pair("Optimización de Bases de Datos", "Optimiza este esquema de base de datos SQLite y entidades Room para soportar inserciones masivas en segundo plano sin bloquear el hilo principal.")
                    )
                    items(promptTemplates) { (category, template) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                systemPrompt = template
                                Toast.makeText(context, "Plantilla cargada: $category", Toast.LENGTH_SHORT).show()
                                showPromptLibraryModal = false
                            }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(category, color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(template, color = TextWhite, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPromptLibraryModal = false }) { Text("Cerrar", color = MetallicGold) } }
        )
    }
}
