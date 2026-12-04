package com.example.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.*
import com.example.engine.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesKdfScreen(
    onNavigateBack: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Cuenta & Sinc", "Temas Bicolor (Oro/Plata)", "Notificaciones", "Kernel & Hardware")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Cabecera
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Centro de Control Maestro",
                    style = MaterialTheme.typography.titleLarge.copy(
                        brush = DualMetallicTextBrush,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    "BIOS Meta-DevOS · Bordes y Letras de 2 Colores · Fondo Fijo",
                    style = MaterialTheme.typography.labelSmall.copy(brush = DualMetallicTextBrush)
                )
            }
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, DualMetallicBorderBrush)
            ) {
                Text(
                    "ROOT KERNEL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        brush = DualMetallicTextBrush,
                        fontWeight = FontWeight.Bold
                    ),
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
                                brush = DualMetallicTextBrush,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> AccountSyncTab()
                1 -> ThemeAppearanceTab()
                2 -> NotificationsSettingsTab()
                3 -> HardwareDeveloperTab()
            }
        }
    }
}

// -------------------------------------------------------------
// A. SINCRONIZACIÓN Y CUENTA DE DESARROLLADOR
// -------------------------------------------------------------
@Composable
fun AccountSyncTab() {
    val context = LocalContext.current
    var isFirebaseSyncActive by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DarkObsidian)
                                .border(1.5.dp, MetallicGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("irwinkadafireynavillalon@gmail.com", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Alias: KDF-Root-Architect", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                            Text("Rango: Meta-DevOS Master Developer", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isFirebaseSyncActive) NeonGreen else Color.Gray))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isFirebaseSyncActive) "Firebase Auth: Conectado a Nube Privada" else "Firebase Auth: Desconectado",
                                color = if (isFirebaseSyncActive) NeonGreen else SilverPlata,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        TextButton(
                            onClick = {
                                isFirebaseSyncActive = !isFirebaseSyncActive
                                Toast.makeText(context, if (isFirebaseSyncActive) "Sesión iniciada con Firebase" else "Sesión cerrada", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(if (isFirebaseSyncActive) "Desconectar" else "Iniciar Sesión", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, if (KdfThemeManager.isPremium) NeonGreen else MetallicGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (KdfThemeManager.isPremium) Icons.Default.Star else Icons.Default.Lock, contentDescription = null, tint = if (KdfThemeManager.isPremium) NeonGreen else MetallicGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(if (KdfThemeManager.isPremium) "Modo Premium Activo" else "Desbloquear Modo Premium", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(if (KdfThemeManager.isPremium) "Disfrutas de temas exclusivos y funciones avanzadas." else "Accede a temas exclusivos como 'Bimetálico Real Perla'.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!KdfThemeManager.isPremium) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                KdfThemeManager.setPremium(context, true)
                                Toast.makeText(context, "Modo Premium activado", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Text("Activar Premium Ahora")
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Gestión de Sesiones Activas en Tiempo Real",
                style = MaterialTheme.typography.titleSmall,
                color = MetallicGold,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SessionDeviceRow(
                        device = "Samsung Galaxy S24 Ultra (Este Dispositivo)",
                        location = "Ciudad de México · IP: 189.204.x.x",
                        status = "Activo Ahora",
                        isCurrent = true,
                        onTerminate = {}
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.15f))
                    SessionDeviceRow(
                        device = "Pixel Tablet Dev Station",
                        location = "Guadalajara · IP: 187.190.x.x",
                        status = "Última sincronización: hace 2 horas",
                        isCurrent = false,
                        onTerminate = { Toast.makeText(context, "Cierre forzado remoto enviado al dispositivo", Toast.LENGTH_SHORT).show() }
                    )
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.15f))
                    SessionDeviceRow(
                        device = "Estación Linux Kernel (SSH Daemon)",
                        location = "Monterrey · IP: 201.140.x.x",
                        status = "En espera · Token temporal",
                        isCurrent = false,
                        onTerminate = { Toast.makeText(context, "Sesión revocada exitosamente", Toast.LENGTH_SHORT).show() }
                    )
                }
            }
        }
    }
}

@Composable
fun SessionDeviceRow(
    device: String,
    location: String,
    status: String,
    isCurrent: Boolean,
    onTerminate: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(device, color = TextWhite, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(location, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
            Text(status, color = if (isCurrent) NeonGreen else Color.Gray, style = MaterialTheme.typography.labelSmall)
        }
        if (!isCurrent) {
            OutlinedButton(
                onClick = onTerminate,
                border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Cierre Remoto", color = NeonRed, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// -------------------------------------------------------------
// B. PERSONALIZACIÓN DE INTERFAZ, TEMAS Y FONDOS
// -------------------------------------------------------------
@Composable
fun ThemeAppearanceTab() {
    val context = LocalContext.current
    val currentThemeIndex = KdfThemeManager.currentThemeIndex
    val allThemes = KdfThemeManager.allThemes
    val activeTheme = KdfThemeManager.currentTheme

    var fontSizeScale by remember { mutableStateOf(KdfThemeManager.fontSizeScale) }
    var selectedFontColorName by remember { mutableStateOf("Según Tema") }
    var borderWidth by remember(currentThemeIndex) { mutableStateOf(KdfThemeManager.borderWidth.value) }
    var glassAlpha by remember(currentThemeIndex) { mutableStateOf(KdfThemeManager.glassAlpha) }
    var selectedBorderColorName by remember { mutableStateOf("Según Tema") }
    var selectedBgColorName by remember { mutableStateOf("Según Tema") }

    // Selector para agregar imagen de fondo desde galería
    val bgImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            KdfThemeManager.setCustomBackgroundUri(context, uri.toString())
            Toast.makeText(context, "Imagen de fondo de aplicación actualizada", Toast.LENGTH_SHORT).show()
        }
    }

    var ttsVolume by remember { mutableStateOf(KdfCoreLogicEngine.ttsVolume) }
    var ttsPitch by remember { mutableStateOf(KdfCoreLogicEngine.ttsPitch) }
    var ttsSpeed by remember { mutableStateOf(KdfCoreLogicEngine.ttsSpeed) }

    val activeCssMode = KdfThemeManager.cssPaletteMode
    var cssHexPrimary by remember(currentThemeIndex, activeCssMode) {
        mutableStateOf(KdfThemeManager.colorToCssHex(KdfThemeManager.effectivePrimaryMetallicColor))
    }
    var cssHexSecondary by remember(currentThemeIndex, activeCssMode) {
        mutableStateOf(KdfThemeManager.colorToCssHex(KdfThemeManager.effectiveSecondaryMetallicColor))
    }
    var cssHexBorder by remember(currentThemeIndex, activeCssMode) {
        mutableStateOf(KdfThemeManager.colorToCssHex(KdfThemeManager.effectiveBorderColor))
    }
    var cssHexFont by remember(currentThemeIndex, activeCssMode) {
        mutableStateOf(KdfThemeManager.colorToCssHex(KdfThemeManager.effectiveFontColor))
    }

    val fontColorMap = mapOf(
        "Plateado Metálico (#D8E2EC)" to Color(0xFFD8E2EC),
        "Dorado Metálico (#D4AF37)" to Color(0xFFD4AF37),
        "Negro Obsidiana (#08090C)" to Color(0xFF08090C),
        "Morado Imperial (#B56BFF)" to Color(0xFFB56BFF),
        "Blanco Puro (#FFFFFF)" to Color(0xFFFFFFFF),
        "Blanco Lavanda (#F5E8FF)" to Color(0xFFF5E8FF),
        "Oro Puro 24K (#FFDF73)" to Color(0xFFFFDF73),
        "Cian Cromado (#00F0FF)" to Color(0xFF00F0FF),
        "Verde Fósforo (#39FF14)" to Color(0xFF39FF14)
    )

    val borderColorMap = mapOf(
        "Plateado Metálico (#D8E2EC)" to Color(0xFFD8E2EC),
        "Dorado Metálico (#D4AF37)" to Color(0xFFD4AF37),
        "Negro Obsidiana (#08090C)" to Color(0xFF08090C),
        "Morado Imperial (#B56BFF)" to Color(0xFFB56BFF),
        "Morado Real (#7B2CBF)" to Color(0xFF7B2CBF),
        "Blanco Puro (#FFFFFF)" to Color(0xFFFFFFFF),
        "Cian Cromado (#00F0FF)" to Color(0xFF00F0FF),
        "Carmesí Metálico (#FF2A4B)" to Color(0xFFFF2A4B),
        "Esmeralda (#00FF66)" to Color(0xFF00FF66)
    )

    val universalBgMap = mapOf(
        "Plateado Dorado con Negro (Cristal)" to Pair(Color(0xFF06070A), Color(0xFF0E1117)),
        "Morado con Blanco (Cristal)" to Pair(Color(0xFF140724), Color(0xFF230E3B)),
        "Fusión Plata/Oro/Negro & Morado/Blanco" to Pair(Color(0xFF090610), Color(0xFF160D26)),
        "Obsidiana OLED" to Pair(Color(0xFF000000), Color(0xFF0D0D0D)),
        "Azul Cobalto Metálico" to Pair(Color(0xFF070D19), Color(0xFF101B30)),
        "Matrix Esmeralda" to Pair(Color(0xFF020B05), Color(0xFF071A0E)),
        "Carmesí Imperial" to Pair(Color(0xFF120306), Color(0xFF21070D))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. MOTOR DE PALETAS DE COLORES TIPO CSS METÁLICAS (BORDES, TRANSPARENTES Y LETRAS: PLATEADOS DORADOS CON NEGROS Y MORADO CON BLANCO)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = MetallicGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Bordes, Transparentes y Letras CSS",
                                    color = MetallicGold,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Plateados Dorados con Negros · Morado con Blanco · Sincronizado en toda la app",
                                    color = SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Surface(
                            color = SurfaceCardElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Text(
                                "CSS3 :root",
                                color = MetallicGold,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Barra de demostración de Gradiente Metálico CSS en Vivo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MetallicPrimaryBrush)
                            .border(KdfThemeManager.borderWidth, KdfThemeManager.effectiveBorderColor, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (activeCssMode) {
                                KdfCssPaletteMode.DARK_GOLD_METALLIC -> "BORDES, TRANSPARENTES Y LETRAS: PLATEADOS DORADOS CON NEGROS"
                                KdfCssPaletteMode.LIGHT_SILVER_METALLIC -> "BORDES, TRANSPARENTES Y LETRAS: MORADO CON BLANCO"
                                KdfCssPaletteMode.THEME_METALLIC -> "FUSIÓN DUAL: PLATEADO DORADO NEGRO & MORADO BLANCO"
                            },
                            color = if (activeCssMode == KdfCssPaletteMode.LIGHT_SILVER_METALLIC) Color(0xFF140724) else Color(0xFF08090C),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Botón 1: Plateados Dorados con Negros (Bordes, Transparentes y Letras)
                    val isDarkGoldSelected = activeCssMode == KdfCssPaletteMode.DARK_GOLD_METALLIC
                    OutlinedButton(
                        onClick = {
                            KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.DARK_GOLD_METALLIC)
                            borderWidth = KdfThemeManager.borderWidth.value
                            glassAlpha = KdfThemeManager.glassAlpha
                            Toast.makeText(
                                context,
                                "Aplicado: Bordes, Transparentes y Letras en Plateados Dorados con Negros",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isDarkGoldSelected) 2.dp else 1.dp, Color(0xFFD4AF37)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkGoldSelected) Color(0xFF10131A) else SurfaceCard
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "1. Bordes, Transparentes y Letras: Plateados Dorados con Negros",
                                    color = Color(0xFFD4AF37),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Plateado (#D8E2EC), Dorado (#D4AF37) y Negro (#08090C) en todos los bordes, capas transparentes y letras.",
                                    color = Color(0xFFD8E2EC),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFD8E2EC)).border(1.dp, Color.Black, CircleShape))
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFD4AF37)).border(1.dp, Color.Black, CircleShape))
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(0xFF08090C)).border(1.dp, Color(0xFFD4AF37), CircleShape))
                            }
                        }
                    }

                    if (isDarkGoldSelected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.useBlackInkBordersInDarkMode = false
                                    KdfThemeManager.customBorderColor = Color(0xFFD4AF37)
                                    KdfThemeManager.customSurfaceColor = Color(0xFF08090C)
                                    KdfThemeManager.customFontColor = Color(0xFFF5EFE0)
                                    Toast.makeText(context, "Bordes Dorados/Plateados + Cristal Negro + Letras Oro/Plata", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color(0xFFD4AF37))
                            ) {
                                Text("Borde Oro/Plata + Negro", color = Color(0xFFD4AF37), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.useBlackInkBordersInDarkMode = true
                                    KdfThemeManager.customBorderColor = Color(0xFFD8E2EC)
                                    KdfThemeManager.customSurfaceColor = Color(0xFF08090C)
                                    KdfThemeManager.customFontColor = Color(0xFFD8E2EC)
                                    Toast.makeText(context, "Bordes y Letras Plateados/Dorados con Cristal Negro", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color(0xFFD8E2EC))
                            ) {
                                Text("Borde/Letra Plata + Oro/Negro", color = Color(0xFFD8E2EC), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Botón 2: Morado con Blanco (Bordes, Transparentes y Letras)
                    val isLightSilverSelected = activeCssMode == KdfCssPaletteMode.LIGHT_SILVER_METALLIC
                    OutlinedButton(
                        onClick = {
                            KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.LIGHT_SILVER_METALLIC)
                            borderWidth = KdfThemeManager.borderWidth.value
                            glassAlpha = KdfThemeManager.glassAlpha
                            Toast.makeText(
                                context,
                                "Aplicado: Bordes, Transparentes y Letras en Morado con Blanco",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isLightSilverSelected) 2.dp else 1.dp, Color(0xFFB56BFF)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isLightSilverSelected) Color(0xFF281042) else SurfaceCard
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "2. Bordes, Transparentes y Letras: Morado con Blanco",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Morado Imperial (#B56BFF / #7B2CBF) y Blanco Puro (#FFFFFF) en bordes, cristal transparente y letras.",
                                    color = Color(0xFFF3E8FF),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(0xFFB56BFF)).border(1.dp, Color.White, CircleShape))
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(0xFF7B2CBF)).border(1.dp, Color.White, CircleShape))
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFB56BFF), CircleShape))
                            }
                        }
                    }

                    if (isLightSilverSelected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.customBorderColor = Color(0xFFB56BFF)
                                    KdfThemeManager.customSurfaceColor = Color(0xFF230E3B)
                                    KdfThemeManager.customFontColor = Color.White
                                    Toast.makeText(context, "Bordes Morados + Letras Blancas + Cristal Morado Transparente", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color(0xFFB56BFF))
                            ) {
                                Text("Borde Morado + Letra Blanca", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    KdfThemeManager.customBorderColor = Color.White
                                    KdfThemeManager.customSurfaceColor = Color(0xFF2D124D)
                                    KdfThemeManager.customFontColor = Color(0xFFF5E8FF)
                                    Toast.makeText(context, "Bordes Blancos + Cristal Morado + Letras Blanco/Morado", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color.White)
                            ) {
                                Text("Borde Blanco + Cristal Morado", color = Color(0xFFB56BFF), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Botón 3: Fusión Dual (Plateado Dorado con Negro & Morado con Blanco)
                    val isThemeMetallicSelected = activeCssMode == KdfCssPaletteMode.THEME_METALLIC
                    OutlinedButton(
                        onClick = {
                            KdfThemeManager.setCssPaletteMode(context, KdfCssPaletteMode.THEME_METALLIC)
                            borderWidth = KdfThemeManager.borderWidth.value
                            glassAlpha = KdfThemeManager.glassAlpha
                            Toast.makeText(
                                context,
                                "Fusión Dual aplicada: Plateado Dorado con Negro & Morado con Blanco (${activeTheme.name})",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isThemeMetallicSelected) 2.dp else 1.dp, activeTheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isThemeMetallicSelected) SurfaceCardElevated else SurfaceCard
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "3. Fusión Dual: Plateado Dorado con Negro & Morado con Blanco (${activeTheme.name})",
                                    color = activeTheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Combina Plateado, Dorado, Negro, Morado y Blanco en bordes, transparentes y letras según el tema.",
                                    color = SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(Color(0xFFD8E2EC), Color(0xFFD4AF37), Color(0xFF08090C), Color(0xFFB56BFF), Color.White).forEach { stopColor ->
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(stopColor).border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(8.dp))

                    // Inspector y Editor de Variables CSS (:root)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Variables CSS Activas (:root)",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        OutlinedButton(
                            onClick = {
                                val cssCode = KdfThemeManager.generateCssStylesheet()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("KDF CSS Palette", cssCode))
                                Toast.makeText(context, "Hoja de estilos CSS copiada al portapapeles", Toast.LENGTH_SHORT).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copiar CSS", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        color = Color(0xFF07090D),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = KdfThemeManager.generateCssStylesheet(),
                            color = Color(0xFF00FF9D),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Personalizar Variables Hexadecimales CSS (#RRGGBB):",
                        color = TextWhite,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cssHexPrimary,
                            onValueChange = { cssHexPrimary = it },
                            label = { Text("--primary-metallic") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = cssHexSecondary,
                            onValueChange = { cssHexSecondary = it },
                            label = { Text("--secondary-metallic") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cssHexBorder,
                            onValueChange = { cssHexBorder = it },
                            label = { Text("--border-color") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = cssHexFont,
                            onValueChange = { cssHexFont = it },
                            label = { Text("--font-color") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            KdfThemeManager.parseCssColorOrNull(cssHexPrimary)?.let { KdfThemeManager.customPrimaryMetallicColor = it }
                            KdfThemeManager.parseCssColorOrNull(cssHexSecondary)?.let { KdfThemeManager.customSecondaryMetallicColor = it }
                            KdfThemeManager.parseCssColorOrNull(cssHexBorder)?.let { KdfThemeManager.customBorderColor = it }
                            KdfThemeManager.parseCssColorOrNull(cssHexFont)?.let { KdfThemeManager.customFontColor = it }
                            Toast.makeText(context, "Variables CSS aplicadas en todos los módulos", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aplicar Variables CSS en Todas las Interfaces", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. SELECTOR DE TEMAS CON PALETA METÁLICA PROPIA
        item {
            Text(
                "Catálogo de Temas con Paleta Metálica CSS, Fondo, Bordes e Icono Propio",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Al seleccionar cualquier tema se aplica su paleta de colores metálicos CSS, imagen de fondo, bordes, letras, transparencia e icono en todos los módulos.",
                color = SilverPlata,
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allThemes.forEachIndexed { index, theme ->
                    val isSelected = currentThemeIndex == index
                    val isLocked = theme.isPremium && !KdfThemeManager.isPremium

                    OutlinedButton(
                        onClick = {
                            if (isLocked) {
                                Toast.makeText(context, "Este tema es Premium. Desbloquéalo en la sección 'Cuenta & Sinc'.", Toast.LENGTH_SHORT).show()
                            } else {
                                KdfThemeManager.setTheme(context, index)
                                borderWidth = theme.defaultBorderWidthDp
                                glassAlpha = theme.defaultGlassAlpha
                                Toast.makeText(
                                    context,
                                    "Tema Metálico CSS '${theme.name}' aplicado en toda la aplicación",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) theme.primary else Color.Gray.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) theme.surfaceElevated else theme.surface,
                            contentColor = if (isSelected) theme.primary else TextWhite
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isLocked) {
                                Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = SilverPlata, modifier = Modifier.size(16.dp))
                            } else {
                                Image(
                                    painter = painterResource(id = theme.appIconRes),
                                    contentDescription = theme.appIconStyleName,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, theme.primary, CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                theme.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // IMAGEN DE FONDO DE LA APLICACIÓN, TRANSPARENCIAS (GLASSMORPHISM) E ICONO SEGÚN EL TEMA
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, activeTheme.primary.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null, tint = activeTheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Imagen de Fondo, Transparencia e Icono de App",
                                    color = activeTheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Fondo activo: ${if (KdfThemeManager.customBackgroundImageUri != null) "Imagen Personalizada de Galería" else activeTheme.backgroundStyleName}",
                                    color = SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vista previa de la imagen de fondo del tema o imagen personalizada + Icono del tema
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(KdfThemeManager.borderWidth, activeTheme.primary, RoundedCornerShape(10.dp))
                    ) {
                        if (!KdfThemeManager.customBackgroundImageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = KdfThemeManager.customBackgroundImageUri,
                                contentDescription = "Fondo Personalizado",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = activeTheme.backgroundImageRes),
                                contentDescription = activeTheme.backgroundStyleName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(activeTheme.background.copy(alpha = (glassAlpha * 0.65f).coerceIn(0.2f, 0.85f)))
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = activeTheme.appIconRes),
                                contentDescription = activeTheme.appIconStyleName,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, activeTheme.primary, CircleShape)
                                    .background(activeTheme.background)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Tema: ${activeTheme.name}",
                                    color = activeTheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "Icono: ${activeTheme.appIconStyleName}",
                                    color = TextWhite,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    "Transparencia Cristal: ${(glassAlpha * 100).toInt()}% · Borde: ${"%.1f".format(borderWidth)}dp",
                                    color = SilverPlata,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Botones para Agregar Imagen de Fondo de Aplicación o Restaurar la del Tema
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { bgImagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeTheme.primary,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Agregar Imagen de Fondo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfThemeManager.setCustomBackgroundUri(context, null)
                                Toast.makeText(context, "Restaurada imagen de fondo propia del tema: ${activeTheme.backgroundStyleName}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, activeTheme.primary)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = activeTheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Usar Fondo del Tema", color = activeTheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selector de Icono de la Aplicación (Sincronizado con el Tema o Manual)
                    Text("Icono de la Aplicación e Identidad Visual:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                KdfThemeManager.customAppIconRes = R.drawable.img_kdf_logo
                                Toast.makeText(context, "Icono aplicado: Escudo Real KDF Oro & Plata", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(if (activeTheme.appIconRes == R.drawable.img_kdf_logo) 2.dp else 1.dp, activeTheme.primary)
                        ) {
                            Image(painter = painterResource(id = R.drawable.img_kdf_logo), contentDescription = null, modifier = Modifier.size(18.dp).clip(CircleShape))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Escudo Real KDF", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                KdfThemeManager.customAppIconRes = R.drawable.kdf_emblem
                                Toast.makeText(context, "Icono aplicado: Emblema Cubo Metatrón & León", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(if (activeTheme.appIconRes == R.drawable.kdf_emblem) 2.dp else 1.dp, activeTheme.primary)
                        ) {
                            Image(painter = painterResource(id = R.drawable.kdf_emblem), contentDescription = null, modifier = Modifier.size(18.dp).clip(CircleShape))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Emblema Metatrón", color = TextWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Control de Transparencia / Glassmorphism según el Tema
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Transparencia de Fondo y Capas (Glassmorphism):", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${(glassAlpha * 100).toInt()}%", color = activeTheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = glassAlpha,
                        onValueChange = {
                            glassAlpha = it
                            KdfThemeManager.updateGlassTransparency(context, it)
                        },
                        valueRange = 0.35f..0.98f,
                        colors = SliderDefaults.colors(thumbColor = activeTheme.primary, activeTrackColor = activeTheme.primary)
                    )
                }
            }
        }

        // PALETA DE COLORES UNIVERSAL, TIPOGRAFÍA Y BORDES
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Paleta Universal de Colores, Letra y Bordes",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        TextButton(
                            onClick = {
                                KdfThemeManager.customFontColor = null
                                KdfThemeManager.customBorderColor = null
                                KdfThemeManager.customBackgroundColor = null
                                KdfThemeManager.customSurfaceColor = null
                                KdfThemeManager.fontSizeScale = 1.0f
                                KdfThemeManager.borderWidth = 1.0.dp
                                fontSizeScale = 1.0f
                                borderWidth = 1.0f
                                Toast.makeText(context, "Valores de interfaz restablecidos al tema base", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Restablecer", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        "Personaliza el tamaño y color de letra, el grosor y color de bordes y el fondo universal. Se sincroniza al instante en las 7 interfaces.",
                        color = SilverPlata,
                        style = MaterialTheme.typography.labelSmall
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // 1. Tamaño de Letra
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tamaño de Letra Universal:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${(fontSizeScale * 100).toInt()}% (${"%.1f".format(fontSizeScale)}x)", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = fontSizeScale,
                        onValueChange = {
                            fontSizeScale = it
                            KdfThemeManager.fontSizeScale = it
                        },
                        valueRange = 0.8f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // 2. Color de Letra Universal
                    Text("Color de Letra Universal:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fontColorMap.forEach { (name, color) ->
                            val isSel = selectedFontColorName == name && KdfThemeManager.customFontColor == color
                            OutlinedButton(
                                onClick = {
                                    selectedFontColorName = name
                                    KdfThemeManager.customFontColor = color
                                    Toast.makeText(context, "Color de letra universal aplicado: $name", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MetallicGold else Color.Gray),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isSel) SurfaceCardElevated else SurfaceCard)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(name, color = color, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. Tamaño de Bordes Universal
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tamaño de Bordes Universal:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${"%.1f".format(borderWidth)} dp", color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = borderWidth,
                        onValueChange = {
                            borderWidth = it
                            KdfThemeManager.borderWidth = it.dp
                        },
                        valueRange = 0.5f..3.5f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // 4. Color de Bordes y Acento Universal
                    Text("Color de Bordes y Acento Universal:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        borderColorMap.forEach { (name, color) ->
                            val isSel = selectedBorderColorName == name && KdfThemeManager.customBorderColor == color
                            OutlinedButton(
                                onClick = {
                                    selectedBorderColorName = name
                                    KdfThemeManager.customBorderColor = color
                                    Toast.makeText(context, "Color de bordes universal aplicado: $name", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(if (isSel) 2.dp else 1.dp, color),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isSel) SurfaceCardElevated else SurfaceCard)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(name, color = color, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 5. Paleta de Superficie y Fondo Universal
                    Text("Paleta de Fondo y Superficie Universal:", color = TextWhite, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        universalBgMap.forEach { (name, pair) ->
                            val isSel = selectedBgColorName == name && KdfThemeManager.customBackgroundColor == pair.first
                            OutlinedButton(
                                onClick = {
                                    selectedBgColorName = name
                                    KdfThemeManager.customBackgroundColor = pair.first
                                    KdfThemeManager.customSurfaceColor = pair.second
                                    Toast.makeText(context, "Paleta de fondo universal aplicada: $name", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MetallicGold else Color.Gray),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = pair.second)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pair.first).border(1.dp, MetallicGold, CircleShape))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(name, color = TextWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Control de Voz (TTS)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, KdfThemeManager.customBorderColor ?: MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Control de Voz del Orquestador (TTS)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Volumen de Voz:", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                        Text("${(ttsVolume * 100).toInt()}%", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = ttsVolume,
                        onValueChange = {
                            ttsVolume = it
                            KdfCoreLogicEngine.saveTtsConfig(context, volume = it)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tono Vocal (Pitch):", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                        Text("${"%.2f".format(ttsPitch)}x", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = ttsPitch,
                        onValueChange = {
                            ttsPitch = it
                            KdfCoreLogicEngine.saveTtsConfig(context, pitch = it)
                        },
                        valueRange = 0.5f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Velocidad de Lectura:", color = TextWhite, style = MaterialTheme.typography.bodySmall)
                        Text("${"%.2f".format(ttsSpeed)}x", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = ttsSpeed,
                        onValueChange = {
                            ttsSpeed = it
                            KdfCoreLogicEngine.saveTtsConfig(context, speed = it)
                        },
                        valueRange = 0.7f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = MetallicGold, activeTrackColor = MetallicGold)
                    )
                }
            }
        }
    }
}



// -------------------------------------------------------------
// D. OPCIONES DE DESARROLLADOR (CPU Y GPU DINÁMICA)
// -------------------------------------------------------------
@Composable
fun HardwareDeveloperTab() {
    val context = LocalContext.current
    var selectedGraphicsEngine by remember { mutableStateOf(KdfCoreLogicEngine.selectedGraphicsEngine) }
    var npuTensorAcceleration by remember { mutableStateOf(KdfCoreLogicEngine.npuTensorAcceleration) }
    var selectedGovernor by remember { mutableStateOf(KdfCoreLogicEngine.selectedGovernor) }
    val governors = listOf("Ahorro (Power Save)", "Balanceado", "Modo Bestia / Turbo")

    var liveTelemetry by remember { mutableStateOf(KdfCoreLogicEngine.getLiveSystemTelemetry(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            liveTelemetry = KdfCoreLogicEngine.getLiveSystemTelemetry(context)
            delay(3500L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Aceleración por Hardware (Vulkan vs OpenGL)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Aceleración por Hardware Gráfico", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("Motor gráfico para renderizado de la UI y cálculo de tensores:", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Vulkan", "OpenGL ES").forEach { engine ->
                            val isSel = selectedGraphicsEngine == engine
                            OutlinedButton(
                                onClick = {
                                    selectedGraphicsEngine = engine
                                    KdfCoreLogicEngine.saveHardwareConfig(context, graphicsEngine = engine)
                                    Toast.makeText(context, "Motor gráfico cambiado a $engine", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSel) MetallicGold else Color.Gray),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSel) SurfaceCardElevated else SurfaceCard,
                                    contentColor = if (isSel) MetallicGold else TextWhite
                                )
                            ) {
                                Text(engine, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aceleración NPU / Tensor Core", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("Deriva las redes neuronales locales directamente al chip de IA del dispositivo.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = npuTensorAcceleration,
                            onCheckedChange = {
                                npuTensorAcceleration = it
                                KdfCoreLogicEngine.saveHardwareConfig(context, npuEnabled = it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }
                }
            }
        }

        // Asignación de Núcleos (Kernel Governor)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Asignación de Núcleos (Kernel Governor)", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("Control directo sobre los clústeres de CPU (Cortex-X / Little cores):", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(10.dp))

                    governors.forEach { gov ->
                        val isSel = selectedGovernor == gov
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedGovernor = gov
                                    KdfCoreLogicEngine.saveHardwareConfig(context, governor = gov)
                                    Toast.makeText(context, "Perfil Kernel: $gov", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = isSel,
                                onClick = {
                                    selectedGovernor = gov
                                    KdfCoreLogicEngine.saveHardwareConfig(context, governor = gov)
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = MetallicGold)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                gov,
                                color = if (isSel) MetallicGold else TextWhite,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Monitor Térmico en tiempo real
                    Surface(
                        color = DarkObsidian,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DeviceThermostat, contentDescription = null, tint = MetallicGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Térmica CPU: ${"%.1f".format(liveTelemetry.batteryTempCelsius)}°C · RAM: ${liveTelemetry.usedRamMb}/${liveTelemetry.totalRamMb} MB",
                                    color = TextWhite,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text("${liveTelemetry.cpuCores} Núcleos (${liveTelemetry.cpuUsagePercent}%)", color = NeonGreen, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Acciones extras
        item {
            val isFloatingHudOn = KdfCoreLogicEngine.floatingTelemetryHudEnabled
            Button(
                onClick = {
                    val next = !isFloatingHudOn
                    KdfCoreLogicEngine.saveHardwareConfig(context, floatingHud = next)
                    Toast.makeText(
                        context,
                        if (next) "Mini-HUD Flotante (Telemetría PiP) activado" else "Mini-HUD Flotante desactivado",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFloatingHudOn) MetallicGold else SurfaceCardElevated,
                    contentColor = if (isFloatingHudOn) Color.Black else MetallicGold
                ),
                border = BorderStroke(1.dp, MetallicGold)
            ) {
                Icon(Icons.Default.PictureInPicture, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isFloatingHudOn) "Desactivar Mini-HUD Flotante (Activo)" else "Activar Mini-HUD Flotante (Telemetría PiP)",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedButton(
                onClick = {
                    val file = KdfCoreLogicEngine.exportKernelTelemetryReport(context)
                    Toast.makeText(context, "Telemetría exportada a: ${file.name}", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, tint = MetallicGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Exportar Historial y Telemetría (.txt)", color = TextWhite)
            }
        }
    }
}

// -------------------------------------------------------------
// F. AJUSTES Y FUNCIONES DE NOTIFICACIONES + BOTÓN FLOTANTE DE BORDE
// -------------------------------------------------------------
@Composable
fun NotificationsSettingsTab() {
    val context = LocalContext.current
    val history = KdfNotificationHelper.notificationHistory

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Control Maestro de Notificaciones y Botón Flotante Auto-Desvaneciente
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(KdfThemeManager.borderWidth, MetallicGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MetallicGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Centro de Notificaciones y Botón Flotante", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("Administra alertas en barra de estado, canales del sistema y el botón flotante de borde.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))

                    // Toggle 1: Interruptor Maestro de Notificaciones
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificaciones Maestras del Sistema", color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("Habilita el envío de alertas en tiempo real a la barra de estado de Android.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.notificationsEnabled,
                            onCheckedChange = { KdfNotificationHelper.notificationsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }

                    // Toggle 2: Botón Flotante que se desvanece en los bordes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Botón Flotante Auto-Desvaneciente en Bordes", color = MetallicGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("Se acopla a los bordes laterales y se desvanece/oculta tras 2.5s de inactividad.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.floatingEdgeButtonEnabled,
                            onCheckedChange = { KdfNotificationHelper.floatingEdgeButtonEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonGreen)
                        )
                    }

                    // Toggle 3: Alertas de Seguridad, APN, VPN y DNS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alertas de Red, APN, VPN, DNS y USB", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text("Notifica cambios en perfiles APN, nodos VPN, DNS y conexiones físicas.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.securityAlertsEnabled,
                            onCheckedChange = { KdfNotificationHelper.securityAlertsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }

                    // Toggle 4: Alertas de Compilación y Compartir APK
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificaciones de Compilación y APK", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text("Avisa cuando finaliza una compilación o extracción de aplicación APK.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.compilerNotificationsEnabled,
                            onCheckedChange = { KdfNotificationHelper.compilerNotificationsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }

                    // Toggle 5: Alertas de IA y Núcleo Autónomo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificaciones de IA y Núcleo Autónomo", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text("Notifica respuestas multimodales y auto-parches en segundo plano.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.aiNotificationsEnabled,
                            onCheckedChange = { KdfNotificationHelper.aiNotificationsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }

                    // Toggle 6: Sonido y Vibración
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sonido y Vibración Hápica", color = TextWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text("Prioridad alta con aviso sonoro y vibración al recibir alertas.", color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = KdfNotificationHelper.soundAndVibrationEnabled,
                            onCheckedChange = { KdfNotificationHelper.soundAndVibrationEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MetallicGold)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                KdfNotificationHelper.sendNotification(
                                    context = context,
                                    title = "KDF STUDIO · Notificación Activa",
                                    message = "Todos los servicios, red APN/VPN/DNS y motor multimodal operando al 100%.",
                                    category = "Sistema IA"
                                )
                            },
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = MetallicGold, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Probar Notificación", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { KdfNotificationHelper.clearHistory(context) },
                            modifier = Modifier.weight(0.8f),
                            border = BorderStroke(1.dp, MetallicGold)
                        ) {
                            Icon(Icons.Default.ClearAll, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpiar", color = MetallicGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Historial de Notificaciones en Vivo
        item {
            Text(
                "Bandeja de Notificaciones Recientes (${history.size})",
                color = MetallicGold,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall
            )
        }

        items(history) { notif ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(notif.title, color = TextWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(notif.timestamp, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(notif.message, color = SilverPlata, style = MaterialTheme.typography.labelSmall)
                        Text(notif.category, color = MetallicGold, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

