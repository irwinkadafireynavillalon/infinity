package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de Room para el Historial de Conversaciones del Chatbot & Orquestador.
 * Permite persistencia 100% offline en SQLite con sincronización automática hacia la UI (Flow).
 */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val conversationId: String = "default_session",
    val sender: String, // "user", "assistant", "system", "claude"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelUsed: String = "Gemini Flash / GGUF Local",
    val mediaUri: String? = null,
    val isSyncedWithServer: Boolean = false
)
