package com.jobpilot.ai.data.repository

import android.content.Context
import com.jobpilot.ai.data.local.security.SecureApiKeyStorage
import com.jobpilot.ai.data.remote.AiGateway
import com.jobpilot.ai.domain.model.AiCompletionResult
import com.jobpilot.ai.domain.model.AiProviderConfig
import com.jobpilot.ai.domain.model.AiProviderType
import com.jobpilot.ai.domain.model.ConnectionStatus
import com.jobpilot.ai.domain.model.ConnectionTestResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiProviderRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyStorage: SecureApiKeyStorage,
    private val aiGateway: AiGateway
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _providers = MutableStateFlow<List<AiProviderConfig>>(loadProviders())
    val providers: StateFlow<List<AiProviderConfig>> = _providers.asStateFlow()

    private fun loadProviders(): List<AiProviderConfig> {
        val raw = prefs.getString(KEY_PROVIDERS, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultProviders()
            saveProviders(defaults)
            return defaults
        }
        return try {
            json.decodeFromString<List<AiProviderConfig>>(raw).map {
                it.copy(hasApiKey = keyStorage.hasApiKey(it.id))
            }
        } catch (_: Exception) {
            defaultProviders()
        }
    }

    private fun defaultProviders(): List<AiProviderConfig> = listOf(
        AiProviderConfig(
            id = "provider_nvidia_nim",
            providerType = AiProviderType.NVIDIA_NIM,
            name = "NVIDIA NIM",
            modelName = AiProviderType.NVIDIA_NIM.defaultModel,
            openAiBaseUrl = AiProviderType.NVIDIA_NIM.defaultOpenAiUrl,
            isPrimary = true,
            isFallback = false,
            fallbackOrder = 0
        )
    )

    private fun saveProviders(list: List<AiProviderConfig>) {
        prefs.edit().putString(KEY_PROVIDERS, json.encodeToString(list)).apply()
        _providers.value = list
    }

    fun addOrUpdateProvider(config: AiProviderConfig, apiKey: String?) {
        val existing = _providers.value.toMutableList()
        if (!apiKey.isNullOrBlank()) {
            keyStorage.saveApiKey(config.id, apiKey.trim())
        }
        val hasKey = keyStorage.hasApiKey(config.id)
        val normalized = config.copy(hasApiKey = hasKey)

        val idx = existing.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) {
            existing[idx] = normalized
        } else {
            val shouldBePrimary = existing.none { it.isPrimary } || normalized.isPrimary
            if (shouldBePrimary) {
                existing.replaceAll { it.copy(isPrimary = false) }
            }
            existing.add(normalized.copy(isPrimary = shouldBePrimary, fallbackOrder = existing.size))
        }
        saveProviders(existing)
    }

    fun deleteProvider(id: String) {
        keyStorage.deleteApiKey(id)
        val remaining = _providers.value.filterNot { it.id == id }.toMutableList()
        if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
            remaining[0] = remaining[0].copy(isPrimary = true, isFallback = false)
        }
        saveProviders(remaining)
    }

    fun setPrimaryProvider(id: String) {
        val updated = _providers.value.map {
            if (it.id == id) it.copy(isPrimary = true, isFallback = false)
            else it.copy(isPrimary = false)
        }
        saveProviders(updated)
    }

    fun setFallbackEnabled(id: String, enabled: Boolean) {
        val updated = _providers.value.map {
            if (it.id == id && !it.isPrimary) it.copy(isFallback = enabled) else it
        }
        saveProviders(updated)
    }

    fun getDecryptedApiKey(providerId: String): String = keyStorage.getApiKey(providerId).orEmpty()

    suspend fun testConnection(config: AiProviderConfig, rawApiKey: String?): ConnectionTestResult {
        val keyToUse = rawApiKey?.takeIf { it.isNotBlank() } ?: keyStorage.getApiKey(config.id).orEmpty()
        updateProviderStatus(config.id, ConnectionStatus.TESTING, "")
        val result = aiGateway.testConnection(config, keyToUse)
        updateProviderStatus(
            config.id,
            if (result.success) ConnectionStatus.CONNECTED else ConnectionStatus.FAILED,
            if (result.success) "" else result.message
        )
        return result
    }

    private fun updateProviderStatus(id: String, status: ConnectionStatus, error: String) {
        val list = _providers.value
        if (list.none { it.id == id }) return
        saveProviders(list.map {
            if (it.id == id) it.copy(lastStatus = status, lastError = error) else it
        })
    }

    suspend fun generateWithFallback(
        systemPrompt: String,
        userPrompt: String,
        temperature: Float = 0.3f,
        maxTokens: Int = 512
    ): Result<AiCompletionResult> {
        val all = _providers.value
        val primary = all.filter { it.isPrimary }
        val fallbacks = all.filter { !it.isPrimary && it.isFallback }.sortedBy { it.fallbackOrder }
        val ordered = (primary + fallbacks).mapNotNull { cfg ->
            val key = keyStorage.getApiKey(cfg.id)
            if (key.isNullOrBlank()) null else cfg to key
        }
        return aiGateway.completeWithFallback(ordered, systemPrompt, userPrompt, temperature, maxTokens)
    }

    fun getPrimaryProvider(): AiProviderConfig? = _providers.value.firstOrNull { it.isPrimary }

    companion object {
        private const val PREFS_NAME = "jobpilot_ai_providers"
        private const val KEY_PROVIDERS = "providers_json"
    }
}
