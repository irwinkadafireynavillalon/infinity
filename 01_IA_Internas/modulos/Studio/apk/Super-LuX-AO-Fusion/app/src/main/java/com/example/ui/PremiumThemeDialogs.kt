package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.KdfAgentHubEngine
import com.example.engine.KdfCoreLogicEngine
import com.example.engine.KdfNotificationHelper
import com.example.service.KdfBackgroundDaemonService
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Cuadro de diálogo "Centro de Ajustes y Control" (AppSettingsDialog):
 * Contiene la sección dedicada para desbloquear el modo "Premium" (UiThemeController.isPremium),
 * los controles de paleta Oro/Plata/Negro/Morado/Blanco, cristales transparentes,
 * Superposición (Overlay sobre otras apps + Mini-HUD + Botón de Borde), Notificaciones y Guía de Red.
 */
@Composable
fun AppSettingsDialog(
    onDismiss: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenNetworkGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPremium = UiThemeController.isPremium
    val activeCssMode = UiThemeController.cssPaletteMode
    var glassAlpha by remember { mutableFloatStateOf(UiThemeController.glassAlpha) }
    var borderWidthVal by remember { mutableFloatStateOf(UiThemeController.borderWidth.value) }
    var floatingEdgeEnabled by remember { mutableStateOf(KdfNotificationHelper.floatingEdgeButtonEnabled) }
    var floatingHudEnabled by remember { mutableStateOf(KdfCoreLogicEngine.floatingTelemetryHudEnabled) }
    var systemOverlayShowing by remember { mutableStateOf(KdfBackgroundDaemonService.isOverlayShowing) }
    var notificationsEnabled by remember { mutableStateOf(KdfNotificationHelper.notificationsEnabled) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        KdfNotificationHelper.notificationsEnabled = true
        notificationsEnabled = true
        KdfNotificationHelper.sendNotification(
            context = context,
            title = "Notificaciones KDF Activas",
            message = if (granted) "Permiso concedido y canal de notificaciones verificado." else "Canal interno activo.",
            category = "Sistema IA"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(16.dp),
            color = KdfThemeManager.FIXED_BACKGROUND_COLOR.copy(alpha = 0.95f),
            border = BorderStroke(UiThemeController.borderWidth, DualMetallicBorderBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Cabecera compacta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Centro de Ajustes y Control",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                "Premium · Superposición · Notificaciones · Bordes y Letras Bicolor",
                                style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = SilverPlata)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(DualMetallicBorderBrush)
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. SECCIÓN DEDICADA DE DESBLOQUEO DEL MODO PREMIUM
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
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
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(DualMetallicBorderBrush),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isPremium) Icons.Default.WorkspacePremium else Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                if (isPremium) "Suscripción KDF Premium Activa" else "Desbloquear Modo Premium",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    brush = DualMetallicTextBrush,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                if (isPremium) {
                                                    "Acceso total desbloqueado: Tema 'Bimetálico Real Perla', Temas Launch KDF y Agente Pro."
                                                } else {
                                                    "Activa el modo Premium para desbloquear el tema 'Bimetálico Real Perla' y funciones exclusivas."
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isPremium,
                                        onCheckedChange = { enabled ->
                                            UiThemeController.setPremium(context, enabled)
                                            KdfAgentHubEngine.logAgentAction(
                                                "Suscripción",
                                                if (enabled) "Modo Premium Desbloqueado" else "Modo Estándar Activo",
                                                "Estado isPremium persistido en UiThemeController."
                                            )
                                            Toast.makeText(
                                                context,
                                                if (enabled) "Modo Premium desbloqueado exitosamente" else "Modo Premium desactivado",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = MetallicGold
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isPremium) {
                                        Button(
                                            onClick = {
                                                UiThemeController.setPremium(context, true)
                                                KdfAgentHubEngine.logAgentAction(
                                                    "Suscripción",
                                                    "Modo Premium Activado",
                                                    "Tema 'Bimetálico Real Perla' y funciones exclusivas desbloqueadas."
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "¡Modo Premium Activado! Tema 'Bimetálico Real Perla' desbloqueado.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFFFD700),
                                                contentColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Desbloquear Premium Ahora", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium.copy(color = Color.Black))
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onOpenThemeStudio,
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Palette, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "Abrir Estudio de Temas (ThemeStudio)",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    brush = DualMetallicTextBrush,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. SUPERPOSICIÓN TOTAL, NOTIFICACIONES Y GUÍA DE MI RED
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Router, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Superposición, Notificaciones & Guía de Red",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Button(
                                        onClick = onOpenNetworkGuide,
                                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Guía de Mi Red", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall.copy(color = Color.Black))
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DualMetallicBorderBrush))

                                // Superposición sobre otras apps (SYSTEM_ALERT_WINDOW)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Superposición sobre Otras Apps (Overlay)",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            "Ventana flotante de sistema 127.0.0.1:8888 en segundo plano",
                                            style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                        )
                                    }
                                    Switch(
                                        checked = systemOverlayShowing || floatingHudEnabled,
                                        onCheckedChange = { enabled ->
                                            floatingHudEnabled = enabled
                                            KdfCoreLogicEngine.saveHardwareConfig(context, floatingHud = enabled)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context) && enabled) {
                                                runCatching {
                                                    val intent = Intent(
                                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                        Uri.parse("package:${context.packageName}")
                                                    )
                                                    context.startActivity(intent)
                                                }
                                            }
                                            KdfBackgroundDaemonService.toggleOverlay(context)
                                            systemOverlayShowing = KdfBackgroundDaemonService.isOverlayShowing
                                            Toast.makeText(
                                                context,
                                                if (enabled) "Superposición y Mini-HUD activados" else "Superposición desactivada",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                                    )
                                }

                                // Botón Flotante de Borde
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Botón Flotante de Borde",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            "Acceso rápido compacto acoplado al borde lateral",
                                            style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                        )
                                    }
                                    Switch(
                                        checked = floatingEdgeEnabled,
                                        onCheckedChange = {
                                            floatingEdgeEnabled = it
                                            KdfNotificationHelper.floatingEdgeButtonEnabled = it
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                                    )
                                }

                                // Mini-HUD de Telemetría
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Mini-HUD de Telemetría (CPU/RAM)",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            "Monitor compacto arrastrable en tiempo real",
                                            style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                        )
                                    }
                                    Switch(
                                        checked = floatingHudEnabled,
                                        onCheckedChange = {
                                            floatingHudEnabled = it
                                            KdfCoreLogicEngine.saveHardwareConfig(context, floatingHud = it)
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                                    )
                                }

                                // Notificaciones Activas
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Notificaciones del Sistema KDF",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            "Alertas de Red, Agente IA y Compilación en barra de estado",
                                            style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    KdfNotificationHelper.sendNotification(
                                                        context = context,
                                                        title = "KDF Studio · Notificaciones Listas",
                                                        message = "Notificaciones, Superposición y Guía de Red funcionando al 100%.",
                                                        category = "Sistema IA"
                                                    )
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            border = BorderStroke(1.dp, DualMetallicBorderBrush)
                                        ) {
                                            Text("Probar", style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush, fontWeight = FontWeight.Bold))
                                        }
                                        Switch(
                                            checked = notificationsEnabled,
                                            onCheckedChange = {
                                                notificationsEnabled = it
                                                KdfNotificationHelper.notificationsEnabled = it
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. ACCESO DIRECTO AL ESTUDIO DE TEMAS (ThemeStudioDialog)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Estudio de Temas Launch KDF (ThemeStudio)",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            "Tema actual: ${UiThemeController.currentTheme.name} (Imagen de fondo y transparente fijos)",
                                            style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                        )
                                    }
                                    Button(
                                        onClick = onOpenThemeStudio,
                                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Catálogo de Temas", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall.copy(color = Color.Black))
                                    }
                                }
                            }
                        }
                    }

                    // 4. BORDES Y LETRAS COMBINADOS EN 2 COLORES (EJ: ORO CON PLATA) · FONDO E IMAGEN FIJOS
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, DualMetallicBorderBrush),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Combinación de 2 Colores en Bordes y Letras (Fondo y Transparente Fijos):",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        brush = DualMetallicTextBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            UiThemeController.setCssPaletteMode(context, KdfCssPaletteMode.DARK_GOLD_METALLIC)
                                        },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(
                                            if (activeCssMode == KdfCssPaletteMode.DARK_GOLD_METALLIC) 2.dp else 1.dp,
                                            Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFE2E8F0)))
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            "Oro con Plata",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                brush = Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFE2E8F0))),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            UiThemeController.setCssPaletteMode(context, KdfCssPaletteMode.LIGHT_SILVER_METALLIC)
                                        },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(
                                            if (activeCssMode == KdfCssPaletteMode.LIGHT_SILVER_METALLIC) 2.dp else 1.dp,
                                            Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFFFD700)))
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            "Plata con Oro",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFFFD700))),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            UiThemeController.setCssPaletteMode(context, KdfCssPaletteMode.THEME_METALLIC)
                                        },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(
                                            if (activeCssMode == KdfCssPaletteMode.THEME_METALLIC) 2.dp else 1.dp,
                                            DualMetallicBorderBrush
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            "2 Colores Tema",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                brush = DualMetallicTextBrush,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                Text(
                                    "Grosor de Bordes Bicolor (${"%.1f".format(borderWidthVal)} dp):",
                                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                                )
                                Slider(
                                    value = borderWidthVal,
                                    onValueChange = {
                                        borderWidthVal = it
                                        UiThemeController.borderWidth = it.dp
                                    },
                                    valueRange = 0.8f..3.0f,
                                    colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = SilverPlata)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Listo y Guardar Ajustes", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge.copy(color = Color.Black))
                }
            }
        }
    }
}

