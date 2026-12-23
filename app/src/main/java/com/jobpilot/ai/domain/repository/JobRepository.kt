package com.jobpilot.ai.domain.repository

import com.jobpilot.ai.domain.model.Job
import kotlinx.coroutines.flow.Flow

interface JobRepository {
    fun getAllJobs(): Flow<List<Job>>
    fun getSavedJobs(): Flow<List<Job>>
    fun getAppliedJobs(): Flow<List<Job>>
    fun getJobsBySource(source: String): Flow<List<Job>>
    fun getJobsByMinMatchScore(minScore: Int): Flow<List<Job>>
    fun searchJobs(query: String): Flow<List<Job>>
    fun getJobsByLocation(location: String): Flow<List<Job>>
    suspend fun refreshJobs(keywords: List<String>, locations: List<String>, sources: List<String>): Int
    suspend fun updateJobMatchScore(jobId: String, score: Int)
    suspend fun updateJobApplicationStatus(jobId: String, applied: Boolean, applicationId: String, status: String)
    suspend fun updateJobSavedStatus(jobId: String, saved: Boolean)
    suspend fun scoreJobMatch(job: Job, profile: com.jobpilot.ai.domain.model.Profile): Int
}