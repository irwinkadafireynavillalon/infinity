package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.TtsManager
import com.example.ui.theme.AlphaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.ShieldGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiThemeController
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrchestratorScreen(
  selectedLanguage: String,
  generatedImage: Bitmap?,
  isGeneratingImage: Boolean,
  imageError: String?,
  orchestratorResult: String?,
  isOrchestrating: Boolean,
  orchestratorLogs: List<String>,
  ttsManager: TtsManager,
  onGenerateImage: (prompt: String, aspectRatio: String) -> Unit,
  onClearGeneratedImage: () -> Unit,
  onRunOrchestration: (masterGoal: String) -> Unit,
  onClearOrchestratorLogs: () -> Unit,
  onSendImageToChat: (Bitmap, String) -> Unit
) {
  val context = LocalContext.current
  var imagePrompt by remember { mutableStateOf("") }
  var selectedAspectRatio by remember { mutableStateOf("1:1") }
  var masterGoalInput by remember { mutableStateOf("") }

  val aspectRatios = listOf("1:1", "16:9", "9:16", "4:3")

  val sampleImagePrompts = listOf(
    "Ciudad cyberpunk dorada con rascacielos holográficos Hyper Lux",
    "Retrato fotorrealista de un gato astronauta en el espacio",
    "Paisaje místico japonés con cerezos en flor al atardecer",
    "Emblema heráldico futurista 3D con escudo dorado y neón cian"
  )

  val sampleWorkflows = listOf(
    "Plan de aprendizaje acelerado de $selectedLanguage con recursos visuales y reglas de seguridad",
    "Auditoría integral del sistema: escaneo de riesgos, limpieza de datos y optimización",
    "Generar historia interactiva bilingüe con vocabulario clave y traducción fonética"
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepBackground)
      .padding(horizontal = 12.dp)
      .imePadding(),
    contentPadding = PaddingValues(vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Header Banner del Orquestador
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AlphaGold.copy(alpha = 0.8f)))
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(AlphaGold.copy(alpha = 0.2f))
                  .border(1.2.dp, AlphaGold, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Hub,
                  contentDescription = "IA Orquestador",
                  tint = AlphaGold,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "IA ORQUESTADOR SUPREMO",
                  color = TextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 0.5.sp
                )
                Text(
                  text = "Coordinación Multi-Agente & Servicios Gemini",
                  color = CyberCyan,
                  fontSize = 10.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
            }

            Box(
              modifier = Modifier
                .background(ShieldGreen.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                .border(0.8.dp, ShieldGreen, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
              Text(
                text = "EN LÍNEA",
                color = ShieldGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // 5 Agentes en red
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            AgentStatusPill("🧠 Gemini 3.1 Pro", "Razonador")
            AgentStatusPill("🎨 Gemini 2.5 Flash Image", "Creador Visual")
            AgentStatusPill("🌐 Gemini 3.5 Flash", "Políglota")
            AgentStatusPill("🛡️ Protocolo Alpha", "Escudo")
            AgentStatusPill("⚡ CPU / GPU Dinámico", "Hardware")
            AgentStatusPill("⚙️ Auto-Evolución", "Reparación")
          }
        }
      }
    }

    // 2. SECCIÓN: GENERADOR DE FOTOS E IMÁGENES GEMINI
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("gemini_image_studio_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCyan.copy(alpha = 0.7f)))
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "CREACIÓN DE FOTOS & IMÁGENES",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
              )
            }

            Box(
              modifier = Modifier
                .background(CyberCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .border(0.6.dp, CyberCyan, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "gemini-2.5-flash-image",
                color = CyberCyan,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Genera arte, fotos realistas e ilustraciones conceptuales describiendo lo que imaginas con Gemini:",
            color = TextSecondary,
            fontSize = 11.sp
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Prompt TextField
          OutlinedTextField(
            value = imagePrompt,
            onValueChange = { imagePrompt = it },
            placeholder = { Text("Ej: Retrato cyberpunk con neón dorado y cian...", fontSize = 12.sp, color = TextMuted) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("image_prompt_input"),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = AlphaGold,
              unfocusedBorderColor = DarkSurfaceBorder,
              focusedContainerColor = DarkSurfaceElevated,
              unfocusedContainerColor = DarkSurfaceElevated,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary
            ),
            maxLines = 3
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Sugerencias rápidas
          Text(text = "Ideas rápidas:", color = TextMuted, fontSize = 10.sp)
          Spacer(modifier = Modifier.height(4.dp))
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            sampleImagePrompts.forEach { prompt ->
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(DarkSurfaceElevated)
                  .border(0.6.dp, AlphaGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                  .clickable { imagePrompt = prompt }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = prompt.take(28) + "...",
                  color = AlphaGold,
                  fontSize = 9.sp,
                  maxLines = 1
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Aspect Ratio Selector
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(text = "Formato:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              aspectRatios.forEach { ratio ->
                val selected = selectedAspectRatio == ratio
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) CyberCyan.copy(alpha = 0.25f) else DarkSurfaceElevated)
                    .border(
                      width = if (selected) 1.dp else 0.6.dp,
                      color = if (selected) CyberCyan else DarkSurfaceBorder,
                      shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { selectedAspectRatio = ratio }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = ratio,
                    color = if (selected) CyberCyan else TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Botón de generación
          Button(
            onClick = {
              if (imagePrompt.isNotBlank() && !isGeneratingImage) {
                onGenerateImage(imagePrompt.trim(), selectedAspectRatio)
              }
            },
            enabled = imagePrompt.isNotBlank() && !isGeneratingImage,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("generate_image_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = AlphaGold,
              contentColor = Color.Black
            ),
            shape = RoundedCornerShape(10.dp)
          ) {
            if (isGeneratingImage) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.Black,
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Creando Imagen con Gemini...", fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Generar Foto con Gemini", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
          }

          if (imageError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Aviso: $imageError",
              color = DangerRed,
              fontSize = 11.sp
            )
          }

          // Visualizador de la Imagen Generada
          if (generatedImage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkSurfaceBorder, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = "Resultado de Imagen Generada:",
              color = AlphaGold,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, AlphaGold, RoundedCornerShape(12.dp))
                .background(Color.Black)
            ) {
              Image(
                bitmap = generatedImage.asImageBitmap(),
                contentDescription = "Imagen generada por Gemini",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(max = 320.dp)
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Botones de acción con la imagen
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              // Botón: Usar como fondo
              OutlinedButton(
                onClick = {
                  try {
                    val file = File(context.filesDir, "custom_bg_gemini_${System.currentTimeMillis()}.png")
                    val out = FileOutputStream(file)
                    generatedImage.compress(Bitmap.CompressFormat.PNG, 95, out)
                    out.flush()
                    out.close()
                    UiThemeController.updateCustomBackgroundUri(context, file.absolutePath)
                    Toast.makeText(context, "¡Imagen establecida como fondo de la app!", Toast.LENGTH_SHORT).show()
                  } catch (e: Exception) {
                    Toast.makeText(context, "Error al guardar fondo: ${e.message}", Toast.LENGTH_SHORT).show()
                  }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
              ) {
                Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Usar Fondo", fontSize = 11.sp)
              }

              // Botón: Enviar al Chat
              Button(
                onClick = {
                  onSendImageToChat(generatedImage, imagePrompt)
                  Toast.makeText(context, "Imagen enviada al chat de IA", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
              ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Enviar a Chat", fontSize = 11.sp)
              }

              // Botón: Quitar imagen
              IconButton(
                onClick = { onClearGeneratedImage() },
                modifier = Modifier
                  .size(38.dp)
                  .background(DarkSurfaceElevated, RoundedCornerShape(8.dp))
              ) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }

    // 3. SECCIÓN: ORQUESTACIÓN DE MISIÓN MULTI-AGENTE
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("orchestrator_mission_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AlphaGold.copy(alpha = 0.7f)))
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = null,
                tint = AlphaGold,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "MISIÓN ORQUESTADA MULTI-AGENTE",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
              )
            }

            Box(
              modifier = Modifier
                .background(AlphaGold.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .border(0.6.dp, AlphaGold, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "gemini-3.1-pro",
                color = AlphaGold,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Escribe un objetivo maestro. El Orquestador lo descompondrá y ejecutará a través de agentes especializados en paralelo:",
            color = TextSecondary,
            fontSize = 11.sp
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = masterGoalInput,
            onValueChange = { masterGoalInput = it },
            placeholder = { Text("Ej: Diseñar plan de inmersión en $selectedLanguage con vocabulario y chequeo de seguridad...", fontSize = 12.sp, color = TextMuted) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("master_goal_input"),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberCyan,
              unfocusedBorderColor = DarkSurfaceBorder,
              focusedContainerColor = DarkSurfaceElevated,
              unfocusedContainerColor = DarkSurfaceElevated,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary
            ),
            maxLines = 4
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Sugerencias de flujos
          Text(text = "Flujos preconfigurados:", color = TextMuted, fontSize = 10.sp)
          Spacer(modifier = Modifier.height(4.dp))
          sampleWorkflows.forEach { workflow ->
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(DarkSurfaceElevated)
                .border(0.6.dp, DarkSurfaceBorder, RoundedCornerShape(6.dp))
                .clickable { masterGoalInput = workflow }
                .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
              Text(
                text = "⚡ $workflow",
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = {
              if (masterGoalInput.isNotBlank() && !isOrchestrating) {
                onRunOrchestration(masterGoalInput.trim())
              }
            },
            enabled = masterGoalInput.isNotBlank() && !isOrchestrating,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("run_orchestration_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = CyberCyan,
              contentColor = Color.Black
            ),
            shape = RoundedCornerShape(10.dp)
          ) {
            if (isOrchestrating) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.Black,
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Orquestando agentes en paralelo...", fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Ejecutar con IA Orquestador", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
          }
        }
      }
    }

    // 4. CONSOLA DE EJECUCIÓN & LOGS DEL ORQUESTADOR
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DarkSurfaceBorder))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(modifier = Modifier.size(7.dp).background(ShieldGreen, CircleShape))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "CONSOLA DE EVENTOS DEL ORQUESTADOR",
                color = ShieldGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }

            IconButton(
              onClick = onClearOrchestratorLogs,
              modifier = Modifier.size(24.dp)
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Limpiar", tint = TextMuted, modifier = Modifier.size(14.dp))
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 140.dp)
              .background(DarkSurfaceElevated, RoundedCornerShape(8.dp))
              .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            orchestratorLogs.takeLast(6).forEach { log ->
              Text(
                text = log,
                color = if (log.contains("Alpha", true)) DangerRed else if (log.contains("✅", true)) ShieldGreen else CyberCyan,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
              )
            }
          }
        }
      }
    }

    // 5. RESULTADO DE LA ORQUESTACIÓN
    if (orchestratorResult != null) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
          border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AlphaGold))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "INFORME FINAL DEL ORQUESTADOR",
                  color = AlphaGold,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp
                )
              }

              Row {
                IconButton(
                  onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Informe Orquestador", orchestratorResult))
                    Toast.makeText(context, "Informe copiado", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.size(28.dp)
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = "Copiar", tint = TextSecondary, modifier = Modifier.size(15.dp))
                }

                IconButton(
                  onClick = { ttsManager.speak(orchestratorResult, selectedLanguage) },
                  modifier = Modifier.size(28.dp)
                ) {
                  Icon(Icons.Default.VolumeUp, contentDescription = "Escuchar", tint = CyberCyan, modifier = Modifier.size(15.dp))
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = orchestratorResult,
              color = TextPrimary,
              fontSize = 12.sp,
              lineHeight = 18.sp
            )
          }
        }
      }
    }

    // 6. DIRECTORIO DE SERVICIOS GEMINI
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder()
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "SERVICIOS ACTIVOS DE GEMINI",
            color = AlphaGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
          Spacer(modifier = Modifier.height(8.dp))

          GeminiServiceItem("🖼️ Gemini Image Gen", "gemini-2.5-flash-image", "Creación de imágenes de alta fidelidad desde texto")
          GeminiServiceItem("🧠 Gemini Deep Reasoning", "gemini-3.1-pro-preview", "Pensamiento estructurado para tareas analíticas y código")
          GeminiServiceItem("💬 Gemini Conversational", "gemini-3.5-flash", "Diálogo políglota de baja latencia y alta fluidez")
          GeminiServiceItem("📷 Gemini Vision OCR", "Multimodal ImagePart", "Traducción en tiempo real de fotos y cámara")
          GeminiServiceItem("📎 Gemini Doc Analysis", "Multimodal InlineData", "Análisis de documentos PDF, código y archivos binarios")
          GeminiServiceItem("🛡️ Protocolo Alpha", "Safety Guardrails", "Detección proactiva de riesgos cibernéticos y manipulación")
        }
      }
    }
  }
}

@Composable
fun AgentStatusPill(name: String, role: String) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(DarkSurface)
      .border(0.6.dp, DarkSurfaceBorder, RoundedCornerShape(8.dp))
      .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Column {
      Text(text = name, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
      Text(text = role, color = CyberCyan, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
  }
}

@Composable
fun GeminiServiceItem(name: String, model: String, description: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(6.dp)
        .background(CyberCyan, CircleShape)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = name, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "• $model", color = AlphaGold, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
      }
      Text(text = description, color = TextSecondary, fontSize = 9.sp)
    }
  }
}
