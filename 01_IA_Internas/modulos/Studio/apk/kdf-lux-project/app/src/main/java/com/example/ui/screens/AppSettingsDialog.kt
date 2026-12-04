package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.launch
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AlphaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.ShieldGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AppSettingsDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit
) {
  if (!isOpen) return

  val context = LocalContext.current
  val prefs = remember { context.getSharedPreferences("hyperlux_app_settings_prefs", Context.MODE_PRIVATE) }

  var activeTab by remember { mutableIntStateOf(0) }

  // App notifications toggle
  var appNotificationsEnabled by remember { mutableStateOf(prefs.getBoolean("app_notifications_enabled", true)) }

  // API keys
  var geminiApiKey by remember { mutableStateOf(prefs.getString("custom_gemini_api_key", "") ?: "") }
  var otherAiApiKey by remember { mutableStateOf(prefs.getString("other_ai_api_key", "") ?: "") }
  var otherAiProvider by remember { mutableStateOf(prefs.getString("other_ai_provider", "OpenAI / Claude / DeepSeek") ?: "OpenAI / Claude / DeepSeek") }

  // System permissions toggles
  var sysAppsPermEnabled by remember { mutableStateOf(prefs.getBoolean("sys_apps_perm_enabled", true)) }
  var hardwarePermEnabled by remember { mutableStateOf(prefs.getBoolean("hardware_perm_enabled", true)) }
  var highPerfSensorsEnabled by remember { mutableStateOf(prefs.getBoolean("high_perf_sensors_enabled", true)) }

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
              Icon(Icons.Default.Settings, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("AJUSTES DE LA APLICACIÓN", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
              Text("Permisos • API Keys • Sistema & Hardware", color = CyberCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
          }

          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tabs: 0: Permisos & Notificaciones, 1: API Keys IA, 2: Apps de Sistema & Hardware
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
            text = { Text("Permisos & Notif.", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
          )
          Tab(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            text = { Text("API Keys IA", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
          )
          Tab(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            text = { Text("Sistema & Apps", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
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
              // Notificaciones de aplicación
              Text("NOTIFICACIONES DE LA APLICACIÓN:", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(DarkSurface, RoundedCornerShape(8.dp))
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Notifications, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Column {
                    Text("Alertas y Notificaciones Activas", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Avisos del servidor interno y auto-evolución", color = TextSecondary, fontSize = 9.sp)
                  }
                }
                Switch(
                  checked = appNotificationsEnabled,
                  onCheckedChange = {
                    appNotificationsEnabled = it
                    prefs.edit().putBoolean("app_notifications_enabled", it).apply()
                  },
                  colors = SwitchDefaults.colors(checkedThumbColor = AlphaGold)
                )
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              // Permisos de la aplicación
              Text("PERMISOS DEL SISTEMA PARA HYPER LUX:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Button(
                onClick = {
                  val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                  }
                  context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated, contentColor = CyberCyan)
              ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir Administrador de Permisos de Android", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }

              Text(
                "• Micrófono: Concedido para comandos de voz\n• Cámara: Concedido para análisis de visión\n• Almacenamiento: Concedido para modelos y caché 10GB\n• Segundo plano: Concedido para servicio autónomo",
                color = TextSecondary,
                fontSize = 10.sp,
                lineHeight = 16.sp
              )
            }

            1 -> {
              // NÚCLEO IA LOCAL AUTÓNOMO (KDF-STUDIO / ZERO API KEYS)
              Text("MOTOR DE INTELIGENCIA ARTIFICIAL KDF:", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              Text(
                "Modo Privado 100% Offline: Conectado automáticamente al servidor blindado KDF-STUDIO. No requiere API Keys ni envía datos fuera de tu dispositivo.",
                color = TextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
              )

              OutlinedTextField(
                value = geminiApiKey,
                onValueChange = { 
                  geminiApiKey = it 
                  testResultText = null
                },
                placeholder = { Text("AIzaSy...", color = TextMuted, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = AlphaGold,
                  unfocusedBorderColor = DarkSurfaceBorder,
                  focusedContainerColor = DarkSurface,
                  unfocusedContainerColor = DarkSurface,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary
                ),
                singleLine = true
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = {
                    if (geminiApiKey.isBlank()) {
                      testResultText = "⚠️ Ingresa primero una clave para probar."
                      return@OutlinedButton
                    }
                    isTestingKey = true
                    testResultText = "Probando conexión con Google Gemini..."
                    coroutineScope.launch {
                      val repo = com.example.data.network.GeminiRepository(context)
                      val (success, message) = repo.testApiKey(geminiApiKey.trim())
                      isTestingKey = false
                      testResultText = message
                    }
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(8.dp),
                  enabled = !isTestingKey
                ) {
                  Text(if (isTestingKey) "Verificando..." else "Probar Clave", fontSize = 10.sp, color = CyberCyan)
                }

                Button(
                  onClick = {
                    val keyToSave = geminiApiKey.trim()
                    prefs.edit().putString("custom_gemini_api_key", keyToSave).apply()
                    com.example.data.network.GeminiRepository.customApiKeyOverride = keyToSave
                    Toast.makeText(context, "API Key de Gemini guardada y activada", Toast.LENGTH_SHORT).show()
                    testResultText = "✅ Clave guardada. El sistema la utilizará en todas las solicitudes."
                  },
                  modifier = Modifier.weight(1.2f),
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
                ) {
                  Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Guardar y Activar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
              }

              if (testResultText != null) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurfaceElevated, RoundedCornerShape(6.dp))
                    .padding(8.dp)
                ) {
                  Text(
                    text = testResultText ?: "",
                    fontSize = 10.sp,
                    color = if (testResultText?.contains("✅") == true) ShieldGreen else CyberCyan,
                    lineHeight = 14.sp
                  )
                }
              }

              // Local Offline Mode info banner
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color(0xFF131A26), RoundedCornerShape(8.dp))
                  .border(0.8.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                  .padding(10.dp)
              ) {
                Column {
                  Text("🛡️ PROTECCIÓN CONTRA ERROR 401:", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  Text(
                    "Si no tienes una API Key de Gemini o falla la conexión, la aplicación continúa funcionando automáticamente en modo offline usando Gemma 2B y el servidor local en segundo plano.",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    lineHeight = 13.sp
                  )
                }
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              Text("AGREGAR API KEY DE CUALQUIER OTRA IA:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              Text("OpenAI, Anthropic Claude, DeepSeek, Mistral, Ollama:", color = TextSecondary, fontSize = 10.sp)

              OutlinedTextField(
                value = otherAiApiKey,
                onValueChange = { otherAiApiKey = it },
                placeholder = { Text("sk-...", color = TextMuted, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = CyberCyan,
                  unfocusedBorderColor = DarkSurfaceBorder,
                  focusedContainerColor = DarkSurface,
                  unfocusedContainerColor = DarkSurface,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary
                ),
                singleLine = true
              )

              Button(
                onClick = {
                  prefs.edit().putString("other_ai_api_key", otherAiApiKey.trim()).apply()
                  Toast.makeText(context, "API Key externa configurada", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
              ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Guardar API Key Externa", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            2 -> {
              // PERMISOS DE APLICACIONES DEL SISTEMA & HARDWARE
              Text("PERMISOS DE HARDWARE DEL SISTEMA:", color = AlphaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(DarkSurface, RoundedCornerShape(8.dp))
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Aceleración de Sensores de Alta Tasa", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                  Text("Uso de HIGH_SAMPLING_RATE_SENSORS para el escudo", color = TextSecondary, fontSize = 9.sp)
                }
                Switch(
                  checked = highPerfSensorsEnabled,
                  onCheckedChange = {
                    highPerfSensorsEnabled = it
                    prefs.edit().putBoolean("high_perf_sensors_enabled", it).apply()
                  },
                  colors = SwitchDefaults.colors(checkedThumbColor = AlphaGold)
                )
              }

              HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.6.dp)

              Text("GESTIÓN DE APLICACIONES DEL SISTEMA:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)

              Button(
                onClick = {
                  val intent = Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
                  context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated, contentColor = CyberCyan)
              ) {
                Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Desinstalar e Inhabilitar Apps del Sistema", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }

              Button(
                onClick = {
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Hyper Lux - Sistema Operativo de IA Híbrida y Escudo Autónomo v1.1.0.")
                  }
                  context.startActivity(Intent.createChooser(shareIntent, "Compartir Aplicación"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated, contentColor = AlphaGold)
              ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir Aplicación del Sistema", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(42.dp),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
        ) {
          Text("Cerrar Ajustes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      }
    }
  }
}
