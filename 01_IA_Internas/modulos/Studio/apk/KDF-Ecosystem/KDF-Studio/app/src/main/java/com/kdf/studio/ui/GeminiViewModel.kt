package com.kdf.studio.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kdf.studio.ai.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GeminiViewModel : ViewModel() {
    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt

    private val _answer = MutableStateFlow("")
    val answer: StateFlow<String> = _answer

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _useCloud = MutableStateFlow(false)
    val useCloud: StateFlow<Boolean> = _useCloud

    fun updatePrompt(newPrompt: String) {
        _prompt.value = newPrompt
    }

    fun toggleCloud(enabled: Boolean) {
        _useCloud.value = enabled
    }

    fun sendPrompt() {
        val text = _prompt.value.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            _answer.value = "Consultando ${if (_useCloud.value) "tu cuenta ChatGPT" else "el cerebro local de Infinity"}…"
            try {
                val result = withContext(Dispatchers.IO) {
                    GeminiClient.predict(text, _useCloud.value)
                }
                _answer.value = result
            } catch (e: Exception) {
                _answer.value = "No se pudo completar la consulta: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
