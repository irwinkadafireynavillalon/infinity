package com.example.ui

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.ui.theme.*

data class ModuleItem(val name: String, val route: String, val icon: ImageVector, val subtitle: String, val activeDotColor: Color)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerContent(
    navController: NavController,
    currentRoute: String,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenNetworkGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentTheme = LocalKdfTheme.current
    val activeCssMode = KdfThemeManager.cssPaletteMode
    val isPremium = UiThemeController.isPremium

    val modules = listOf(
        ModuleItem("Vincular con Google (:8888)", "google_auth_link", Icons.Default.AccountCircle, "POST /api/v1/auth/google-link · Caso A (Kadafi) & Caso B", NeonGreen),
        ModuleItem("Gemini Gema", "gemini_gema", Icons.Default.SmartToy, "Agente IA, Prompts, Gemas & Auto-Publish", currentTheme.primary),
        ModuleItem("Orquestador :8888 & IA :4250", "orquestador_8888", Icons.Default.Hub, "5 Funciones (:8888), Modelos :4250, Headers & AdGuard DNS", MetallicGold),
        ModuleItem("Chat Multimodal (Orquestador)", "chat_ia", Icons.Default.Chat, "POST /api/orchestrator/chat, TTS es-MX, Voz & Base64", NeonGreen),
        ModuleItem("Guía de Mi Red & Superposición", "guia_red", Icons.Default.Router, "Multi-Enlace 127.0.0.1 / 192.168.100.17 / 43.1 / 10.88.0.1", NeonGreen),
        ModuleItem("Google Cloud", "google_cloud", Icons.Default.Cloud, "GCP Console, Project ID, APIs & Service Accounts", currentTheme.secondary),
        ModuleItem("Firebase", "firebase", Icons.Default.LocalFireDepartment, "google-services.json, Auth, Firestore Rules & App Check", MetallicGold),
        ModuleItem("Developers", "developers", Icons.Default.Code, "Guía, Checklist 12 Pasos, Keystore JKS & AAB Play Store", NeonGreen),
        ModuleItem("Facturas", "facturas", Icons.Default.Receipt, "Billing, Impuestos W-8BEN/RFC & Comprobantes Merchant", currentTheme.primary),
        ModuleItem("Tarjetas", "tarjetas", Icons.Default.CreditCard, "Métodos de Pago, Límites de Gasto & Payouts Bancarios", currentTheme.secondary),
        ModuleItem("Crear Aplicación (APK/ZIP)", "crear_app", Icons.Default.Build, "Generador de Proyectos, Compilador & Exportador ZIP", MetallicGold),
        ModuleItem("KDF Studio IA (Laboratorio)", "studio_ia", Icons.Default.Science, "System Prompts, Temperatura, Top-K/Top-P & Modelos", currentTheme.accent),
        ModuleItem("Terminal Linux / Termux", "terminal", Icons.Default.Terminal, "Consola Bash, AAPT2/Java 8, Logs & Comandos", NeonGreen),
        ModuleItem("Gestor de Archivos & RAM", "archivos", Icons.Default.Folder, "Smart Cleaner, Optimizador RAM & Bóveda APKs", SilverPlata),
        ModuleItem("Dashboard Telemetría", "dashboard", Icons.Default.Speed, "CPU, GPU, RAM, Temperatura & Tráfico en Tiempo Real", currentTheme.primary),
        ModuleItem("App System & Procesos", "app_system", Icons.Default.Memory, "Inspector de Paquetes, Servicios & Diagnóstico", currentTheme.secondary),
        ModuleItem("Centro de Control Maestro", "ajustes_kdf", Icons.Default.SettingsSuggest, "Temas Duales (Oro/Plata), Notificaciones & Kernel", MetallicGold)
    )

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerContentColor = TextWhite,
        modifier = Modifier.width(325.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Imagen de fondo fija y transparente fijo (NO cambian de color al cambiar de tema)
            KdfThemedAppBackground(modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(vertical = 12.dp)
            ) {
                // Identity Card + Selector Rápido de Bordes y Letras de 2 Colores (Ej: Oro con Plata)
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(KdfThemeManager.borderWidth, DualMetallicBorderBrush),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                navController.navigate("google_auth_link") { launchSingleTop = true }
                                onClose()
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(KdfThemeManager.borderWidth, DualMetallicBorderBrush, CircleShape)
                                    .background(KdfThemeManager.FIXED_BACKGROUND_COLOR),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = currentTheme.appIconRes),
                                    contentDescription = currentTheme.appIconStyleName,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        com.example.engine.KdfOrchestratorClient.linkedGoogleName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            brush = DualMetallicTextBrush,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = SurfaceCardElevated,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(0.8.dp, DualMetallicBorderBrush)
                                    ) {
                                        Text(
                                            com.example.engine.KdfOrchestratorClient.authRole,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    com.example.engine.KdfOrchestratorClient.linkedGoogleEmail,
                                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                )
                                Text(
                                    "App: ${com.example.engine.KdfOrchestratorClient.appIdHeader} · ${currentTheme.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Barra de conmutación rápida de Bordes y Letras en 2 Colores (Fondo Fijo)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isGoldSilver = activeCssMode == KdfCssPaletteMode.DARK_GOLD_METALLIC
                            val isSilverGold = activeCssMode == KdfCssPaletteMode.LIGHT_SILVER_METALLIC
                            val isThemeDual = activeCssMode == KdfCssPaletteMode.THEME_METALLIC

                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.DARK_GOLD_METALLIC)
                                    Toast.makeText(context, "Bordes y Letras: Oro con Plata (Fondo Fijo)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                border = BorderStroke(
                                    if (isGoldSilver) 2.dp else 1.dp,
                                    Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFE2E8F0)))
                                )
                            ) {
                                Text(
                                    "Oro / Plata",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFE2E8F0))),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.LIGHT_SILVER_METALLIC)
                                    Toast.makeText(context, "Bordes y Letras: Plata con Oro (Fondo Fijo)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                border = BorderStroke(
                                    if (isSilverGold) 2.dp else 1.dp,
                                    Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFFFD700)))
                                )
                            ) {
                                Text(
                                    "Plata / Oro",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFFFD700))),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.THEME_METALLIC)
                                    Toast.makeText(context, "Bordes y Letras: 2 Colores del Tema Activo (Fondo Fijo)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                border = BorderStroke(if (isThemeDual) 2.dp else 1.dp, DualMetallicBorderBrush)
                            ) {
                                Text(
                                    "Bicolor Tema",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Acceso Rápido a Estudio de Temas, Guía de Mi Red y Centro de Ajustes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onClose()
                                    onOpenThemeStudio()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, DualMetallicBorderBrush)
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    "Temas",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onClose()
                                    onOpenNetworkGuide()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, DualMetallicBorderBrush)
                            ) {
                                Icon(Icons.Default.Router, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    "Mi Red",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onClose()
                                    onOpenSettings()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, DualMetallicBorderBrush)
                            ) {
                                Icon(
                                    if (isPremium) Icons.Default.WorkspacePremium else Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = MetallicGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    if (isPremium) "Pro" else "Ajustes",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Navigation Modules List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(modules) { module ->
                        val isSelected = currentRoute == module.route
                        Surface(
                            color = if (isSelected) SurfaceCardElevated else SurfaceCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (isSelected) KdfThemeManager.borderWidth else 1.dp,
                                DualMetallicBorderBrush
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    navController.navigate(module.route) {
                                        launchSingleTop = true
                                    }
                                    onClose()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    module.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MetallicGold else SilverPlata,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        module.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            brush = DualMetallicTextBrush,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        module.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            brush = DualMetallicTextBrush
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DualMetallicBorderBrush)
                                )
                            }
                        }
                    }
                }

                // Kill Switch / Salida Segura
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(1.dp)
                        .background(DualMetallicBorderBrush)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DualMetallicBorderBrush),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clickable {
                            Toast.makeText(context, "Kill Switch Activado: Cerrando instancias y limpiando RAM...", Toast.LENGTH_SHORT).show()
                            (context as? Activity)?.finishAffinity()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PowerOff, contentDescription = null, tint = NeonRed, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Kill Switch / Salida Segura",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                "Mata todos los procesos y cierra KDF",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    brush = DualMetallicTextBrush
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
