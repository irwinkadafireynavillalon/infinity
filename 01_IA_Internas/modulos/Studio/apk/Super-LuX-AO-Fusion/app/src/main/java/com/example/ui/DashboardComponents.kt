package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun PerformanceMetricsBar() {
    var cpu by remember { mutableStateOf(10) }
    var ram by remember { mutableStateOf(4096) }
    var storage by remember { mutableStateOf(50000) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            cpu = Random.nextInt(5, 95)
            ram = Random.nextInt(2048, 8192)
            storage = Random.nextInt(40000, 60000)
        }
    }

    Card(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text("CPU: $cpu%", style = MaterialTheme.typography.labelMedium)
            Text("RAM: ${ram}MB", style = MaterialTheme.typography.labelMedium)
            Text("Alm: ${storage}MB", style = MaterialTheme.typography.labelMedium)
        }
    }
}
