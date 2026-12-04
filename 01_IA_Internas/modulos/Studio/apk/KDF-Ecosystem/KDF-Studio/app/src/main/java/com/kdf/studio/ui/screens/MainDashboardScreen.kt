package com.kdf.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kdf.studio.ui.theme.ObsidianBlack
import com.kdf.studio.ui.theme.MetallicGold

@Composable
fun MainDashboardScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "KDF STUDIO - META-DEVOS",
                style = MaterialTheme.typography.titleLarge,
                color = MetallicGold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Estado: 100% Blindado y Privado", color = MaterialTheme.colorScheme.secondary)
                    Text(text = "Servidor: KDF-STUDIO (Activo)", color = MaterialTheme.colorScheme.primary)
                    Text(text = "Motor Local: IA-LuX (Gemma 3)", color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}
