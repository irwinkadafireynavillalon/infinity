package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de Room para la Configuración del Servidor, Orquestador y Credenciales Locales.
 */
@Entity(tableName = "server_configs")
data class ServerConfigEntity(
    @PrimaryKey
    val configKey: String, // ej. "active_node", "master_token", "dns_primary"
    val configValue: String,
    val description: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
