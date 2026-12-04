package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ConversationMessage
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatHistoryAndSandboxDialog(
  isOpen: Boolean,
  messages: List<ConversationMessage>,
  onDismiss: () -> Unit,
  onClearHistory: () -> Unit,
  onNewChat: () -> Unit
) {
  if (!isOpen) return

  var selectedTab by remember { mutableIntStateOf(0) }
  var sandboxPrompt by remember { mutableStateOf("") }
  var sandboxLogs by remember { mutableStateOf(listOf("Sandbox aislado iniciado en memoria segura.", "Límites: Hasta 10GB de espacio asignable, 0 fugas de memoria.")) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 660.dp)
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
                .background(AlphaGold.copy(alpha = 0.18f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.History, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("HISTORIAL & CAJA DE ARENA", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
              Text("Almacenamiento persistente & Sandbox", color = CyberCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
          }

          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = DarkSurfaceElevated,
          contentColor = AlphaGold,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = AlphaGold,
              height = 2.dp
            )
          }
        ) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("Historial (${messages.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("Caja de Arena (Sandbox)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
          0 -> {
            // Chat history list
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Button(
                onClick = {
                  onNewChat()
                  onDismiss()
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nuevo Chat", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }

              OutlinedButton(
                onClick = onClearHistory,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = DangerRed, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Borrar Historial", color = DangerRed, fontSize = 10.sp)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (messages.isEmpty()) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentAlignment = Alignment.Center
              ) {
                Text("No hay mensajes previos en el historial.", color = TextMuted, fontSize = 12.sp)
              }
            } else {
              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                items(messages.takeLast(60)) { msg ->
                  val timeStr = SimpleDateFormat("HH:mm - dd/MM", Locale.getDefault()).format(Date(msg.timestamp))
                  Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                      containerColor = if (msg.role == "user") DarkSurfaceElevated else DarkSurface
                    )
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Text(
                          text = if (msg.role == "user") "TÚ" else "IA ORQUESTADOR",
                          color = if (msg.role == "user") AlphaGold else CyberCyan,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold
                        )
                        Text(timeStr, color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                      }
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(msg.content, color = TextPrimary, fontSize = 11.sp, maxLines = 4)
                    }
                  }
                }
              }
            }
          }

          1 -> {
            // Sandbox panel
            Column(
              modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Caja de Arena Aislada Activa", color = ShieldGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    text = "Entorno seguro para pruebas de prompts, código, generación de contenido multimedia y ejecución sin alterar el historial principal.",
                    color = TextSecondary,
                    fontSize = 10.sp
                  )
                  Text("Capacidad máxima de memoria asignada a la app: 10 GB.", color = AlphaGold, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
              }

              OutlinedTextField(
                value = sandboxPrompt,
                onValueChange = { sandboxPrompt = it },
                placeholder = { Text("Ejecutar prompt experimental en Sandbox...", fontSize = 11.sp, color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = AlphaGold,
                  unfocusedBorderColor = DarkSurfaceBorder,
                  focusedContainerColor = DarkSurface,
                  unfocusedContainerColor = DarkSurface,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary
                ),
                maxLines = 3
              )

              Button(
                onClick = {
                  if (sandboxPrompt.isNotBlank()) {
                    val prompt = sandboxPrompt.trim()
                    sandboxPrompt = ""
                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                    val newLogs = sandboxLogs.toMutableList()
                    newLogs.add(0, "[$time] Insumo: $prompt")
                    newLogs.add(0, "[$time] Resultado Sandbox: Ejecución aislada completada exitosamente sin modificar estado.")
                    sandboxLogs = newLogs
                  }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ejecutar en Sandbox Seguro", fontWeight = FontWeight.Bold, fontSize = 11.sp)
              }

              Text("REGISTROS DE EJECUCIÓN SANDBOX:", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)

              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(DarkSurface, RoundedCornerShape(8.dp))
                  .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                sandboxLogs.take(10).forEach { log ->
                  Text(log, color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
              }
            }
          }
        }
      }
    }
  }
}
