package com.jobpilot.ai.data.remote.datasource

import com.jobpilot.ai.data.remote.api.NimApiService
import com.jobpilot.ai.data.remote.model.NimChatRequest
import com.jobpilot.ai.data.remote.model.NimChatResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NimRemoteDataSource(private val apiService: NimApiService) {

    suspend fun chatCompletion(request: NimChatRequest): Result<NimChatResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.chatCompletion(request)
                Result.Success(response)
            } catch (e: Exception) {
                Result.Failure(e)
            }
        }
    }

    sealed class Result<out T> {
        data class Success<out T>(val data: T) : Result<T>()
        data class Failure(val exception: Exception) : Result<Nothing>()
    }
}