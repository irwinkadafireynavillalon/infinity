package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KdfRepository
import com.example.model.ChatTurnItem
import com.example.model.KdfEndpointNode
import com.example.model.KdfUiState
import com.example.model.LinkHealthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class KdfViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KdfRepository(application)

    private val _uiState = MutableStateFlow(
        KdfUiState(
            messages = repository.loadChatHistory(),
            nodes = repository.buildPriorityNodeList(),
            customUrl = repository.getCustomUrl(),
            isAutoTtsEnabled = repository.isAutoTtsEnabled()
        )
    )
    val uiState: StateFlow<KdfUiState> = _uiState.asStateFlow()

    var onAutoSpeakBotReply: ((messageId: String, cleanText: String) -> Unit)? = null

    init {
        probeConnectivity()
    }

    fun probeConnectivity() {
        _uiState.update {
            it.copy(
                healthState = LinkHealthState.PROBING,
                statusBannerText = "SONDEANDO NODOS KDF..."
            )
        }
        viewModelScope.launch {
            val (updatedNodes, active) = repository.probeAllNodes()
            if (active != null) {
                val shortHost = active.baseUrl.removePrefix("http://").removePrefix("https://")
                _uiState.update {
                    it.copy(
                        nodes = updatedNodes,
                        activeNode = active,
                        healthState = LinkHealthState.ONLINE,
                        statusBannerText = "ACTIVO: ${active.name} ($shortHost)"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        nodes = updatedNodes,
                        activeNode = null,
                        healthState = LinkHealthState.OFFLINE,
                        statusBannerText = "SIN ENLACE KDF (MANTÉN PARA IP)"
                    )
                }
            }
        }
    }

    fun selectPreferredNode(node: KdfEndpointNode) {
        val shortHost = node.baseUrl.removePrefix("http://").removePrefix("https://")
        _uiState.update {
            it.copy(
                activeNode = node,
                statusBannerText = if (node.isReachable) {
                    "ACTIVO: ${node.name} ($shortHost)"
                } else {
                    "NODO SELECCIONADO: ${node.name} ($shortHost)"
                }
            )
        }
        probeConnectivity()
    }

    fun toggleAutoTts(): Boolean {
        val next = !_uiState.value.isAutoTtsEnabled
        repository.setAutoTtsEnabled(next)
        _uiState.update { it.copy(isAutoTtsEnabled = next) }
        return next
    }

    fun setCurrentlySpeakingMessageId(id: String?) {
        _uiState.update { it.copy(currentlySpeakingMessageId = id) }
    }

    fun openCustomUrlDialog() {
        _uiState.update { it.copy(showCustomUrlDialog = true) }
    }

    fun dismissCustomUrlDialog() {
        _uiState.update { it.copy(showCustomUrlDialog = false) }
    }

    fun saveCustomUrlAndProbe(urlInput: String) {
        val saved = repository.setCustomUrl(urlInput)
        _uiState.update {
            it.copy(
                customUrl = saved,
                nodes = repository.buildPriorityNodeList(),
                showCustomUrlDialog = false
            )
        }
        probeConnectivity()
    }

    fun openNewChatDialog() {
        _uiState.update { it.copy(showNewChatDialog = true) }
    }

    fun dismissNewChatDialog() {
        _uiState.update { it.copy(showNewChatDialog = false) }
    }

    fun confirmClearChat() {
        val fresh = repository.clearChatHistory()
        _uiState.update {
            it.copy(
                messages = fresh,
                showNewChatDialog = false,
                currentlySpeakingMessageId = null
            )
        }
    }

    fun openTermuxCodeDialog() {
        _uiState.update { it.copy(showTermuxCodeDialog = true) }
    }

    fun dismissTermuxCodeDialog() {
        _uiState.update { it.copy(showTermuxCodeDialog = false) }
    }

    fun attachFileFromUri(uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.encodeUriToBase64Attachment(uri)
            result.onSuccess { payload ->
                _uiState.update { it.copy(attachedFile = payload) }
            }.onFailure { err ->
                onError(err.message ?: "Error al codificar archivo a Base64")
            }
        }
    }

    fun clearAttachment() {
        _uiState.update { it.copy(attachedFile = null) }
    }

    fun sendPrompt(rawPrompt: String) {
        val state = _uiState.value
        if (state.isSending) return
        val prompt = rawPrompt.trim()
        val attachment = state.attachedFile
        if (prompt.isEmpty() && attachment == null) return

        val historySnapshot = state.messages
        val userDisplay = if (prompt.isEmpty() && attachment != null) {
            "[Archivo adjunto: ${attachment.name}]"
        } else {
            prompt
        }

        val userTurn = ChatTurnItem(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = userDisplay,
            fileName = attachment?.name,
            fileType = attachment?.type,
            fileSize = attachment?.size ?: 0L,
            timestamp = repository.nowTime()
        )

        val updatedAfterUser = state.messages + userTurn
        repository.saveChatHistory(updatedAfterUser)

        _uiState.update {
            it.copy(
                messages = updatedAfterUser,
                attachedFile = null,
                isSending = true
            )
        }

        viewModelScope.launch {
            val (botReplyText, winningNode) = repository.sendChatPostWithFailover(
                prompt = prompt,
                historyTurns = historySnapshot,
                attachedFile = attachment,
                preferredNode = state.activeNode
            )

            val botTurn = ChatTurnItem(
                id = UUID.randomUUID().toString(),
                role = "bot",
                text = botReplyText,
                timestamp = repository.nowTime(),
                nodeUsed = winningNode?.name ?: "Multi-Enlace KDF"
            )

            val updatedAll = _uiState.value.messages + botTurn
            repository.saveChatHistory(updatedAll)

            _uiState.update { current ->
                val shortHost = winningNode?.baseUrl?.removePrefix("http://")?.removePrefix("https://")
                current.copy(
                    messages = updatedAll,
                    isSending = false,
                    activeNode = winningNode ?: current.activeNode,
                    healthState = if (winningNode != null) LinkHealthState.ONLINE else current.healthState,
                    statusBannerText = if (winningNode != null) {
                        "ACTIVO: ${winningNode.name} ($shortHost)"
                    } else {
                        current.statusBannerText
                    }
                )
            }

            if (_uiState.value.isAutoTtsEnabled) {
                val clean = KdfRepository.cleanTextForSpeech(botTurn.text)
                onAutoSpeakBotReply?.invoke(botTurn.id, clean)
            }
        }
    }

    fun formatFullTranscript(): String {
        val state = _uiState.value
        return buildString {
            append("=== TRANSCRIPCIÓN COMPLETA KDF NEXUS ===\n")
            append("Estado de Red: ${state.statusBannerText}\n")
            append("Total Mensajes: ${state.messages.size}\n\n")
            for (msg in state.messages) {
                val speaker = if (msg.role == "user") "[OPERADOR]" else "[KDF NEXUS]"
                append("$speaker (${msg.timestamp})")
                if (!msg.nodeUsed.isNullOrBlank()) {
                    append(" • Nodo: ${msg.nodeUsed}")
                }
                append("\n")
                if (!msg.fileName.isNullOrBlank()) {
                    append("📎 Adjunto Base64: ${msg.fileName} (${msg.fileType ?: "bin"}, ${msg.fileSize} bytes)\n")
                }
                append(msg.text)
                append("\n\n----------------------------------------\n\n")
            }
        }
    }
}
