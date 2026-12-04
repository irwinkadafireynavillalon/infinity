package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AlphaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.HYPER_LUX_THEME_PRESETS
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiThemeController
import java.io.File
import java.io.FileOutputStream

@Composable
fun ThemeStudioDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit
) {
  if (!isOpen) return

  val context = LocalContext.current
  var activeTab by remember { mutableIntStateOf(0) }

  // Photo picker for custom background wallpaper
  val backgroundPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        val bgFile = File(context.filesDir, "custom_hyperlux_wallpaper.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(bgFile).use { output ->
            input.copyTo(output)
          }
        }
        UiThemeController.updateCustomBackgroundUri(context, bgFile.absolutePath)
        Toast.makeText(context, "Fondo personalizado aplicado con éxito", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        Toast.makeText(context, "Error al cargar imagen: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 680.dp)
        .border(1.2.dp, AlphaGold.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = Color(0xF50B0D14))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .background(AlphaGold.copy(alpha = 0.2f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Palette, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("ESTUDIO DE TEMAS & DISEÑO", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
              Text("Personalización estética completa", color = CyberCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
          }

          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tabs: 0: Fondo & Temas, 1: Letra & Bordes, 2: Iconos & Flotante
        TabRow(
          selectedTabIndex = activeTab,
          containerColor = DarkSurfaceElevated,
          contentColor = AlphaGold,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              Modifier.tabIndicatorOffset(tabPositions[activeTab]),
              color = AlphaGold,
              height = 2.dp
            )
          }
        ) {
          Tab(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            text = { Text("Tema & Fondo", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
          )
          Tab(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            text = { Text("Letra & Bordes", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
          )
          Tab(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            text = { Text("Iconos & Botón", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          when (activeTab) {
            0 -> {
              // 1. SELECCIÓN DE IMAGEN DE FONDO
              Text("1. SELECCIÓN DE IMAGEN DE FONDO", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    backgroundPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Elegir de Galería", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                  onClick = {
                    UiThemeController.updateCustomBackgroundUri(context, null)
                    Toast.makeText(context, "Fondo original restaurado", Toast.LENGTH_SHORT).show()
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
                ) {
                  Text("Fondo Original", color = TextSecondary, fontSize = 10.sp)
                }
              }

              // Background clarity slider
              val bgClarityPercent = (UiThemeController.backgroundClarity * 100).toInt()
              Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Claridad / Brillo de Imagen de Fondo:", color = TextSecondary, fontSize = 10.sp)
                  Text("$bgClarityPercent%", color = AlphaGold, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Slider(
                  value = UiThemeController.backgroundClarity,
                  onValueChange = { UiThemeController.updateBackgroundClarity(context, it) },
                  valueRange = 0.20f..1.0f,
                  colors = SliderDefaults.colors(thumbColor = AlphaGold, activeTrackColor = AlphaGold)
                )
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              // 2. SELECCIÓN DE TEMA & PALETA DE COLORES
              Text("2. SELECCIÓN DE TEMA & PALETA", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HYPER_LUX_THEME_PRESETS.forEach { preset ->
                  val isSelected = UiThemeController.selectedPresetId == preset.id
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSelected) AlphaGold.copy(alpha = 0.2f) else DarkSurfaceElevated)
                      .border(if (isSelected) 1.2.dp else 0.6.dp, if (isSelected) AlphaGold else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.selectPreset(context, preset.id) }
                      .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(modifier = Modifier.size(16.dp).background(preset.primaryAccent, CircleShape))
                      Spacer(modifier = Modifier.width(4.dp))
                      Box(modifier = Modifier.size(16.dp).background(preset.secondaryAccent, CircleShape))
                      Spacer(modifier = Modifier.width(8.dp))
                      Column {
                        Text(preset.name, color = if (isSelected) AlphaGold else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(preset.subtitle, color = TextSecondary, fontSize = 9.sp)
                      }
                    }
                    if (isSelected) {
                      Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
                    }
                  }
                }
              }

              // Transparencia de tarjetas
              val cardTransPercent = ((1f - UiThemeController.cardGlassOpacity) * 100).toInt()
              Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Transparencia Cristal de Tarjetas:", color = TextSecondary, fontSize = 10.sp)
                  Text("$cardTransPercent%", color = CyberCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Slider(
                  value = UiThemeController.cardGlassOpacity,
                  onValueChange = { UiThemeController.updateCardGlassOpacity(context, it) },
                  valueRange = 0.05f..0.85f,
                  colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
                )
              }
            }

            1 -> {
              // 3. SELECCIÓN DE LETRA, TAMAÑO Y COLOR
              Text("3. SELECCIÓN DE TIPOGRAFÍA (LETRA)", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              val fontFamilies = listOf(
                "DEFAULT" to "Estándar M3",
                "MONOSPACE" to "Mono Código",
                "SERIF" to "Elegante Serif",
                "SANS_SERIF" to "Limpia Sans"
              )

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fontFamilies.forEach { (type, label) ->
                  val isSel = UiThemeController.fontFamilyType == type
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) AlphaGold.copy(alpha = 0.25f) else DarkSurfaceElevated)
                      .border(0.8.dp, if (isSel) AlphaGold else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.updateFontFamilyType(context, type) }
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(label, color = if (isSel) AlphaGold else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              // Font size scale
              Column {
                val scalePercent = (UiThemeController.uiScaleMultiplier * 100).toInt()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Tamaño de Letra & Escala UI:", color = TextSecondary, fontSize = 10.sp)
                  Text("$scalePercent%", color = AlphaGold, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Slider(
                  value = UiThemeController.uiScaleMultiplier,
                  onValueChange = { UiThemeController.updateUiScaleMultiplier(context, it) },
                  valueRange = 0.85f..1.20f,
                  colors = SliderDefaults.colors(thumbColor = AlphaGold, activeTrackColor = AlphaGold)
                )
              }

              // Text color selection
              Text("Color de Texto Principal:", color = TextSecondary, fontSize = 10.sp)
              val textColors = listOf(
                "WHITE" to "Blanco Puro",
                "GOLD" to "Dorado Imperial",
                "CYAN" to "Cian Ártico",
                "WARM" to "Champagne Cálido"
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                textColors.forEach { (preset, label) ->
                  val isSel = UiThemeController.textColorPreset == preset
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) AlphaGold.copy(alpha = 0.25f) else DarkSurfaceElevated)
                      .border(0.8.dp, if (isSel) AlphaGold else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.updateTextColorPreset(context, preset) }
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(label, color = if (isSel) AlphaGold else TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              // 4. SELECCIÓN DE COLOR Y TAMAÑO DE BORDES
              Text("4. SELECCIÓN DE COLOR & TAMAÑO DE BORDES", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Grosor de Bordes:", color = TextSecondary, fontSize = 10.sp)
                  Text("${String.format("%.1f", UiThemeController.borderWidthDp)} dp", color = CyberCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Slider(
                  value = UiThemeController.borderWidthDp,
                  onValueChange = { UiThemeController.updateBorderWidthDp(context, it) },
                  valueRange = 0.5f..3.0f,
                  colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
                )
              }

              val borderColors = listOf(
                "GOLD" to "Dorado 24K",
                "CYAN" to "Cian Neón",
                "EMERALD" to "Esmeralda",
                "SILVER" to "Platino Plata"
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                borderColors.forEach { (preset, label) ->
                  val isSel = UiThemeController.borderColorPreset == preset
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) CyberCyan.copy(alpha = 0.25f) else DarkSurfaceElevated)
                      .border(0.8.dp, if (isSel) CyberCyan else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.updateBorderColorPreset(context, preset) }
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(label, color = if (isSel) CyberCyan else TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }

            2 -> {
              // 5. SELECCIÓN DE IMAGEN DEL ICONO DE LA APLICACIÓN
              Text("5. IMAGEN DEL ICONO DE LA APLICACIÓN", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              val iconStyles = listOf(
                "GOLD_ROYAL" to "Oro Real A&Ω",
                "PLATINUM_DIAMOND" to "Diamante Platino",
                "SHIELD_GUARDIAN" to "Escudo Guardián",
                "CYBER_NEON" to "Cyber Matriz Neón"
              )

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                iconStyles.forEach { (style, name) ->
                  val isSel = UiThemeController.appIconStyle == style
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) AlphaGold.copy(alpha = 0.22f) else DarkSurfaceElevated)
                      .border(0.8.dp, if (isSel) AlphaGold else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.updateAppIconStyle(context, style) }
                      .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Shield, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(name, color = if (isSel) AlphaGold else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (isSel) Icon(Icons.Default.Check, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(16.dp))
                  }
                }
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              // 6. BOTÓN FLOTANTE Y SU ICONO
              Text("6. BOTÓN FLOTANTE & CHATBOT", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Activar Botón Flotante en Pantalla:", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Switch(
                  checked = UiThemeController.isFloatingButtonEnabled,
                  onCheckedChange = { UiThemeController.updateFloatingButtonEnabled(context, it) },
                  colors = SwitchDefaults.colors(checkedThumbColor = AlphaGold)
                )
              }

              Text("Icono del Botón Flotante:", color = TextSecondary, fontSize = 10.sp)

              val floatIcons = listOf(
                "ROBOT" to "Robot",
                "SPARK" to "Chispa",
                "BRAIN" to "Cerebro"
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                floatIcons.forEach { (type, label) ->
                  val isSel = UiThemeController.floatingButtonIconType == type
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) AlphaGold.copy(alpha = 0.25f) else DarkSurfaceElevated)
                      .border(0.8.dp, if (isSel) AlphaGold else DarkSurfaceBorder, RoundedCornerShape(8.dp))
                      .clickable { UiThemeController.updateFloatingButtonIconType(context, type) }
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(label, color = if (isSel) AlphaGold else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              // Más ajustes
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Halo Dorado Alrededor del Escudo:", color = TextSecondary, fontSize = 10.sp)
                Switch(
                  checked = UiThemeController.showGoldenAuraOverlay,
                  onCheckedChange = { UiThemeController.updateShowGoldenAura(context, it) },
                  colors = SwitchDefaults.colors(checkedThumbColor = AlphaGold)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
        ) {
          Text("Guardar y Aplicar Cambios", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      }
    }
  }
}
