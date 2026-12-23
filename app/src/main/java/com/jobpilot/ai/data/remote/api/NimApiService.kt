package com.jobpilot.ai.data.remote.api

import com.jobpilot.ai.data.remote.model.NimChatRequest
import com.jobpilot.ai.data.remote.model.NimChatResponse
import com.jobpilot.ai.data.remote.model.NimModelsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

interface NimApiService {
    @Headers(
        "Content-Type: application/json",
        "Accept: application/json"
    )
    @POST("chat/completions")
    suspend fun chatCompletion(@Body request: NimChatRequest): NimChatResponse

    @GET("models")
    suspend fun listModels(): NimModelsResponse
}