package com.jobpilot.ai.domain.usecase

import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.repository.JobRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SearchJobsUseCase @Inject constructor(
    private val repository: JobRepository
) {
    operator suspend fun invoke(keywords: List<String>, locations: List<String>, sources: List<String>): Int {
        return repository.refreshJobs(keywords, locations, sources)
    }
}

class GetJobsUseCase @Inject constructor(
    private val repository: JobRepository
) {
    fun getAllJobs(): Flow<List<Job>> = repository.getAllJobs()
    fun getSavedJobs(): Flow<List<Job>> = repository.getSavedJobs()
    fun getAppliedJobs(): Flow<List<Job>> = repository.getAppliedJobs()
    fun getJobsBySource(source: String): Flow<List<Job>> = repository.getJobsBySource(source)
    fun getJobsByMinMatchScore(minScore: Int): Flow<List<Job>> = repository.getJobsByMinMatchScore(minScore)
    fun searchJobs(query: String): Flow<List<Job>> = repository.searchJobs(query)
    fun getJobsByLocation(location: String): Flow<List<Job>> = repository.getJobsByLocation(location)
}

class SaveJobUseCase @Inject constructor(
    private val repository: JobRepository
) {
    operator suspend fun invoke(jobId: String, saved: Boolean) = repository.updateJobSavedStatus(jobId, saved)
}

class ApplyToJobUseCase @Inject constructor(
    private val repository: JobRepository
) {
    operator suspend fun invoke(jobId: String, applicationId: String, status: String) {
        repository.updateJobApplicationStatus(jobId, true, applicationId, status)
    }
}

class ScoreJobMatchUseCase @Inject constructor(
    private val repository: JobRepository
) {
    operator suspend fun invoke(job: Job, profile: Profile): Int {
        return repository.scoreJobMatch(job, profile)
    }
}