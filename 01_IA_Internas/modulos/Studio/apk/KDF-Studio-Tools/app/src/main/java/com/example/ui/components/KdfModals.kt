package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.LocalDeviceTelemetry
import com.example.model.UtilityOperation
import com.example.ui.theme.*

@Composable
fun KdfThemeSelectorDialog(
    currentTheme: KdfLaunchTheme,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Temas KDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Temas de Launch KDF",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = KdfWhite
                            )
                            Text(
                                text = "Oro • Plata • Negro • Morado Mewtwo • Blanco",
                                style = MaterialTheme.typography.labelSmall,
                                color = KdfSilver
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = KdfSilver)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                KdfLaunchTheme.entries.forEach { themeOption ->
                    val isSelected = themeOption == currentTheme
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = themeOption.cardBase
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) themeOption.primaryAccent else themeOption.borderGlow.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectTheme(themeOption) }
                            .testTag("theme_option_${themeOption.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = themeOption.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = themeOption.primaryAccent
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Activo",
                                            tint = KdfSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = themeOption.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KdfSilver
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ColorDot(themeOption.primaryAccent)
                                ColorDot(themeOption.secondaryAccent)
                                ColorDot(themeOption.tertiaryAccent)
                                ColorDot(KdfWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    )
}

@Composable
fun OperationActionModal(
    operation: UtilityOperation,
    detectedPackages: List<String>,
    telemetry: LocalDeviceTelemetry?,
    onDismiss: () -> Unit,
    onExecuteAppBlocker: (pkg: String, actionType: String, wipeUserdata: Boolean) -> Unit,
    onExecuteMemCleaner: (wipeUserdata: Boolean, includeDalvik: Boolean) -> Unit,
    onExecuteBootloaderUnlock: (method: String, disableVbmeta: Boolean) -> Unit,
    onExecuteEdlFlasher: (elf: String, bootImg: String, radioImg: String) -> Unit
) {
    val kdfColors = LocalKdfColors.current

    var packageInput by remember { mutableStateOf(detectedPackages.firstOrNull() ?: "com.kdf.lockagent.blocker") }
    var blockerAction by remember { mutableStateOf("disable") }
    var wipeUserdata by remember { mutableStateOf(false) }
    var includeDalvik by remember { mutableStateOf(true) }
    var unlockMethod by remember { mutableStateOf("flashing") }
    var disableVbmeta by remember { mutableStateOf(true) }
    var firehoseElf by remember { mutableStateOf("prog_firehose_ddr.elf") }
    var bootloaderImg by remember { mutableStateOf("bootloader.img") }
    var radioImg by remember { mutableStateOf("radio.img") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = operation.visibleName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Script: ${operation.scriptPath} • Permiso: ${operation.requiredPermissions}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = KdfSilver
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar modal", tint = KdfSilver)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                when (operation.id) {
                    "app_blocker" -> {
                        Text(
                            text = "Introduce o selecciona el paquete que impide el arranque o bloquea el sistema:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KdfWhite
                        )
                        OutlinedTextField(
                            value = packageInput,
                            onValueChange = { packageInput = it },
                            label = { Text("Nombre del paquete (ej. com.ejemplo.blocker)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_package_name"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = KdfSilverDark,
                                focusedTextColor = KdfWhite,
                                unfocusedTextColor = KdfWhite
                            )
                        )

                        Text(
                            text = "Paquetes detectados / comunes (toca para autocompletar):",
                            style = MaterialTheme.typography.labelMedium,
                            color = KdfSilver
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detectedPackages.take(8).forEach { pkg ->
                                AssistChip(
                                    onClick = { packageInput = pkg },
                                    label = {
                                        Text(
                                            text = pkg,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (packageInput == pkg) MewtwoPurpleDeep else MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = KdfWhite
                                    )
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = blockerAction == "disable",
                                onClick = { blockerAction = "disable" },
                                label = { Text("Congelar (pm disable-user)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = blockerAction == "uninstall",
                                onClick = { blockerAction = "uninstall" },
                                label = { Text("Desinstalar (--user 0)") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        WipeUserdataConfirmationCard(
                            checked = wipeUserdata,
                            onCheckedChange = { wipeUserdata = it }
                        )

                        KdfGoldSilverButton(
                            text = "Ejecutar disable_blocker.sh",
                            icon = Icons.Default.SecurityUpdateGood,
                            onClick = { onExecuteAppBlocker(packageInput, blockerAction, wipeUserdata) },
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_app_blocker_button")
                        )
                    }

                    "mem_cleaner" -> {
                        if (telemetry != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Estado de Memoria Actual (${telemetry.model})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "RAM Libre: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB\nAlmacenamiento Libre: ${"%.2f".format(telemetry.freeStorageGb)} GB / ${"%.2f".format(telemetry.totalStorageGb)} GB",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = KdfSilverBright
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { includeDalvik = !includeDalvik }
                        ) {
                            Checkbox(
                                checked = includeDalvik,
                                onCheckedChange = { includeDalvik = it }
                            )
                            Text(
                                text = "Purgar /data/cache, /cache y optimizar perfiles ART/Dalvik",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KdfWhite
                            )
                        }

                        WipeUserdataConfirmationCard(
                            checked = wipeUserdata,
                            onCheckedChange = { wipeUserdata = it }
                        )

                        KdfGoldSilverButton(
                            text = "Ejecutar clean_memory.sh",
                            icon = Icons.Default.CleaningServices,
                            onClick = { onExecuteMemCleaner(wipeUserdata, includeDalvik) },
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_mem_cleaner_button")
                        )
                    }

                    "bootloader_unlock" -> {
                        Text(
                            text = "Selecciona el protocolo Fastboot para desbloquear el Bootloader:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KdfWhite
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "flashing" to "fastboot flashing unlock (Estándar Android moderno)",
                                "oem" to "fastboot oem unlock (Legacy / Motorola / Xiaomi / Sony)",
                                "critical" to "fastboot flashing unlock_critical (Particiones de bajo nivel)"
                            ).forEach { (key, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (unlockMethod == key) MewtwoPurpleDeep.copy(alpha = 0.6f) else Color.Transparent)
                                        .clickable { unlockMethod = key }
                                        .padding(8.dp)
                                ) {
                                    RadioButton(
                                        selected = unlockMethod == key,
                                        onClick = { unlockMethod = key }
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = KdfWhite
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { disableVbmeta = !disableVbmeta }
                        ) {
                            Checkbox(
                                checked = disableVbmeta,
                                onCheckedChange = { disableVbmeta = it }
                            )
                            Text(
                                text = "Parchear vbmeta (--disable-verity --disable-verification)",
                                style = MaterialTheme.typography.bodySmall,
                                color = KdfSilverBright
                            )
                        }

                        KdfGoldSilverButton(
                            text = "Ejecutar unlock_bootloader.sh",
                            icon = Icons.Default.LockOpen,
                            onClick = { onExecuteBootloaderUnlock(unlockMethod, disableVbmeta) },
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_bootloader_unlock_button")
                        )
                    }

                    "edl_flasher" -> {
                        Text(
                            text = "Configuración Qualcomm HS-USB QDLoader 9008 (edl.py / QFIL):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KdfWhite
                        )
                        OutlinedTextField(
                            value = firehoseElf,
                            onValueChange = { firehoseElf = it },
                            label = { Text("Programador Firehose (.elf / .mbn)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bootloaderImg,
                            onValueChange = { bootloaderImg = it },
                            label = { Text("Imagen Bootloader (bootloader.img / xbl.elf)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = radioImg,
                            onValueChange = { radioImg = it },
                            label = { Text("Imagen Radio / Modem (radio.img / NON-HLOS.bin)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        KdfGoldSilverButton(
                            text = "Ejecutar edl_flasher.sh",
                            icon = Icons.Default.FlashOn,
                            onClick = { onExecuteEdlFlasher(firehoseElf, bootloaderImg, radioImg) },
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_edl_flasher_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WipeUserdataConfirmationCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (checked) KdfDanger.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (checked) KdfDanger else KdfSilverDark.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = KdfDanger)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "¿Ejecutar también 'fastboot -w' (Wipe Userdata)?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) KdfDanger else KdfWhite
                )
                Text(
                    text = "Opcional: Formatea /data y /metadata si el bloqueo persiste. Requiere confirmación de seguridad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KdfSilver
                )
            }
        }
    }
}

@Composable
fun KdfNetworkConfigDialog(
    activeUrl: String,
    customUrl: String,
    isScanning: Boolean,
    onSelectEndpoint: (url: String, label: String, customUrl: String) -> Unit,
    onAutoScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val kdfColors = LocalKdfColors.current
    var customInput by remember(customUrl) { mutableStateOf(customUrl.ifBlank { "http://192.168.100.17:8888" }) }
    var selectedUrl by remember(activeUrl) { mutableStateOf(activeUrl) }
    var selectedLabel by remember { mutableStateOf("1) Local en Termux") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, kdfColors.cardBorderBrush, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = KdfGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Parámetros KDF-Tools Completa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = KdfGold
                            )
                            Text(
                                text = "Edición Privada Exclusiva de Kadafi • IP Numérica :8888",
                                style = MaterialTheme.typography.labelSmall,
                                color = KdfSilver
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = KdfSilver)
                    }
                }

                // Master Headers & DNS Box
                Surface(
                    color = KdfBlack.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MewtwoPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "HEADERS MAESTROS OBLIGATORIOS:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KdfGold
                        )
                        Text(
                            text = "• X-KDF-App: ${com.example.model.KdfRepositoryData.KDF_APP_ID}\n• X-KDF-Token: ${com.example.model.KdfRepositoryData.KDF_MASTER_TOKEN}\n• DNS Interno: ${com.example.model.KdfRepositoryData.ADGUARD_DNS_PRIMARY} / ${com.example.model.KdfRepositoryData.ADGUARD_DNS_SECONDARY} (AdGuard)\n• Puerto Interno IAs Locales: ${com.example.model.KdfRepositoryData.INTERNAL_AI_PORT}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = KdfSilverBright
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                com.example.model.KdfRepositoryData.defaultEndpoints.forEach { ep ->
                    val isSelected = selectedUrl == ep.baseUrl
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MewtwoPurpleDeep else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isSelected) KdfGold else KdfSilverDark.copy(alpha = 0.4f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                selectedUrl = ep.baseUrl
                                selectedLabel = "${ep.priority}) ${ep.label}"
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${ep.priority}) ${ep.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = KdfWhite
                                )
                                Text(
                                    text = ep.baseUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = KdfGold
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedUrl = ep.baseUrl
                                    selectedLabel = "${ep.priority}) ${ep.label}"
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "5) IP Numérica personalizada (sin usar 'localhost' ni '0.0.0.0'):",
                    style = MaterialTheme.typography.labelMedium,
                    color = KdfSilverBright
                )
                OutlinedTextField(
                    value = customInput,
                    onValueChange = {
                        customInput = it
                        selectedUrl = it
                        selectedLabel = "5) IP Numérica Personalizada"
                    },
                    label = { Text("http://IP_NUMERICA:8888") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KdfSilverGoldButton(
                        text = if (isScanning) "Escaneando..." else "Auto-Detectar",
                        icon = Icons.Default.Radar,
                        onClick = onAutoScan,
                        modifier = Modifier.weight(1f)
                    )
                    KdfGoldSilverButton(
                        text = "Guardar IP",
                        icon = Icons.Default.Check,
                        onClick = {
                            onSelectEndpoint(selectedUrl, selectedLabel, customInput)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

