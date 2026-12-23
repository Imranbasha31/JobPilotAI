package com.jobpilot.ai.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class NimChatRequest(
    val model: String = "meta/llama-3.1-8b-instruct",
    val messages: List<NimMessage>,
    val temperature: Float = 0.3f,
    val max_tokens: Int = 2048,
    val top_p: Float = 0.9f,
    val stream: Boolean = false
)

@Serializable
data class NimMessage(
    val role: String,
    val content: String
)

@Serializable
data class NimChatResponse(
    val id: String = "",
    @SerialName("object") val objectType: String = "",
    val created: Long = 0,
    val model: String = "",
    val choices: List<NimChoice> = emptyList(),
    val usage: NimUsage? = null
)

@Serializable
data class NimChoice(
    val index: Int = 0,
    val message: NimMessage? = null,
    val delta: NimMessage? = null,
    val finish_reason: String = ""
)

@Serializable
data class NimUsage(
    val prompt_tokens: Int = 0,
    val completion_tokens: Int = 0,
    val total_tokens: Int = 0
)

@Serializable
data class NimModelsResponse(
    val data: List<NimModel> = emptyList()
)

@Serializable
data class NimModel(
    val id: String = "",
    @SerialName("object") val objectType: String = "",
    val owned_by: String = ""
)