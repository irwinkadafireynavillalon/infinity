package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.SpeechRecognitionHelper
import com.example.audio.TtsManager
import com.example.data.local.ConversationMessage
import com.example.hardware.ApkShareHelper
import com.example.hardware.AttachedFilePayload
import com.example.hardware.InternalAiManager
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LiveConversationScreen(
  messages: List<ConversationMessage>,
  selectedLanguage: String,
  selectedScenario: String,
  isLoading: Boolean,
  ttsManager: TtsManager,
  speechHelper: SpeechRecognitionHelper,
  fastLookupResult: String?,
  onSendMessage: (String) -> Unit,
  onLanguageChange: (String) -> Unit,
  onScenarioChange: (String) -> Unit,
  onFastLookup: (String) -> Unit,
  onClearChat: () -> Unit,
  onCaptureImageToChat: (Bitmap, String) -> Unit = { _, _ -> },
  onSendAttachedFile: (AttachedFilePayload, String) -> Unit = { _, _ -> },
  onGenerateImagePrompt: (String) -> Unit = {},
  onCreateVideoStoryboard: (String) -> Unit = {},
  onCreateNewFile: (String, String) -> Unit = { _, _ -> },
  onOpenLiveSession: () -> Unit = {},
  onOpenInternalAi: () -> Unit = {},
  onOpenHistory: () -> Unit = {},
  onNewChat: () -> Unit = {}
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var textInput by remember { mutableStateOf("") }
  var quickLookupInput by remember { mutableStateOf("") }
  var showFastLookupBar by remember { mutableStateOf(false) }
  var showActionMenu by remember { mutableStateOf(false) }
  var attachedFile by remember { mutableStateOf<AttachedFilePayload?>(null) }

  var showCreateFileDialog by remember { mutableStateOf(false) }
  var showCreateVideoDialog by remember { mutableStateOf(false) }
  var newFileNameInput by remember { mutableStateOf("") }
  var newFileDescInput by remember { mutableStateOf("") }
  var videoPromptInput by remember { mutableStateOf("") }

  val listState = rememberLazyListState()

  val isSpeaking by ttsManager.isSpeaking.collectAsState()
  val speechRate by ttsManager.speechRate.collectAsState()
  val autoSpeak by ttsManager.autoSpeakReplies.collectAsState()
  val isListening by speechHelper.isListening.collectAsState()
  val spokenText by speechHelper.spokenText.collectAsState()

  // Ensure soft keyboard does not obstruct text field and recent messages
  val isImeVisible = WindowInsets.isImeVisible
  LaunchedEffect(isImeVisible) {
    if (isImeVisible && messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  // Auto update input if user speaks
  LaunchedEffect(spokenText) {
    if (spokenText.isNotBlank()) {
      textInput = spokenText
    }
  }

  // Auto scroll to bottom when new message arrives
  LaunchedEffect(messages.size, isLoading) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  // Audio permission launcher
  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted) {
      speechHelper.startListening(selectedLanguage) { result ->
        textInput = result
      }
    }
  }

  // Camera capture launcher for instant visual translation in chat
  val cameraCaptureLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.TakePicturePreview()
  ) { bitmap ->
    if (bitmap != null) {
      onCaptureImageToChat(bitmap, textInput.trim())
      textInput = ""
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      cameraCaptureLauncher.launch(null)
    }
  }

  // Universal File Picker Launcher (PDF, TXT, CSV, JSON, Audio, Video, Image, Code, Binary)
  val filePickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri != null) {
      val payload = ApkShareHelper.readAttachedFileFromUri(context, uri)
      if (payload != null) {
        attachedFile = payload
        Toast.makeText(
          context,
          "Archivo listo: ${payload.fileName} (${payload.sizeFormatted})",
          Toast.LENGTH_SHORT
        ).show()
      } else {
        Toast.makeText(context, "No se pudo leer el archivo seleccionado", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Image Gallery Picker Launcher
  val imageGalleryLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri != null) {
      val payload = ApkShareHelper.readAttachedFileFromUri(context, uri)
      if (payload != null) {
        attachedFile = payload
        Toast.makeText(context, "🖼️ Imagen lista: ${payload.fileName}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Video Picker Launcher
  val videoPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri != null) {
      val payload = ApkShareHelper.readAttachedFileFromUri(context, uri)
      if (payload != null) {
        attachedFile = payload
        Toast.makeText(context, "🎥 Video listo: ${payload.fileName}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Waveform animation
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.22f,
    animationSpec = infiniteRepeatable(
      animation = tween(600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "scale"
  )

  val languages = listOf(
    "English", "French", "German", "Japanese", "Spanish",
    "Italian", "Mandarin", "Portuguese", "Korean", "Russian", "Arabic"
  )
  val scenarios = listOf(
    "Conversación Casual & Amistosa",
    "Ordenando en Restaurante / Café",
    "Entrevista de Trabajo",
    "Aeropuerto y Viajes",
    "Soporte Técnico & Negocios",
    "Reunión de Amigos / Charla Cotidiana",
    "Negociación Ejecutiva & Contratos",
    "Emergencia Médica & Seguridad",
    "Debate Cultural & Académico"
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(DeepBackground)
  ) {
    // Ultra-Compact Status & Controls Toolbar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(DarkSurfaceElevated)
        .padding(horizontal = 10.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        if (isSpeaking) {
          Icon(
            imageVector = Icons.Default.GraphicEq,
            contentDescription = "Hablando",
            tint = CyberCyan,
            modifier = Modifier
              .size(15.dp)
              .scale(pulseScale)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "Hablando ($selectedLanguage)...",
            color = CyberCyan,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        } else if (isListening) {
          Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Escuchando",
            tint = DangerRed,
            modifier = Modifier
              .size(15.dp)
              .scale(pulseScale)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "Escuchando voz...",
            color = DangerRed,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
          )
        } else {
          Box(
            modifier = Modifier
              .size(7.dp)
              .background(ShieldGreen, CircleShape)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "$selectedLanguage • ${selectedScenario.take(22)}...",
            color = TextSecondary,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // TTS Speed cycle button
        Box(
          modifier = Modifier
            .background(DarkSurface, RoundedCornerShape(6.dp))
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(6.dp))
            .clickable {
              val nextRate = when {
                speechRate < 0.9f -> 1.0f
                speechRate < 1.15f -> 1.25f
                else -> 0.75f
              }
              ttsManager.setSpeechRate(nextRate)
            }
            .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
          Text(
            text = "${speechRate}x",
            color = AlphaGold,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }

        // Auto-speak toggle button
        IconButton(
          onClick = { ttsManager.setAutoSpeak(!autoSpeak) },
          modifier = Modifier.size(28.dp)
        ) {
          Icon(
            imageVector = if (autoSpeak) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
            contentDescription = "Voz Automática",
            tint = if (autoSpeak) ShieldGreen else TextMuted,
            modifier = Modifier.size(15.dp)
          )
        }

        // Fast Lookup toggle
        IconButton(
          onClick = { showFastLookupBar = !showFastLookupBar },
          modifier = Modifier
            .size(28.dp)
            .testTag("toggle_fast_lookup_button")
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Traducción Rápida",
            tint = if (showFastLookupBar) AlphaGold else CyberCyan,
            modifier = Modifier.size(15.dp)
          )
        }

        // Clear chat
        IconButton(
          onClick = onClearChat,
          modifier = Modifier
            .size(28.dp)
            .testTag("clear_chat_button")
        ) {
          Icon(
            imageVector = Icons.Default.DeleteSweep,
            contentDescription = "Limpiar Chat",
            tint = TextMuted,
            modifier = Modifier.size(15.dp)
          )
        }
      }
    }



    // Fast Lookup Bar (gemini-3.1-flash-lite-preview)
    AnimatedVisibility(visible = showFastLookupBar) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
      ) {
        Column(modifier = Modifier.padding(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Traducción Rápida (gemini-3.1-flash-lite-preview)",
              color = CyberCyan,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
            if (fastLookupResult != null && quickLookupInput.isNotBlank()) {
              Text(
                text = "Enviar como Archivo",
                color = AlphaGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                  scope.launch {
                    ApkShareHelper.shareTextAsFile(
                      context = context,
                      fileNamePrefix = "Traduccion_${quickLookupInput.trim()}",
                      textContent = fastLookupResult
                    )
                  }
                }
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedTextField(
              value = quickLookupInput,
              onValueChange = { quickLookupInput = it },
              placeholder = { Text("Palabra o modismo...", fontSize = 11.sp, color = TextMuted) },
              modifier = Modifier.weight(1f),
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = DeepBackground,
                unfocusedContainerColor = DeepBackground
              )
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
              onClick = {
                if (quickLookupInput.isNotBlank()) {
                  onFastLookup(quickLookupInput.trim())
                }
              },
              modifier = Modifier
                .size(36.dp)
                .background(CyberCyan, RoundedCornerShape(8.dp))
            ) {
              Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color.Black, modifier = Modifier.size(18.dp))
            }
          }

          if (fastLookupResult != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = DeepBackground)
            ) {
              Text(
                text = fastLookupResult,
                color = TextPrimary,
                fontSize = 11.sp,
                modifier = Modifier.padding(8.dp),
                lineHeight = 15.sp
              )
            }
          }
        }
      }
    }

    // Scrollable Messages Thread (Main Area)
    LazyColumn(
      state = listState,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .testTag("chat_messages_list"),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      items(messages, key = { it.id }) { msg ->
        val isUser = msg.role == "user"
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
          // Compact Message Header
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
          ) {
            Text(
              text = if (isUser) "Tú" else "KDF-LuX",
              color = TextMuted,
              fontSize = 9.sp,
              fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp)),
              color = TextMuted,
              fontSize = 9.sp
            )
            if (!isUser && msg.alphaTriggered) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .background(AlphaGold.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                  .padding(horizontal = 4.dp, vertical = 1.dp)
              ) {
                Text(
                  text = "ALPHA",
                  color = AlphaGold,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace
                )
              }
            }
          }

          // Message Bubble
          Card(
            shape = RoundedCornerShape(
              topStart = 14.dp,
              topEnd = 14.dp,
              bottomStart = if (isUser) 14.dp else 3.dp,
              bottomEnd = if (isUser) 3.dp else 14.dp
            ),
            colors = CardDefaults.cardColors(
              containerColor = if (isUser) Color(0x523B2D0A) else DarkSurface
            ),
            border = androidx.compose.foundation.BorderStroke(
              1.dp,
              if (isUser) AlphaGold.copy(alpha = 0.8f) else DarkSurfaceBorder
            ),
            modifier = Modifier.fillMaxWidth(0.90f)
          ) {
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
              // 1. Image Preview & Actions
              val imageBitmap = remember(msg.mediaUri) {
                if (msg.mediaType == "image" && msg.mediaUri != null) {
                  try {
                    val f = java.io.File(msg.mediaUri)
                    if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                  } catch (e: Exception) { null }
                } else null
              }

              if (imageBitmap != null) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, AlphaGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                ) {
                  androidx.compose.foundation.Image(
                    bitmap = imageBitmap,
                    contentDescription = msg.fileName ?: "Imagen",
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(max = 260.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                  )
                }

                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Button(
                    onClick = {
                      scope.launch {
                        ApkShareHelper.exportApkToUri(context, android.net.Uri.parse(msg.mediaUri ?: ""))
                      }
                      Toast.makeText(context, "Imagen lista en el almacenamiento", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated, contentColor = AlphaGold),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                  ) {
                    Text("💾 Guardar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  }

                  Button(
                    onClick = {
                      textInput = "Mejora y edita esta imagen: "
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated, contentColor = CyberCyan),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                  ) {
                    Text("🎨 Editar / Mejorar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              // 2. Video Card & Actions
              if (msg.mediaType == "video") {
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                  colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                  shape = RoundedCornerShape(8.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f))
                ) {
                  Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(Icons.Default.Movie, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(msg.fileName ?: "Video Multimedia IA", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                      Text("Video • Storyboard y análisis multimedia", color = TextMuted, fontSize = 9.sp)
                    }
                    if (msg.mediaUri != null) {
                      Button(
                        onClick = {
                          try {
                            val f = java.io.File(msg.mediaUri)
                            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                              setDataAndType(uri, "video/*")
                              addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                              addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                          } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo reproducir: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                          }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(26.dp)
                      ) {
                        Text("▶️ Ver", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                }
              }

              // 3. File Card & Actions
              if (msg.mediaType == "file") {
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                  colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                  shape = RoundedCornerShape(8.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, AlphaGold.copy(alpha = 0.6f))
                ) {
                  Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(msg.fileName ?: "Archivo de texto / código", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                      Text(if (msg.isGeneratedMedia) "✨ Generado / Optimizado por IA" else "Archivo adjunto", color = AlphaGold, fontSize = 9.sp)
                    }
                    Button(
                      onClick = {
                        scope.launch {
                          ApkShareHelper.shareTextAsFile(context, msg.fileName ?: "archivo", msg.content)
                        }
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black),
                      shape = RoundedCornerShape(6.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                      modifier = Modifier.height(26.dp)
                    ) {
                      Text("💾 Exportar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }

              Text(
                text = msg.content,
                color = TextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp
              )

              // Compact Action Bar for AI messages
              if (!isUser) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  // Copy
                  IconButton(
                    onClick = {
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText("KDF-LuX", msg.content))
                      Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = "Copiar texto",
                      tint = TextMuted,
                      modifier = Modifier.size(13.dp)
                    )
                  }

                  Spacer(modifier = Modifier.width(6.dp))

                  // Auto-Mejora Feedback button
                  IconButton(
                    onClick = {
                      val prefs = context.getSharedPreferences("kdf_lux_improvement_prefs", Context.MODE_PRIVATE)
                      val existing = prefs.getString("user_improvement_rules", "") ?: ""
                      val newRule = "Ajuste por feedback de usuario (${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())}): ${msg.content.take(60)}..."
                      val updated = if (existing.isBlank()) newRule else "$existing\n$newRule"
                      prefs.edit().putString("user_improvement_rules", updated).apply()
                      Toast.makeText(context, "✨ Orden de Auto-Mejora guardada en ajustes y aplicada al Orquestador", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.AutoAwesome,
                      contentDescription = "Enviar Feedback para Auto-Mejora",
                      tint = AlphaGold,
                      modifier = Modifier.size(13.dp)
                    )
                  }

                  Spacer(modifier = Modifier.width(6.dp))

                  // Send / Share message as a downloadable .txt File
                  IconButton(
                    onClick = {
                      scope.launch {
                        ApkShareHelper.shareTextAsFile(
                          context = context,
                          fileNamePrefix = "Mensaje_${selectedLanguage}",
                          textContent = msg.content
                        )
                      }
                    },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Share,
                      contentDescription = "Enviar como Archivo",
                      tint = AlphaGold,
                      modifier = Modifier.size(14.dp)
                    )
                  }

                  Spacer(modifier = Modifier.width(6.dp))

                  // Speak / Stop TTS
                  IconButton(
                    onClick = {
                      if (isSpeaking) ttsManager.stop() else ttsManager.speak(msg.content, selectedLanguage)
                    },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                      contentDescription = "Escuchar pronunciación",
                      tint = CyberCyan,
                      modifier = Modifier.size(15.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (isLoading) {
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(
              color = CyberCyan,
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Orquestador procesando...",
              color = TextMuted,
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace
            )
          }
        }
      }
    }

    // Compact Input Bar (Mic + Attach File + Camera + Gemini Photo + Input + Send)
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding(),
      shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
      colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Attached File Preview Banner when a file is selected
        if (attachedFile != null) {
          val file = attachedFile!!
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(AlphaGold.copy(alpha = 0.16f))
              .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = AlphaGold,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Column {
                Text(
                  text = file.fileName,
                  color = TextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${file.sizeFormatted} • ${file.mimeType}",
                  color = CyberCyan,
                  fontSize = 9.sp,
                  fontFamily = FontFamily.Monospace,
                  maxLines = 1
                )
              }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Button(
              onClick = {
                val prompt = textInput.trim()
                textInput = ""
                attachedFile = null
                onSendAttachedFile(file, prompt)
              },
              enabled = !isLoading,
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black),
              modifier = Modifier
                .heightIn(min = 28.dp, max = 32.dp)
                .testTag("confirm_send_file_button")
            ) {
              Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(12.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Enviar Archivo", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
              onClick = { attachedFile = null },
              modifier = Modifier.size(24.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Quitar archivo",
                tint = TextSecondary,
                modifier = Modifier.size(15.dp)
              )
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Action Dropdown Button (+) per requirement 7 & 8: Cámara, Archivo, Crear Imagen, Crear Video, Buscador
          Box {
            IconButton(
              onClick = { showActionMenu = true },
              modifier = Modifier
                .size(36.dp)
                .background(AlphaGold.copy(alpha = 0.22f), CircleShape)
                .border(1.dp, AlphaGold, CircleShape)
                .testTag("chat_actions_dropdown_button")
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Opciones multimedia y herramientas",
                tint = AlphaGold,
                modifier = Modifier.size(20.dp)
              )
            }

            DropdownMenu(
              expanded = showActionMenu,
              onDismissRequest = { showActionMenu = false },
              modifier = Modifier
                .background(DarkSurfaceElevated)
                .border(1.dp, AlphaGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            ) {
              // 1. Cámara
              DropdownMenuItem(
                text = { Text("Cámara (Visión IA)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                  if (hasCam) cameraCaptureLauncher.launch(null) else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
              )

              // 2. Galería de Fotos (Imagen)
              DropdownMenuItem(
                text = { Text("Galería de Fotos (Imagen)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  imageGalleryLauncher.launch("image/*")
                }
              )

              // 3. Video Corto
              DropdownMenuItem(
                text = { Text("Video Corto (Analizar / Mejorar)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.Movie, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  videoPickerLauncher.launch("video/*")
                }
              )

              // 4. Archivo Universal (Texto, Código, PDF)
              DropdownMenuItem(
                text = { Text("Adjuntar Archivo de Texto / Código", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.AttachFile, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  filePickerLauncher.launch("*/*")
                }
              )

              // 5. Crear Imagen con Gemini
              DropdownMenuItem(
                text = { Text("Crear Imagen con Gemini", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  if (textInput.isNotBlank()) {
                    val prompt = textInput.trim()
                    textInput = ""
                    onGenerateImagePrompt(prompt)
                  } else {
                    Toast.makeText(context, "Escribe una descripción del arte o imagen en el campo de texto", Toast.LENGTH_SHORT).show()
                  }
                }
              )

              // 6. Crear Video / Storyboard IA
              DropdownMenuItem(
                text = { Text("Crear Video / Storyboard IA", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.Movie, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  if (textInput.isNotBlank()) {
                    val prompt = textInput.trim()
                    textInput = ""
                    onCreateVideoStoryboard(prompt)
                  } else {
                    showCreateVideoDialog = true
                  }
                }
              )

              // 7. Crear Archivo de Texto / Script
              DropdownMenuItem(
                text = { Text("Crear Archivo de Texto / Script", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.Description, contentDescription = null, tint = AlphaGold, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  showCreateFileDialog = true
                }
              )

              // 8. Conectar con IA Termux (localhost:8080)
              DropdownMenuItem(
                text = { Text("Conectar IA Termux (8080)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.Dns, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  onOpenInternalAi()
                }
              )

              // 9. Buscador Web & Datos
              DropdownMenuItem(
                text = { Text("Buscador Web & Datos", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                  Icon(Icons.Default.Search, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(18.dp))
                },
                onClick = {
                  showActionMenu = false
                  showFastLookupBar = true
                }
              )
            }
          }

          Spacer(modifier = Modifier.width(6.dp))

          // Text field for prompt
          OutlinedTextField(
            value = textInput,
            onValueChange = { textInput = it },
            placeholder = {
              Text(
                if (attachedFile != null) "Comentario para ${attachedFile!!.fileName}..."
                else "Escribe tu prompt, habla o pulsa (+) para multimedia...",
                fontSize = 11.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 42.dp)
              .testTag("chat_input_text_field"),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberCyan,
              unfocusedBorderColor = DarkSurfaceBorder,
              focusedContainerColor = DeepBackground,
              unfocusedContainerColor = DeepBackground,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary
            ),
            maxLines = 2
          )

          Spacer(modifier = Modifier.width(6.dp))

          // Grabar Audio Button (Mic)
          IconButton(
            onClick = {
              if (isListening) {
                speechHelper.stopListening()
              } else {
                val hasPermission = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                  speechHelper.startListening(selectedLanguage) { result ->
                    textInput = result
                  }
                } else {
                  permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              }
            },
            modifier = Modifier
              .size(36.dp)
              .background(
                if (isListening) DangerRed else DarkSurface,
                CircleShape
              )
              .border(0.8.dp, if (isListening) Color.White else DarkSurfaceBorder, CircleShape)
              .testTag("microphone_button")
          ) {
            Icon(
              imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
              contentDescription = "Grabar Audio",
              tint = if (isListening) Color.White else CyberCyan,
              modifier = Modifier.size(18.dp)
            )
          }

          Spacer(modifier = Modifier.width(4.dp))

          // Enviar Button
          val canSend = (textInput.isNotBlank() || attachedFile != null) && !isLoading
          IconButton(
            onClick = {
              val currentFile = attachedFile
              val toSend = textInput.trim()
              if (currentFile != null) {
                textInput = ""
                attachedFile = null
                onSendAttachedFile(currentFile, toSend)
              } else if (toSend.isNotBlank()) {
                textInput = ""
                onSendMessage(toSend)
              }
            },
            enabled = canSend,
            modifier = Modifier
              .size(36.dp)
              .background(
                if (canSend) AlphaGold else DarkSurface,
                CircleShape
              )
              .testTag("send_message_button")
          ) {
            Icon(
              imageVector = Icons.Default.Send,
              contentDescription = "Enviar",
              tint = if (canSend) Color.Black else TextMuted,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }

    // Dialog to Create File
    if (showCreateFileDialog) {
      androidx.compose.ui.window.Dialog(onDismissRequest = { showCreateFileDialog = false }) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
          border = androidx.compose.foundation.BorderStroke(1.dp, AlphaGold),
          modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("✏️ Crear Archivo con IA", color = AlphaGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            OutlinedTextField(
              value = newFileNameInput,
              onValueChange = { newFileNameInput = it },
              placeholder = { Text("Nombre (ej: script.py, notas.txt)", color = TextMuted, fontSize = 11.sp) },
              modifier = Modifier.fillMaxWidth(),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
            )
            OutlinedTextField(
              value = newFileDescInput,
              onValueChange = { newFileDescInput = it },
              placeholder = { Text("¿Qué debe hacer o contener el archivo?", color = TextMuted, fontSize = 11.sp) },
              modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
              colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              OutlinedButton(onClick = { showCreateFileDialog = false }) {
                Text("Cancelar", color = TextSecondary, fontSize = 11.sp)
              }
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = {
                  val name = newFileNameInput.trim().ifBlank { "archivo.txt" }
                  val desc = newFileDescInput.trim()
                  showCreateFileDialog = false
                  newFileNameInput = ""
                  newFileDescInput = ""
                  onCreateNewFile(name, desc)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AlphaGold, contentColor = Color.Black)
              ) {
                Text("Crear Archivo", fontWeight = FontWeight.Bold, fontSize = 11.sp)
              }
            }
          }
        }
      }
    }

    // Dialog to Create Video Storyboard
    if (showCreateVideoDialog) {
      androidx.compose.ui.window.Dialog(onDismissRequest = { showCreateVideoDialog = false }) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
          border = androidx.compose.foundation.BorderStroke(1.dp, CyberCyan),
          modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🎬 Crear Video / Storyboard IA", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            OutlinedTextField(
              value = videoPromptInput,
              onValueChange = { videoPromptInput = it },
              placeholder = { Text("Describe el tema, guión o idea del video...", color = TextMuted, fontSize = 11.sp) },
              modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
              colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              OutlinedButton(onClick = { showCreateVideoDialog = false }) {
                Text("Cancelar", color = TextSecondary, fontSize = 11.sp)
              }
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = {
                  val prompt = videoPromptInput.trim()
                  showCreateVideoDialog = false
                  videoPromptInput = ""
                  if (prompt.isNotBlank()) onCreateVideoStoryboard(prompt)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
              ) {
                Text("Generar Storyboard", fontWeight = FontWeight.Bold, fontSize = 11.sp)
              }
            }
          }
        }
      }
    }
  }
}
