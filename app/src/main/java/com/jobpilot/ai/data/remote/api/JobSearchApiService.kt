package com.jobpilot.ai.data.remote.api

import com.jobpilot.ai.data.remote.model.JobDetailResponse
import com.jobpilot.ai.data.remote.model.JobSearchRequest
import com.jobpilot.ai.data.remote.model.JobSearchResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface JobSearchApiService {
    @POST("jobs/search")
    suspend fun searchJobs(@Body request: JobSearchRequest): JobSearchResponse

    @GET("jobs/detail")
    suspend fun getJobDetail(@Query("id") id: String, @Query("source") source: String): JobDetailResponse

    @GET("jobs/sources")
    suspend fun getSupportedSources(): List<String>
}