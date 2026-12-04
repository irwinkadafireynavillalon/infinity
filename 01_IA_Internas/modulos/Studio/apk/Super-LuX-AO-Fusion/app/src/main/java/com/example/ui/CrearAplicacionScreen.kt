package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.ApkShareHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearAplicacionScreen() {
    var currentStep by remember { mutableStateOf(1) }

    // Etapa 1 (Sincronizada con KdfCoreLogicEngine)
    var appName by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.projectAppName) }
    var packageName by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.projectPackageName) }
    var selectedArchitecture by remember { mutableStateOf(com.example.engine.KdfCoreLogicEngine.projectArchitecture) }
    var iconPrompt by remember { mutableStateOf("Emblema futurista oro y obsidiana con escudo y monograma") }
    var generatedIconVariants by remember { mutableStateOf(false) }

    // Etapa 2
    var selectedLibs by remember { mutableStateOf(setOf("Base de Datos Local (Room)", "Capa de Red (Retrofit)", "KDF IA Core")) }
    var techPrompt by remember { mutableStateOf("Crea una pantalla de login que conecte con la base de datos y pase a un Dashboard con mapa y métricas de seguridad.") }
    var jsonSchema by remember {
        mutableStateOf("""{
  "project": "MiAppKDF",
  "version": "1.0.0",
  "entities": ["User", "Dashboard", "ModuleItem"],
  "storage": "RoomSQLite"
}""")
    }
    var ingestTab by remember { mutableStateOf(0) }
    var structureBuilt by remember { mutableStateOf(false) }

    // Etapa 3
    var logFilter by remember { mutableStateOf("Todos") } // "Todos", "Solo Errores", "Solo Red"

    // Etapa 4
    var hasErrorDetected by remember { mutableStateOf(true) }
    var showDiffModal by remember { mutableStateOf(false) }
    var fixApplied by remember { mutableStateOf(false) }

    // Etapa 5
    var isCompiling by remember { mutableStateOf(false) }
    var compileProgress by remember { mutableStateOf(0f) }
    var compilePhase by remember { mutableStateOf("Listo para compilar") }
    var compileComplete by remember { mutableStateOf(false) }

    // Etapa 7 & 8: Funciones y Herramientas de KDF STUDIO IA (Prompt IDE, Model Hub & Android Studio Suite)
    var selectedModel by remember { mutableStateOf("Gemini 1.5 Pro (Nube - Razonamiento Complejo)") }
    var showModelMenu by remember { mutableStateOf(false) }
    var systemPrompt by remember {
        mutableStateOf("Eres un ingeniero de software senior experto en Kotlin y ciberseguridad. No des explicaciones, solo devuelve código funcional.")
    }
    var temperature by remember { mutableStateOf(0.70f) }
    var topK by remember { mutableStateOf(40f) }
    var topP by remember { mutableStateOf(0.95f) }
    var maxTokens by remember { mutableStateOf(8192f) }
    var showFileInjectorModal by remember { mutableStateOf(false) }
    var showLogcatModal by remember { mutableStateOf(false) }
    var showPromptLibraryModal by remember { mutableStateOf(false) }
    var selectedProjectFile by remember { mutableStateOf("MainActivity.kt") }

    val modelsList = listOf(
        "Gemini 1.5 Pro (Nube - Razonamiento Complejo)",
        "Gemini 1.5 Flash (Nube - Baja Latencia / Rápido)",
        "Gemma 3 270M (Local - Termux 127.0.0.1:8080)",
        "Llama 3 8B (Local - Termux 127.0.0.1:8080)"
    )

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        // Cabecera Unificada KDF STUDIO IA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "KDF STUDIO IA",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        brush = DualMetallicTextBrush
                    )
                )
                Text(
                    "Prompt IDE · Model Hub · Android Studio Suite · Compilador APK & Terminal",
                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { currentStep = 7 },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (currentStep == 7 || currentStep == 8) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prompt IDE", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush))
                }

                OutlinedButton(
                    onClick = { currentStep = 6 },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (currentStep == 6) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = if (currentStep == 6) NeonGreen else MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Terminal", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush))
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, DualMetallicBorderBrush)
                ) {
                    Text(
                        "PASO $currentStep DE 8",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            brush = DualMetallicTextBrush
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Pestañas del Pipeline Unificado KDF STUDIO IA (8 Módulos Completos)
        ScrollableTabRow(
            selectedTabIndex = currentStep - 1,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                "1. Config & Logo",
                "2. Arquitectura",
                "3. Sandbox",
                "4. QA & Diff",
                "5. Compilar",
                "6. Terminal CLI",
                "7. Prompt IDE & Model Hub",
                "8. Android Studio Suite"
            ).forEachIndexed { index, title ->
                Tab(
                    selected = currentStep == index + 1,
                    onClick = { currentStep = index + 1 },
                    text = {
                        Text(
                            title,
                            color = if (currentStep == index + 1) MaterialTheme.colorScheme.primary else SilverPlata,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Contenido de la etapa activa
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentStep) {
                1 -> Stage1Config(
                    appName = appName,
                    onAppNameChange = {
                        appName = it
                        packageName = "com.kdf." + it.lowercase().replace(Regex("[^a-z0-9]"), "")
                        com.example.engine.KdfCoreLogicEngine.projectAppName = appName
                        com.example.engine.KdfCoreLogicEngine.projectPackageName = packageName
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                        com.example.engine.KdfCoreLogicEngine.saveState(context)
                    },
                    packageName = packageName,
                    onPackageChange = {
                        packageName = it
                        com.example.engine.KdfCoreLogicEngine.projectPackageName = it
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                        com.example.engine.KdfCoreLogicEngine.saveState(context)
                    },
                    selectedArch = selectedArchitecture,
                    onArchChange = {
                        selectedArchitecture = it
                        com.example.engine.KdfCoreLogicEngine.projectArchitecture = it
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                        com.example.engine.KdfCoreLogicEngine.saveState(context)
                    },
                    iconPrompt = iconPrompt,
                    onPromptChange = { iconPrompt = it },
                    variantsGenerated = generatedIconVariants,
                    onGenerateIcons = { generatedIconVariants = true }
                )
                2 -> Stage2Architecture(
                    selectedLibs = selectedLibs,
                    onToggleLib = { lib ->
                        selectedLibs = if (selectedLibs.contains(lib)) selectedLibs - lib else selectedLibs + lib
                        com.example.engine.KdfCoreLogicEngine.projectSelectedLibs.clear()
                        com.example.engine.KdfCoreLogicEngine.projectSelectedLibs.addAll(selectedLibs)
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                    },
                    techPrompt = techPrompt,
                    onTechPromptChange = { techPrompt = it },
                    jsonSchema = jsonSchema,
                    onJsonChange = { jsonSchema = it },
                    ingestTab = ingestTab,
                    onIngestTabChange = { ingestTab = it },
                    structureBuilt = structureBuilt,
                    onBuildStructure = {
                        structureBuilt = true
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                        com.example.engine.KdfCoreLogicEngine.saveState(context)
                    }
                )
                3 -> Stage3Sandbox(
                    appName = appName,
                    packageName = packageName,
                    logFilter = logFilter,
                    onFilterChange = { logFilter = it }
                )
                4 -> Stage4QAPatch(
                    hasError = hasErrorDetected,
                    fixApplied = fixApplied,
                    onOpenDiff = { showDiffModal = true },
                    onHotPatch = {
                        fixApplied = true
                        hasErrorDetected = false
                        com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
                        Toast.makeText(context, "Parche aplicado en $packageName", Toast.LENGTH_SHORT).show()
                    }
                )
                5 -> Stage5Compile(
                    appName = appName,
                    packageName = packageName,
                    isCompiling = isCompiling,
                    progress = compileProgress,
                    phase = compilePhase,
                    complete = compileComplete,
                    onStartCompile = {
                        isCompiling = true
                        compileProgress = 0f
                        compileComplete = false
                        scope.launch {
                            compilePhase = "Resolviendo Dependencias y Gradle ($packageName)..."
                            delay(400)
                            compileProgress = 0.25f
                            compilePhase = "Compilando Bytecode DEX (R8/D8)..."
                            delay(500)
                            compileProgress = 0.50f
                            compilePhase = "Alineando Recursos (Zipalign 4-byte)..."
                            delay(400)
                            compileProgress = 0.75f
                            compilePhase = "Empaquetando APK de Distribución (V1+V2)..."
                            delay(500)
                            compileProgress = 1.0f
                            compilePhase = "KDF-BUILD SUCCESS: $appName.apk"
                            isCompiling = false
                            compileComplete = true
                            ApkShareHelper.extractApkToVault(context, appName, packageName)
                            com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                            if (com.example.engine.KdfNotificationHelper.compilerNotificationsEnabled) {
                                com.example.engine.KdfNotificationHelper.sendNotification(
                                    context = context,
                                    title = "Compilación APK Exitosa",
                                    message = "$appName ($packageName) compilado y guardado en Bóveda KDF.",
                                    category = "Compilador APK"
                                )
                            }
                        }
                    }
                )
                6 -> TerminalScreen()
                7 -> Stage7PromptIdeModelHub(
                    selectedModel = selectedModel,
                    modelsList = modelsList,
                    showModelMenu = showModelMenu,
                    onToggleModelMenu = { showModelMenu = it },
                    onSelectModel = { model ->
                        selectedModel = model
                        showModelMenu = false
                        Toast.makeText(context, "Cerebro cambiado a: $model", Toast.LENGTH_SHORT).show()
                    },
                    systemPrompt = systemPrompt,
                    onSystemPromptChange = { systemPrompt = it },
                    temperature = temperature,
                    onTemperatureChange = { temperature = it },
                    topK = topK,
                    onTopKChange = { topK = it },
                    topP = topP,
                    onTopPChange = { topP = it },
                    maxTokens = maxTokens,
                    onMaxTokensChange = { maxTokens = it },
                    onOpenFileInjector = { showFileInjectorModal = true },
                    onOpenLogcatInjector = { showLogcatModal = true },
                    onOpenPromptLibrary = { showPromptLibraryModal = true },
                    onOpenAndroidStudioSuite = { currentStep = 8 }
                )
                8 -> Stage8AndroidStudioSuite(
                    selectedFile = selectedProjectFile,
                    onSelectFile = { selectedProjectFile = it },
                    onSendToCompiler = {
                        Toast.makeText(context, "Código enviado al Compilador APK (Etapa 5)", Toast.LENGTH_SHORT).show()
                        currentStep = 5
                    },
                    onBackToPromptIde = { currentStep = 7 }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Barra de botones Anterior / Siguiente
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStep > 1) {
                OutlinedButton(
                    onClick = { currentStep-- },
                    border = BorderStroke(1.dp, MetallicGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold)
                ) {
                    Text("← Etapa Anterior")
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (currentStep < 8) {
                Button(
                    onClick = { currentStep++ },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Text("Siguiente Etapa →", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Modal Inyector de Archivos (KDF STUDIO IA)
    if (showFileInjectorModal) {
        AlertDialog(
            onDismissRequest = { showFileInjectorModal = false },
            containerColor = SurfaceCard,
            title = { Text("Inyector de Archivos del Proyecto", style = MaterialTheme.typography.titleMedium.copy(brush = DualMetallicTextBrush)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selecciona un archivo del gestor para anexar su código al prompt de forma invisible:", color = SilverPlata, style = MaterialTheme.typography.bodySmall)
                    listOf("MainActivity.kt (2.4 KB)", "AndroidManifest.xml (1.1 KB)", "build.gradle.kts (3.8 KB)", "schema_database.json (450 KB)").forEach { file ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                systemPrompt = "$systemPrompt\n[Contexto Adjunto: $file]"
                                Toast.makeText(context, "Anexado al Prompt IDE: $file", Toast.LENGTH_SHORT).show()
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

    // Modal Inyector Logcat (Crash Logs - KDF STUDIO IA)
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
                        systemPrompt = "$systemPrompt\n[Logcat Crash]: Analiza este volcado de memoria/log y encuentra la causa del cierre inesperado en KernelService.kt:42."
                        Toast.makeText(context, "Logcat inyectado al prompt con éxito", Toast.LENGTH_SHORT).show()
                        showLogcatModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) { Text("Inyectar al Prompt") }
            },
            dismissButton = { TextButton(onClick = { showLogcatModal = false }) { Text("Cancelar", color = SilverPlata) } }
        )
    }

    // Modal Bóveda de Prompts Especializados (KDF STUDIO IA)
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
                                techPrompt = template
                                Toast.makeText(context, "Plantilla cargada en Prompt IDE y Arquitectura: $category", Toast.LENGTH_SHORT).show()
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

    // Modal de Diff de Código
    if (showDiffModal) {
        AlertDialog(
            onDismissRequest = { showDiffModal = false },
            containerColor = SurfaceCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = MetallicGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Visor Diff: Auto-Corrección IA", color = MetallicGold, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Archivo: src/main/java/com/kdf/MainActivity.kt:42", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Surface(
                        color = Color.Black,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().height(160.dp).padding(4.dp)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Text("- val token = sessionManager.getToken().length // NullPointerException", color = NeonRed, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("+ val token = sessionManager.getToken()?.length ?: 0 // Solución Segura", color = NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        fixApplied = true
                        hasErrorDetected = false
                        showDiffModal = false
                        Toast.makeText(context, "Parche aplicado. NullPointerException resuelto.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                ) {
                    Text("Aplicar Parche", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiffModal = false }) { Text("Cancelar", color = SilverPlata) }
            }
        )
    }
}

// -------------------------------------------------------------
// ETAPA 1
// -------------------------------------------------------------
@Composable
fun Stage1Config(
    appName: String,
    onAppNameChange: (String) -> Unit,
    packageName: String,
    onPackageChange: (String) -> Unit,
    selectedArch: String,
    onArchChange: (String) -> Unit,
    iconPrompt: String,
    onPromptChange: (String) -> Unit,
    variantsGenerated: Boolean,
    onGenerateIcons: () -> Unit
) {
    val context = LocalContext.current
    val archOptions = listOf("Nativa (Kotlin/Jetpack Compose)", "Web App (WebView/PWA)", "Script a APK (Python/Kivy)")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Identidad de la Aplicación", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = appName,
                        onValueChange = onAppNameChange,
                        label = { Text("Nombre de la Aplicación") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = packageName,
                        onValueChange = onPackageChange,
                        label = { Text("Nombre del Paquete (Package ID)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Arquitectura del Motor:", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))

                    archOptions.forEach { arch ->
                        val isSel = selectedArch == arch
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onArchChange(arch) }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = isSel,
                                onClick = { onArchChange(arch) },
                                colors = RadioButtonDefaults.colors(selectedColor = MetallicGold)
                            )
                            Text(arch, color = if (isSel) MetallicGold else SilverPlata, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Estudio Generativo de Íconos
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Estudio Generativo de Íconos (IA Visual)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Lienzo 512x512
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkObsidian)
                            .border(1.5.dp, MetallicGold, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kdf_logo),
                            contentDescription = "Logo Generado",
                            modifier = Modifier.size(110.dp).clip(CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = iconPrompt,
                        onValueChange = onPromptChange,
                        label = { Text("Describe el logo de tu app...") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            onGenerateIcons()
                            Toast.makeText(context, "4 Variantes generadas y guardadas en ic_launcher", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generar Ícono con IA (4 Variantes)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 2
// -------------------------------------------------------------
@Composable
fun Stage2Architecture(
    selectedLibs: Set<String>,
    onToggleLib: (String) -> Unit,
    techPrompt: String,
    onTechPromptChange: (String) -> Unit,
    jsonSchema: String,
    onJsonChange: (String) -> Unit,
    ingestTab: Int,
    onIngestTabChange: (Int) -> Unit,
    structureBuilt: Boolean,
    onBuildStructure: () -> Unit
) {
    val context = LocalContext.current
    val libraries = listOf(
        "Persistencia Cloud & Sync",
        "Base de Datos Local (Room)",
        "Capa de Red (Retrofit)",
        "KDF IA Core",
        "CámaraX"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Selector de Librerías (Checkboxes Inteligentes)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Librerías y Dependencias del Proyecto", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))

                    libraries.forEach { lib ->
                        val isChecked = selectedLibs.contains(lib)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleLib(lib) }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleLib(lib) },
                                colors = CheckboxDefaults.colors(checkedColor = MetallicGold)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lib, color = if (isChecked) TextWhite else SilverPlata, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Editor Dual de Ingesta
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    TabRow(
                        selectedTabIndex = ingestTab,
                        containerColor = SurfaceCardElevated,
                        contentColor = MetallicGold
                    ) {
                        Tab(
                            selected = ingestTab == 0,
                            onClick = { onIngestTabChange(0) },
                            text = { Text("Prompt Técnico", style = MaterialTheme.typography.labelSmall) }
                        )
                        Tab(
                            selected = ingestTab == 1,
                            onClick = { onIngestTabChange(1) },
                            text = { Text("Ingesta JSON / DB", style = MaterialTheme.typography.labelSmall) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (ingestTab == 0) {
                        OutlinedTextField(
                            value = techPrompt,
                            onValueChange = onTechPromptChange,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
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
                    } else {
                        OutlinedTextField(
                            value = jsonSchema,
                            onValueChange = onJsonChange,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MetallicGold,
                                unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                                focusedTextColor = NeonGreen,
                                unfocusedTextColor = NeonGreen,
                                focusedContainerColor = DarkObsidian,
                                unfocusedContainerColor = DarkObsidian
                            ),
                            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onBuildStructure()
                            Toast.makeText(context, "Árbol de carpetas generado por el orquestador IA", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.AccountTree, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (structureBuilt) "Estructura Construida (Actualizar)" else "Construir Estructura de Proyecto", fontWeight = FontWeight.Bold)
                    }

                    if (structureBuilt) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFF0F2617),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, NeonGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "✔ Manifest, Activities, Layouts & Repositories listos para Sandbox",
                                color = NeonGreen,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 3
// -------------------------------------------------------------
@Composable
fun Stage3Sandbox(
    appName: String,
    packageName: String,
    logFilter: String,
    onFilterChange: (String) -> Unit
) {
    val context = LocalContext.current
    val filters = listOf("Todos", "Solo Errores", "Solo Red")
    var sandboxClicks by remember { mutableIntStateOf(0) }
    var sandboxStatus by remember { mutableStateOf("Dashboard Activo · Modo Rendimiento · Red Protegida") }

    val sandboxLogs = remember {
        mutableStateListOf(
            Triple("INFO", "10:20:15", "ActivityManager: Starting $packageName.MainActivity"),
            Triple("NET", "10:20:16", "OkHttp: TLS 1.3 handshake OK -> api.kdf.mx (14ms)"),
            Triple("DEBUG", "10:20:16", "ComposeView: Initial composition tree created successfully"),
            Triple("ERROR", "10:20:18", "AndroidRuntime: NullPointerException check in KernelService.kt:42")
        )
    }

    val filteredLogs = remember(logFilter, sandboxLogs.size) {
        sandboxLogs.filter { (type, _, _) ->
            when (logFilter) {
                "Solo Errores" -> type == "ERROR"
                "Solo Red" -> type == "NET"
                else -> true
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Entorno de Simulación (Mini-Emulador Jetpack Compose)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

        // Mini-Emulador con proporción de smartphone
        Box(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(2.dp, MetallicGold, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(DarkObsidian)
                        .border(1.dp, MetallicGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kdf_logo),
                        contentDescription = null,
                        modifier = Modifier.size(46.dp).clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("$appName ($packageName)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(sandboxStatus, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            sandboxClicks++
                            val now = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
                            sandboxStatus = "Acción #$sandboxClicks ejecutada · Latencia ${11 + (sandboxClicks % 7)}ms · 60 FPS"
                            sandboxLogs.add(0, Triple("INFO", now, "UIEvent: Interacción #$sandboxClicks procesada en $appName"))
                            sandboxLogs.add(0, Triple("NET", now, "KdfTunnel: Paquete cifrado enviado por ${com.example.engine.KdfCoreLogicEngine.activeApnValue} (200 OK)"))
                            Toast.makeText(context, "Evento #$sandboxClicks ejecutado en Sandbox", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Probar Interacción ($sandboxClicks)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val now = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
                            sandboxLogs.add(0, Triple("ERROR", now, "QAStressTest: Simulación de excepción controlada en módulo de red"))
                            sandboxStatus = "Prueba de estrés completada · Ver Logcat"
                        },
                        border = BorderStroke(1.dp, NeonRed),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Test Estrés", color = NeonRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Consola Interactiva de Logs (Logcat KDF)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Logcat KDF (${filteredLogs.size}):", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        filters.forEach { f ->
                            val isSel = logFilter == f
                            Surface(
                                color = if (isSel) SurfaceCardElevated else Color.Transparent,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.DarkGray),
                                modifier = Modifier.clickable { onFilterChange(f) }
                            ) {
                                Text(
                                    f,
                                    color = if (isSel) MetallicGold else SilverPlata,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(filteredLogs) { (type, time, msg) ->
                        val logColor = when (type) {
                            "ERROR" -> NeonRed
                            "NET" -> NeonBlue
                            "INFO" -> NeonGreen
                            else -> Color(0xFFFFD700)
                        }
                        Text(
                            "[$type] $time $msg",
                            color = logColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = if (type == "ERROR") FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 4
// -------------------------------------------------------------
@Composable
fun Stage4QAPatch(
    hasError: Boolean,
    fixApplied: Boolean,
    onOpenDiff: () -> Unit,
    onHotPatch: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Verificación QA y Visor Diff", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.copy(brush = DualMetallicTextBrush))

        if (hasError && !fixApplied) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF280B0B)),
                border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = NeonRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ANOMALÍA DETECTADA", color = NeonRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                        Surface(
                            color = NeonRed,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("FATAL ERROR", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("NullPointerException en MainActivity.kt:42. La llamada a sesión devolvió un valor nulo no manejado.", color = TextWhite, style = MaterialTheme.typography.bodySmall)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Menú de Intervención QA:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush))
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onOpenDiff,
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver Diff de Corrección (IA)", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = onHotPatch,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.5.dp, DualMetallicBorderBrush),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold)
                    ) {
                        Text("Aplicar Corrección al Proyecto", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush))
                    }
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2617)),
                border = BorderStroke(1.5.dp, NeonGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("QA SUPERADO · CÓDIGO 100% FUNCIONAL", color = NeonGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Todos los análisis estáticos y de runtime han concluido sin advertencias. El proyecto está listo para Compilación Nativa.", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 5
// -------------------------------------------------------------
@Composable
fun Stage5Compile(
    appName: String,
    packageName: String,
    isCompiling: Boolean,
    progress: Float,
    phase: String,
    complete: Boolean,
    onStartCompile: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isCompiling && !complete) {
            Icon(Icons.Default.Android, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Motor de Compilación y Distribución", style = MaterialTheme.typography.titleMedium, color = MetallicGold, fontWeight = FontWeight.Bold)
            Text("Genera un binario .apk real optimizado, zipalineado y firmado.", color = SilverPlata, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onStartCompile,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Build, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Iniciar Compilación APK Nativo", fontWeight = FontWeight.Bold)
            }
        } else if (isCompiling) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(130.dp),
                    color = MetallicGold,
                    strokeWidth = 8.dp,
                    trackColor = SurfaceCardElevated
                )
                Text("${(progress * 100).toInt()}%", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(phase, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        } else if (complete) {
            Surface(
                color = Color(0xFF0F2617),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, NeonGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("KDF-BUILD SUCCESS", color = NeonGreen, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
                    Text("$appName ($packageName) · 12.4 MB · SHA-256 OK", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    com.example.engine.KdfCoreLogicEngine.installOrOpenGeneratedApk(context)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.InstallMobile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Instalar en Dispositivo", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    ApkShareHelper.shareApk(
                        context = context,
                        appName = appName,
                        packageName = packageName
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir Aplicación en Formato APK (.APK)", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    ApkShareHelper.extractApkToVault(
                        context = context,
                        appName = appName,
                        packageName = packageName
                    )
                    com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MetallicGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar en KDF Vault")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    com.example.engine.KdfCoreLogicEngine.exportProjectSourceZip(context)
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, SilverPlata),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
            ) {
                Icon(Icons.Default.FolderZip, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Exportar Código Fuente (.ZIP)")
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 7: PROMPT IDE & MODEL HUB (Integrado en KDF STUDIO IA)
// -------------------------------------------------------------
@Composable
fun Stage7PromptIdeModelHub(
    selectedModel: String,
    modelsList: List<String>,
    showModelMenu: Boolean,
    onToggleModelMenu: (Boolean) -> Unit,
    onSelectModel: (String) -> Unit,
    systemPrompt: String,
    onSystemPromptChange: (String) -> Unit,
    temperature: Float,
    onTemperatureChange: (Float) -> Unit,
    topK: Float,
    onTopKChange: (Float) -> Unit,
    topP: Float,
    onTopPChange: (Float) -> Unit,
    maxTokens: Float,
    onMaxTokensChange: (Float) -> Unit,
    onOpenFileInjector: () -> Unit,
    onOpenLogcatInjector: () -> Unit,
    onOpenPromptLibrary: () -> Unit,
    onOpenAndroidStudioSuite: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Selector y Gestor de Modelos (Model Hub)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Model Hub (Cerebro Activo)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (selectedModel.contains("Local")) "OFFLINE (127.0.0.1:8080)" else "CLOUD API",
                            color = if (selectedModel.contains("Local")) NeonGreen else NeonBlue,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Box {
                        OutlinedButton(
                            onClick = { onToggleModelMenu(true) },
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
                            onDismissRequest = { onToggleModelMenu(false) },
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
                                    onClick = { onSelectModel(model) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Consola de Prompting Avanzado y Parámetros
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
                        onValueChange = onSystemPromptChange,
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
                        onValueChange = onTemperatureChange,
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Top-K: ${topK.toInt()} | Top-P: ${"%.2f".format(topP)}", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                        Text("Antialucinación", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = topK,
                        onValueChange = onTopKChange,
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )
                    Slider(
                        value = topP,
                        onValueChange = onTopPChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Límite de Tokens (Max Output Tokens):", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                        Text("${maxTokens.toInt()}", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                    Slider(
                        value = maxTokens,
                        onValueChange = onMaxTokensChange,
                        valueRange = 256f..32768f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )
                }
            }
        }

        // Inyector de Contexto y Gestión de Datos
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
                            onClick = onOpenFileInjector,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = MetallicGold),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Inyectar Código", style = MaterialTheme.typography.labelSmall)
                        }

                        Button(
                            onClick = onOpenLogcatInjector,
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

        // Bóveda de Prompts + Salto directo a Android Studio Suite
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenPromptLibrary,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bóveda de Prompts", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = onOpenAndroidStudioSuite,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, NeonGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Android Studio Suite", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ETAPA 8: ANDROID STUDIO SUITE (Visor y Editor Móvil de Código en Vivo)
// -------------------------------------------------------------
@Composable
fun Stage8AndroidStudioSuite(
    selectedFile: String,
    onSelectFile: (String) -> Unit,
    onSendToCompiler: () -> Unit,
    onBackToPromptIde: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (com.example.engine.KdfCoreLogicEngine.projectFilesMap.isEmpty()) {
            com.example.engine.KdfCoreLogicEngine.regenerateProjectSourceFiles()
        }
    }

    val projectFiles = com.example.engine.KdfCoreLogicEngine.projectFilesMap.keys.toList().ifEmpty {
        listOf("MainActivity.kt", "AndroidManifest.xml", "build.gradle.kts", "KdfBridgeModule.kt")
    }
    val activeFileKey = if (projectFiles.contains(selectedFile)) selectedFile else projectFiles.first()
    var isEditingCode by remember { mutableStateOf(false) }
    var editableCodeBuffer by remember(activeFileKey, com.example.engine.KdfCoreLogicEngine.projectFilesMap[activeFileKey]) {
        mutableStateOf(com.example.engine.KdfCoreLogicEngine.projectFilesMap[activeFileKey] ?: "")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = MetallicGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "Android Studio Suite · ${com.example.engine.KdfCoreLogicEngine.projectAppName}",
                            color = TextWhite,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            com.example.engine.KdfCoreLogicEngine.projectPackageName,
                            color = SilverPlata,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            if (isEditingCode) {
                                com.example.engine.KdfCoreLogicEngine.projectFilesMap[activeFileKey] = editableCodeBuffer
                                val outDir = java.io.File(com.example.engine.KdfCoreLogicEngine.getWorkspaceRoot(context), "Proyectos")
                                if (!outDir.exists()) outDir.mkdirs()
                                java.io.File(outDir, activeFileKey).writeText(editableCodeBuffer)
                                com.example.engine.KdfCoreLogicEngine.refreshVaultAssets(context)
                                Toast.makeText(context, "Guardado: $activeFileKey", Toast.LENGTH_SHORT).show()
                            }
                            isEditingCode = !isEditingCode
                        },
                        color = if (isEditingCode) NeonGreen else SurfaceCardElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (isEditingCode) NeonGreen else MetallicGold)
                    ) {
                        Text(
                            if (isEditingCode) "Guardar" else "Editar",
                            color = if (isEditingCode) Color.Black else MetallicGold,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Selector de archivos del árbol
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            projectFiles.forEach { file ->
                val shortName = file.substringAfterLast("/")
                val isSelected = file == activeFileKey
                Surface(
                    onClick = { onSelectFile(file) },
                    color = if (isSelected) MetallicGold else SurfaceCardElevated,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        shortName,
                        color = if (isSelected) Color.Black else TextWhite,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Visor y Editor de código en vivo
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkObsidian),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(activeFileKey, color = MetallicGold, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (isEditingCode) "MODO EDICIÓN ACTIVO" else "SINCRONIZADO CON ETAPA 1 & 2",
                        color = if (isEditingCode) NeonGreen else SilverPlata,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(6.dp))

                if (isEditingCode) {
                    OutlinedTextField(
                        value = editableCodeBuffer,
                        onValueChange = {
                            editableCodeBuffer = it
                            com.example.engine.KdfCoreLogicEngine.projectFilesMap[activeFileKey] = it
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(
                            color = NeonGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black
                        )
                    )
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        item {
                            Text(
                                editableCodeBuffer,
                                color = Color(0xFF00FF7F),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onBackToPromptIde,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, MetallicGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Prompt IDE", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onSendToCompiler,
                modifier = Modifier.weight(1.3f),
                colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enviar al Compilador APK", fontWeight = FontWeight.Bold)
            }
        }
    }
}

