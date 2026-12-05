package com.kdf.studio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun GeminiScreen(viewModel: GeminiViewModel = viewModel()) {
    val prompt by viewModel.prompt.collectAsState()
    val answer by viewModel.answer.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val useCloud by viewModel.useCloud.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = "INFINITY STUDIO · CEREBRO COMPARTIDO",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = prompt,
            onValueChange = { viewModel.updatePrompt(it) },
            label = { Text("Escribe tu consulta…") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                viewModel.sendPrompt()
            })
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = { viewModel.sendPrompt() },
                enabled = !isLoading
            ) {
                Text(if (isLoading) "Procesando…" else "Enviar a Infinity")
            }

            FilterChip(
                selected = useCloud,
                onClick = { viewModel.toggleCloud(!useCloud) },
                label = { Text(if (useCloud) "Cuenta ChatGPT" else "Infinity local") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Respuesta:",
            style = MaterialTheme.typography.labelLarge
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Text(
                text = answer.ifEmpty { "Infinity está listo para recibir una consulta." },
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
