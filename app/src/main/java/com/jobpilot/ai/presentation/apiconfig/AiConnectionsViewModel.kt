package com.jobpilot.ai.presentation.apiconfig

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.domain.model.AiProviderConfig
import com.jobpilot.ai.domain.model.AiProviderType
import com.jobpilot.ai.domain.model.ConnectionTestResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AiConnectionsViewModel(
    private val aiProviderRepository: AiProviderRepository
) : ViewModel() {

    val providers: StateFlow<List<AiProviderConfig>> = aiProviderRepository.providers

    private val _isTesting = MutableStateFlow(false)
    val isTesting = _isTesting.asStateFlow()

    private val _testResult = MutableStateFlow<ConnectionTestResult?>(null)
    val testResult = _testResult.asStateFlow()

    fun saveProvider(
        existingId: String?,
        type: AiProviderType,
        name: String,
        apiKey: String,
        modelName: String,
        openAiBaseUrl: String,
        anthropicBaseUrl: String,
        setAsPrimary: Boolean
    ) {
        val id = existingId ?: "provider_${type.name.lowercase()}_${System.currentTimeMillis()}"
        val existing = providers.value.firstOrNull { it.id == id }
        val config = AiProviderConfig(
            id = id,
            providerType = type,
            name = name.ifBlank { type.displayName },
            modelName = modelName.ifBlank { type.defaultModel },
            openAiBaseUrl = openAiBaseUrl.trim(),
            anthropicBaseUrl = anthropicBaseUrl.trim(),
            isPrimary = setAsPrimary || (existing?.isPrimary == true),
            isFallback = existing?.isFallback ?: false,
            fallbackOrder = existing?.fallbackOrder ?: providers.value.size,
            lastStatus = existing?.lastStatus ?: com.jobpilot.ai.domain.model.ConnectionStatus.UNTESTED,
            lastError = existing?.lastError ?: ""
        )
        aiProviderRepository.addOrUpdateProvider(config, apiKey.takeIf { it.isNotBlank() })
        if (setAsPrimary) {
            aiProviderRepository.setPrimaryProvider(id)
        }
    }

    fun deleteProvider(id: String) {
        aiProviderRepository.deleteProvider(id)
    }

    fun setPrimary(id: String) {
        aiProviderRepository.setPrimaryProvider(id)
    }

    fun toggleFallback(id: String, enabled: Boolean) {
        aiProviderRepository.setFallbackEnabled(id, enabled)
    }

    fun getMaskedKeyHint(providerId: String): String {
        val key = aiProviderRepository.getDecryptedApiKey(providerId)
        return if (key.length > 8) "${key.take(4)}••••${key.takeLast(4)}" else if (key.isNotBlank()) "••••••" else ""
    }

    fun testConnection(
        existingId: String?,
        type: AiProviderType,
        name: String,
        apiKey: String,
        modelName: String,
        openAiBaseUrl: String,
        anthropicBaseUrl: String
    ) {
        viewModelScope.launch {
            _isTesting.value = true
            _testResult.value = null
            val id = existingId ?: "temp_${System.currentTimeMillis()}"
            val config = AiProviderConfig(
                id = id,
                providerType = type,
                name = name.ifBlank { type.displayName },
                modelName = modelName.ifBlank { type.defaultModel },
                openAiBaseUrl = openAiBaseUrl.trim(),
                anthropicBaseUrl = anthropicBaseUrl.trim()
            )
            _testResult.value = aiProviderRepository.testConnection(config, apiKey.takeIf { it.isNotBlank() })
            _isTesting.value = false
        }
    }

    fun clearTestResult() {
        _testResult.value = null
    }
}
