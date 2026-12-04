package com.example.model

enum class LinkHealthState {
    ONLINE,
    PROBING,
    OFFLINE
}

data class KdfEndpointNode(
    val id: String,
    val priority: Int,
    val name: String,
    val baseUrl: String,
    val isCustom: Boolean = false,
    val isReachable: Boolean = false,
    val latencyMs: Long? = null
)

data class AttachedFilePayload(
    val name: String,
    val type: String,
    val base64: String,
    val size: Long
) {
    fun formattedSize(): String {
        if (size < 1024) return "$size B"
        val kb = size / 1024.0
        if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.2f MB", mb)
    }
}

data class ChatTurnItem(
    val id: String,
    val role: String, // "user" or "bot"
    val text: String,
    val fileName: String? = null,
    val fileType: String? = null,
    val fileSize: Long = 0L,
    val timestamp: String,
    val nodeUsed: String? = null
)

data class KdfUiState(
    val messages: List<ChatTurnItem> = emptyList(),
    val nodes: List<KdfEndpointNode> = emptyList(),
    val activeNode: KdfEndpointNode? = null,
    val healthState: LinkHealthState = LinkHealthState.PROBING,
    val statusBannerText: String = "SONDEANDO NODOS...",
    val customUrl: String = "",
    val isAutoTtsEnabled: Boolean = false,
    val currentlySpeakingMessageId: String? = null,
    val attachedFile: AttachedFilePayload? = null,
    val isSending: Boolean = false,
    val showCustomUrlDialog: Boolean = false,
    val showNewChatDialog: Boolean = false,
    val showTermuxCodeDialog: Boolean = false
)
