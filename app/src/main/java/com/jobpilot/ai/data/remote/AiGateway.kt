package com.jobpilot.ai.data.remote

import com.jobpilot.ai.domain.model.AiCompletionResult
import com.jobpilot.ai.domain.model.AiProviderConfig
import com.jobpilot.ai.domain.model.ConnectionTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unified HTTP gateway supporting OpenAI-compatible and Anthropic-compatible AI endpoints.
 */
@Singleton
class AiGateway @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(config: AiProviderConfig, apiKey: String): ConnectionTestResult {
        if (apiKey.isBlank()) {
            return ConnectionTestResult(false, "API key is required")
        }
        if (config.openAiBaseUrl.isBlank() && config.anthropicBaseUrl.isBlank()) {
            return ConnectionTestResult(false, "Enter an OpenAI-style or Anthropic-style base URL")
        }
        val start = System.currentTimeMillis()
        val result = completeWithProvider(
            config = config,
            apiKey = apiKey,
            systemPrompt = "You are a connectivity check.",
            userPrompt = "Reply with OK.",
            temperature = 0.0f,
            maxTokens = 8
        )
        val latency = System.currentTimeMillis() - start
        return result.fold(
            onSuccess = {
                ConnectionTestResult(
                    success = true,
                    message = "Connected (${latency}ms) • Model: ${it.modelName}",
                    latencyMs = latency
                )
            },
            onFailure = { err ->
                ConnectionTestResult(
                    success = false,
                    message = err.message ?: "Connection failed",
                    latencyMs = latency
                )
            }
        )
    }

    suspend fun completeWithFallback(
        orderedProviders: List<Pair<AiProviderConfig, String>>,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float = 0.3f,
        maxTokens: Int = 512
    ): Result<AiCompletionResult> {
        if (orderedProviders.isEmpty()) {
            return Result.failure(IllegalStateException("No configured AI provider with an API key"))
        }
        var lastError: Throwable? = null
        for ((provider, key) in orderedProviders) {
            if (key.isBlank()) continue
            val res = completeWithProvider(provider, key, systemPrompt, userPrompt, temperature, maxTokens)
            if (res.isSuccess) return res
            lastError = res.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("All AI providers failed"))
    }

    suspend fun completeWithProvider(
        config: AiProviderConfig,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float = 0.3f,
        maxTokens: Int = 512
    ): Result<AiCompletionResult> = withContext(Dispatchers.IO) {
        try {
            val useAnthropic = config.anthropicBaseUrl.isNotBlank() && config.openAiBaseUrl.isBlank()
            val model = config.modelName.ifBlank { config.providerType.defaultModel }
                .ifBlank { if (useAnthropic) "claude-3-5-sonnet-latest" else "gpt-4o-mini" }

            if (useAnthropic) {
                callAnthropicEndpoint(config.anthropicBaseUrl, apiKey, config.name, model, systemPrompt, userPrompt, temperature, maxTokens)
            } else if (config.openAiBaseUrl.isNotBlank()) {
                callOpenAiEndpoint(config.openAiBaseUrl, apiKey, config.name, model, systemPrompt, userPrompt, temperature, maxTokens)
            } else if (config.anthropicBaseUrl.isNotBlank()) {
                callAnthropicEndpoint(config.anthropicBaseUrl, apiKey, config.name, model, systemPrompt, userPrompt, temperature, maxTokens)
            } else {
                Result.failure(IllegalArgumentException("No endpoint URL configured for ${config.name}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun callOpenAiEndpoint(
        baseUrl: String,
        apiKey: String,
        providerName: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float,
        maxTokens: Int
    ): Result<AiCompletionResult> {
        val normalized = baseUrl.trimEnd('/')
        val url = if (normalized.endsWith("/chat/completions")) normalized else "$normalized/chat/completions"

        val messages = JSONArray().apply {
            if (systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", temperature.toDouble())
            .put("max_tokens", maxTokens)

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("HTTP ${response.code}: ${extractErrorMessage(bodyStr, response.message)}"))
            }
            val json = JSONObject(bodyStr)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                .orEmpty()
            if (content.isBlank()) {
                return Result.failure(IllegalStateException("Empty response from $providerName"))
            }
            return Result.success(AiCompletionResult(content, providerName, model))
        }
    }

    private fun callAnthropicEndpoint(
        baseUrl: String,
        apiKey: String,
        providerName: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float,
        maxTokens: Int
    ): Result<AiCompletionResult> {
        val normalized = baseUrl.trimEnd('/')
        val url = if (normalized.endsWith("/messages")) normalized else "$normalized/messages"

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject()
            .put("model", model)
            .put("max_tokens", maxTokens)
            .put("temperature", temperature.toDouble())
            .put("messages", messages)
            .apply {
                if (systemPrompt.isNotBlank()) put("system", systemPrompt)
            }

        val request = Request.Builder()
            .url(url)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("HTTP ${response.code}: ${extractErrorMessage(bodyStr, response.message)}"))
            }
            val json = JSONObject(bodyStr)
            val content = json.optJSONArray("content")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()
                .orEmpty()
            if (content.isBlank()) {
                return Result.failure(IllegalStateException("Empty response from $providerName"))
            }
            return Result.success(AiCompletionResult(content, providerName, model))
        }
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        return try {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: fallback
        } catch (_: Exception) {
            body.take(140).ifBlank { fallback }
        }
    }
}