/**
 * Cuadro de diálogo "Guía de Mi Red Multi-Enlace & Orquestador KDF-Studio" (NetworkAndOverlayGuideDialog):
 * Configurado con los parámetros exactos de KDF-Studio (Edición Privada Exclusiva de Kadafi):
 * • ID de Aplicación (X-KDF-App): kdf-studio
 * • Llave Maestra (X-KDF-Token): KDF-MASTER-KADAFI-2026
 * • Orden de detección automática por IP numérica (:8888):
 *   1) http://127.0.0.1:8888 (Local en Termux / Celular)
 *   2) http://192.168.100.17:8888 (Red Wi-Fi del Módem)
 *   3) http://192.168.43.1:8888 (Hotspot Offline Sin Internet)
 *   4) http://10.88.0.1:8888 (VPN)
 * • DNS Interno Configurado: 94.140.14.14 y 94.140.15.15 (AdGuard DNS sin anuncios)
 * • Puerto Interno de IAs Locales (Manejado por el Orquestador): 4250
 */
@Composable
fun NetworkAndOverlayGuideDialog(
    onDismiss: () -> Unit,
    onOpenFullNetworkScreen: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val telemetry = remember { KdfCoreLogicEngine.getLiveSystemTelemetry(context) }
    var activeUrl by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.activeBaseUrl) }
    var customUrlInput by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.customNumericUrl) }
    var appIdInput by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.appIdHeader) }
    var tokenInput by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.masterTokenHeader) }
    var dnsPrimaryInput by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.dnsPrimary) }
    var dnsSecondaryInput by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.dnsSecondary) }
    var internalAiPortInput by remember { mutableIntStateOf(com.example.engine.KdfOrchestratorClient.internalAiPort) }
    var timeoutSec by remember { mutableIntStateOf(com.example.engine.KdfOrchestratorClient.connectionTimeoutSec) }
    var probeStatus by remember { mutableStateOf(com.example.engine.KdfOrchestratorClient.lastConnectionStatus) }
    var floatingHudEnabled by remember { mutableStateOf(KdfCoreLogicEngine.floatingTelemetryHudEnabled) }
    var floatingEdgeEnabled by remember { mutableStateOf(KdfNotificationHelper.floatingEdgeButtonEnabled) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(16.dp),
            color = DarkObsidian.copy(alpha = 0.96f),
            border = BorderStroke(UiThemeController.borderWidth, UiThemeController.effectiveBorderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Parámetros de Conexión KDF-Studio",
                                color = MetallicGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Edición Privada Exclusiva de Kadafi · Orquestador :8888 · IA Local :4250",
                                color = NeonGreen,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = SilverPlata)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = UiThemeController.effectiveBorderColor.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Estado en Vivo de Mi Red & Headers Obligatorios
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCardElevated),
                            border = BorderStroke(1.dp, NeonGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Orquestador KDF-Studio (:8888) en Vivo",
                                        color = NeonGreen,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Surface(
                                        color = NeonGreen.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.8.dp, NeonGreen)
                                    ) {
                                        Text(
                                            "IP NUMÉRICA :8888",
                                            color = NeonGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text("• X-KDF-App: $appIdInput", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text("• X-KDF-Token: $tokenInput", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text("• URL Activa (:8888): $activeUrl (Timeout: ${timeoutSec}s)", color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text("• DNS Interno AdGuard: $dnsPrimaryInput y $dnsSecondaryInput", color = SilverPlata, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text("• Puerto Interno IAs Locales: $internalAiPortInput (Modelo: ${com.example.engine.KdfOrchestratorClient.activeLocalModelId})", color = TextWhite, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text("• IP Dispositivo: ${telemetry.localIp} · Red: ${telemetry.networkType}", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                Text(probeStatus, color = NeonGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            KdfBackgroundDaemonService.startDaemon(context)
                                            scope.launch {
                                                val res = com.example.engine.KdfOrchestratorClient.autoDetectBestEndpoint(context)
                                                activeUrl = com.example.engine.KdfOrchestratorClient.activeBaseUrl
                                                probeStatus = res.summary
                                                Toast.makeText(context, probeStatus, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                                    ) {
                                        Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Auto-Detectar :8888", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenFullNetworkScreen,
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, MetallicGold)
                                    ) {
                                        Icon(Icons.Default.SettingsEthernet, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Abrir APN/VPN/DNS", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Lista de Enlaces en Orden de Prioridad Estricto (:8888)
                    item {
                        Text(
                            "Detección Automática de Enlace (Solo IP Numérica al Puerto 8888):",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    items(com.example.engine.KdfOrchestratorClient.strictPriorityEndpoints) { (title, url, subtitle) ->
                        val isSelected = activeUrl == url
                        Surface(
                            color = if (isSelected) SurfaceCardElevated else SurfaceCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (isSelected) 1.5.dp else 0.8.dp, if (isSelected) MetallicGold else SilverPlata.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeUrl = url
                                    com.example.engine.KdfOrchestratorClient.activeBaseUrl = url
                                    KdfAgentHubEngine.activeNetworkEndpointUrl = url
                                    probeStatus = "Enlace prioritario activado: $title ($url)"
                                    com.example.engine.KdfOrchestratorClient.lastConnectionStatus = probeStatus
                                    KdfAgentHubEngine.lastNetworkProbeStatus = probeStatus
                                    com.example.engine.KdfOrchestratorClient.saveConfig(context)
                                    KdfAgentHubEngine.saveAll(context)
                                    Toast.makeText(context, "Enlace activo: $url", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isSelected) Icons.Default.CheckCircle else Icons.Default.WifiTethering,
                                    contentDescription = null,
                                    tint = if (isSelected) NeonGreen else MetallicGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text(url, color = MetallicGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                    Text(subtitle, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                                }
                                if (isSelected) {
                                    Text("ACTIVO", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Campos Editables de Parámetros Exactos de Conexión KDF-Studio
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Variables y Encabezados de KDF-Studio (SharedPreferences):", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = appIdInput,
                                        onValueChange = { appIdInput = it },
                                        label = { Text("X-KDF-App") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = tokenInput,
                                        onValueChange = { tokenInput = it },
                                        label = { Text("X-KDF-Token") },
                                        modifier = Modifier.weight(1.4f),
                                        singleLine = true
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = dnsPrimaryInput,
                                        onValueChange = { dnsPrimaryInput = it },
                                        label = { Text("DNS 1 (AdGuard)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = dnsSecondaryInput,
                                        onValueChange = { dnsSecondaryInput = it },
                                        label = { Text("DNS 2 (AdGuard)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = internalAiPortInput.toString(),
                                        onValueChange = { internalAiPortInput = it.toIntOrNull() ?: 4250 },
                                        label = { Text("Puerto IA") },
                                        modifier = Modifier.weight(0.75f),
                                        singleLine = true
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customUrlInput,
                                        onValueChange = { customUrlInput = it },
                                        label = { Text("URL IP Numérica (:8888)") },
                                        modifier = Modifier.weight(1.6f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = timeoutSec.toString(),
                                        onValueChange = { timeoutSec = it.toIntOrNull()?.coerceIn(5, 120) ?: 20 },
                                        label = { Text("Timeout (s)") },
                                        modifier = Modifier.weight(0.7f),
                                        singleLine = true
                                    )
                                }
                                Button(
                                    onClick = {
                                        val cleanUrl = com.example.engine.KdfOrchestratorClient.sanitizeNumericUrl(customUrlInput)
                                        customUrlInput = cleanUrl
                                        activeUrl = cleanUrl
                                        com.example.engine.KdfOrchestratorClient.appIdHeader = appIdInput.ifBlank { "kdf-studio" }
                                        com.example.engine.KdfOrchestratorClient.masterTokenHeader = tokenInput.ifBlank { "KDF-MASTER-KADAFI-2026" }
                                        com.example.engine.KdfOrchestratorClient.dnsPrimary = dnsPrimaryInput.ifBlank { "94.140.14.14" }
                                        com.example.engine.KdfOrchestratorClient.dnsSecondary = dnsSecondaryInput.ifBlank { "94.140.15.15" }
                                        com.example.engine.KdfOrchestratorClient.internalAiPort = internalAiPortInput
                                        com.example.engine.KdfOrchestratorClient.customNumericUrl = cleanUrl
                                        com.example.engine.KdfOrchestratorClient.activeBaseUrl = cleanUrl
                                        com.example.engine.KdfOrchestratorClient.connectionTimeoutSec = timeoutSec
                                        com.example.engine.KdfOrchestratorClient.saveConfig(context)
                                        probeStatus = "Configuración guardada: $cleanUrl · X-KDF-App: ${com.example.engine.KdfOrchestratorClient.appIdHeader} · Puerto IA: $internalAiPortInput"
                                        com.example.engine.KdfOrchestratorClient.lastConnectionStatus = probeStatus
                                        KdfAgentHubEngine.saveAll(context)
                                        Toast.makeText(context, "Parámetros KDF-Studio Kadafi guardados", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                                ) {
                                    Text("Guardar Parámetros KDF-Studio (:8888 / :4250)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Controles de Superposición en la Guía de Red
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, SilverPlata.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Superposición & HUD Flotante en Vivo:", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Mini-HUD Flotante + Superposición sobre Apps", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = floatingHudEnabled,
                                        onCheckedChange = {
                                            floatingHudEnabled = it
                                            KdfCoreLogicEngine.saveHardwareConfig(context, floatingHud = it)
                                            KdfBackgroundDaemonService.toggleOverlay(context)
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonGreen)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Botón Flotante de Borde KDF", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = floatingEdgeEnabled,
                                        onCheckedChange = {
                                            floatingEdgeEnabled = it
                                            KdfNotificationHelper.floatingEdgeButtonEnabled = it
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cerrar Parámetros de Red", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Cuadro de diálogo "Estudio de Temas Launch KDF" (ThemeStudioDialog):
 * Muestra todos los temas disponibles, incluyendo "Bimetálico Real Perla" y "Launch KDF Oro & Plata Imperial"
 * configurados como Premium y bloqueados bajo llave a menos que UiThemeController.isPremium esté activo.
 */
@Composable
fun ThemeStudioDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val allThemes = UiThemeController.allThemes
    val currentThemeIndex = UiThemeController.currentThemeIndex
    val isPremium = UiThemeController.isPremium

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(16.dp),
            color = KdfThemeManager.FIXED_BACKGROUND_COLOR.copy(alpha = 0.95f),
            border = BorderStroke(UiThemeController.borderWidth, DualMetallicBorderBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Estudio de Temas · Bordes y Letras de 2 Colores",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    brush = DualMetallicTextBrush,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                "Ej: Oro con Plata · La imagen de fondo y su transparente NO cambian de color",
                                style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = SilverPlata)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Banner de estado Premium en el Estudio de Temas
                Surface(
                    color = SurfaceCardElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DualMetallicBorderBrush),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (isPremium) Icons.Default.WorkspacePremium else Icons.Default.Lock,
                                contentDescription = null,
                                tint = MetallicGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isPremium) {
                                    "Modo Premium Activo: Todos los temas bicolores exclusivos ('Bimetálico Real Perla' y Launch KDF) están desbloqueados."
                                } else {
                                    "Temas exclusivos como 'Bimetálico Real Perla' están bloqueados bajo llave. Desbloquea Premium para usarlos."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                            )
                        }
                        if (!isPremium) {
                            Spacer(modifier = Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = onOpenSettings,
                                border = BorderStroke(1.dp, DualMetallicBorderBrush),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "Desbloquear",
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

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(allThemes) { index, theme ->
                        val isSelected = currentThemeIndex == index
                        val isLocked = theme.isPremium && !isPremium
                        val themeDualBorder = Brush.linearGradient(
                            colors = listOf(theme.primary, theme.secondary, theme.primary)
                        )
                        val themeDualText = Brush.linearGradient(
                            colors = listOf(theme.primary, theme.secondary)
                        )

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) SurfaceCardElevated else SurfaceCard
                            ),
                            border = BorderStroke(
                                if (isSelected) 2.2.dp else 1.2.dp,
                                themeDualBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isLocked) {
                                        Toast.makeText(
                                            context,
                                            "El tema '${theme.name}' es exclusivo Premium. Desbloquéalo en el Centro de Ajustes y Control.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onOpenSettings()
                                    } else {
                                        UiThemeController.setTheme(context, index)
                                        Toast.makeText(
                                            context,
                                            "Tema '${theme.name}' aplicado (Bordes y Letras en 2 colores · Fondo Fijo)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(KdfThemeManager.FIXED_BACKGROUND_COLOR)
                                        .border(1.5.dp, themeDualBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLocked) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Tema Premium Bloqueado",
                                            tint = theme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = theme.appIconRes),
                                            contentDescription = theme.name,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            theme.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                brush = themeDualText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        if (theme.isPremium) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = SurfaceCard,
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(0.8.dp, themeDualBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        if (isLocked) Icons.Default.Lock else Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = theme.primary,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        "PREMIUM",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            brush = themeDualText,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        theme.description,
                                        style = MaterialTheme.typography.labelSmall.copy(brush = themeDualText)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(theme.primary)
                                                .border(1.dp, theme.secondary, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(theme.secondary)
                                                .border(1.dp, theme.primary, CircleShape)
                                        )
                                        Text(
                                            "Bordes y Letras en 2 Colores",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                brush = themeDualText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Activo", tint = theme.primary)
                                } else if (isLocked) {
                                    Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = theme.primary)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, DualMetallicBorderBrush)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = SilverPlata, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Centro de Ajustes",
                            style = MaterialTheme.typography.labelSmall.copy(
                                brush = DualMetallicTextBrush,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Text("Cerrar Estudio", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall.copy(color = Color.Black))
                    }
                }
            }
        }
    }
}
