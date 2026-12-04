package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de Room para las Órdenes del Taller y Laboratorio USB de KDF-Tools.
 * Registra folios, clientes, modelos de dispositivo, tipo de reparación y cobros.
 */
@Entity(tableName = "repair_orders")
data class RepairOrderEntity(
    @PrimaryKey
    val folio: String, // ej. "USB-KDF-2026-001"
    val clientName: String,
    val clientPhone: String = "",
    val deviceBrand: String, // Samsung, Xiaomi, Motorola, etc.
    val deviceModel: String,
    val serialOrImei: String = "",
    val operationType: String, // "frp_bypass", "imei_repair", "flasheo_edl", "payjoy_mdm", "diagnostico"
    val status: String = "PENDIENTE", // "PENDIENTE", "EN_PROCESO", "COMPLETADO", "ENTREGADO"
    val estimatedCost: Double = 0.0,
    val isPaid: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)
