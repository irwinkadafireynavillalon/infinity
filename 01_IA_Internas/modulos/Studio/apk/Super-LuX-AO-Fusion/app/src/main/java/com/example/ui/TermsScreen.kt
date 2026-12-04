package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.SilverPlata
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TermsAndConditionsScreen(onAccept: () -> Unit) {
    var isGeneratingKeys by remember { mutableStateOf(false) }
    var keyGenProgress by remember { mutableStateOf(0f) }
    var keyGenLog by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkObsidian)
            .systemBarsPadding()
            .padding(16.dp)
    ) {
        // Encabezado
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Shield, contentDescription = "Seguridad", tint = MetallicGold, modifier = Modifier.size(32.dp))
            Column {
                Text(
                    "Manifiesto Técnico de Privacidad",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MetallicGold
                )
                Text(
                    "KDF STUDIO · Entorno Seguro Meta-DevOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverPlata
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contenedor desplazable con las tres declaraciones
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Cero-Telemetría
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "1. Declaración de Cero-Telemetría",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "KDF STUDIO no recopila ni transmite telemetría, métricas de uso, prompts, código fuente ni datos de proyectos a servidores de terceros sin tu autorización expresa. Todo el procesamiento en modo offline se ejecuta de forma estrictamente local en el hardware de este dispositivo.",
                        color = TextWhite,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                }

                HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))

                // 2. Responsabilidad de Uso
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "2. Responsabilidad y Descargo Legal",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "El usuario asume la total responsabilidad legal del uso de las herramientas de compilación de paquetes APK, los módulos de auditoría de red/VPN y cualquier modificación del sistema operativo o servicios del dispositivo realizadas mediante KDF STUDIO.",
                        color = TextWhite,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                }

                HorizontalDivider(color = MetallicGold.copy(alpha = 0.2f))

                // 3. Acceso Directo a Sub-Sistemas y Herramientas
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MetallicGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "3. Ejecución Directa y Funcionalidad Completa",
                            color = MetallicGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Al aceptar, todos los módulos de KDF STUDIO (Compilador APK, Chatbot Multimodal, Gestión de Aplicaciones, Terminal y Red) se habilitan de forma inmediata y directa sin bloqueos ni restricciones de almacenamiento.",
                        color = TextWhite,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onAccept() },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MetallicGold,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Aceptar y Continuar a KDF STUDIO",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
