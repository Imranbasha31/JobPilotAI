package com.jobpilot.ai.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AiProviderType(
    val displayName: String,
    val subtitle: String,
    val defaultOpenAiUrl: String,
    val defaultAnthropicUrl: String,
    val defaultModel: String,
    val supportsAnthropic: Boolean,
    val supportsOpenAi: Boolean
) {
    ANTHROPIC(
        displayName = "Anthropic",
        subtitle = "Claude models",
        defaultOpenAiUrl = "",
        defaultAnthropicUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-sonnet-latest",
        supportsAnthropic = true,
        supportsOpenAi = false
    ),
    OPENAI(
        displayName = "OpenAI",
        subtitle = "GPT models",
        defaultOpenAiUrl = "https://api.openai.com/v1",
        defaultAnthropicUrl = "",
        defaultModel = "gpt-4o-mini",
        supportsAnthropic = false,
        supportsOpenAi = true
    ),
    GEMINI(
        displayName = "Google Gemini",
        subtitle = "Gemini models via OpenAI-compatible API",
        defaultOpenAiUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultAnthropicUrl = "",
        defaultModel = "gemini-2.0-flash",
        supportsAnthropic = false,
        supportsOpenAi = true
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        subtitle = "Multi-provider model router",
        defaultOpenAiUrl = "https://openrouter.ai/api/v1",
        defaultAnthropicUrl = "",
        defaultModel = "openai/gpt-4o-mini",
        supportsAnthropic = false,
        supportsOpenAi = true
    ),
    NVIDIA_NIM(
        displayName = "NVIDIA NIM",
        subtitle = "Llama & Nemotron NIM endpoints",
        defaultOpenAiUrl = "https://integrate.api.nvidia.com/v1",
        defaultAnthropicUrl = "",
        defaultModel = "meta/llama-3.1-8b-instruct",
        supportsAnthropic = false,
        supportsOpenAi = true
    ),
    GROQ(
        displayName = "Groq",
        subtitle = "Ultra-fast LPU inference",
        defaultOpenAiUrl = "https://api.groq.com/openai/v1",
        defaultAnthropicUrl = "",
        defaultModel = "llama-3.1-8b-instant",
        supportsAnthropic = false,
        supportsOpenAi = true
    ),
    CUSTOM(
        displayName = "Another service",
        subtitle = "Custom OpenAI or Anthropic compatible endpoint",
        defaultOpenAiUrl = "",
        defaultAnthropicUrl = "",
        defaultModel = "",
        supportsAnthropic = true,
        supportsOpenAi = true
    )
}

@Serializable
enum class ConnectionStatus {
    UNTESTED,
    TESTING,
    CONNECTED,
    FAILED
}

@Serializable
data class AiProviderConfig(
    val id: String,
    val providerType: AiProviderType,
    val name: String,
    val modelName: String,
    val openAiBaseUrl: String = "",
    val anthropicBaseUrl: String = "",
    val isPrimary: Boolean = false,
    val isFallback: Boolean = false,
    val fallbackOrder: Int = 0,
    val lastStatus: ConnectionStatus = ConnectionStatus.UNTESTED,
    val lastError: String = "",
    val hasApiKey: Boolean = false
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L
)

data class AiCompletionResult(
    val content: String,
    val providerName: String,
    val modelName: String
)
