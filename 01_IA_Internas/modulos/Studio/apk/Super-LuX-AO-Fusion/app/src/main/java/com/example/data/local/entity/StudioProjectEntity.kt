package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de Room para los Proyectos y Compilaciones de KDF-Studio.
 */
@Entity(tableName = "studio_projects")
data class StudioProjectEntity(
    @PrimaryKey
    val projectId: String, // ej. "proj_super_lux_ao"
    val projectName: String,
    val packageName: String,
    val version: String = "1.0.0",
    val projectPath: String,
    val buildType: String = "APK_DEBUG",
    val lastBuildTimestamp: Long = System.currentTimeMillis(),
    val status: String = "ACTIVO" // "ACTIVO", "COMPILADO", "ERROR"
)
