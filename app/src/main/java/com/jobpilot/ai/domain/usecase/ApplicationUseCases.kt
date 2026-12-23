package com.jobpilot.ai.domain.usecase

import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.ApplicationStats
import com.jobpilot.ai.domain.repository.ApplicationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetApplicationsUseCase @Inject constructor(
    private val repository: ApplicationRepository
) {
    fun getAllApplications(): Flow<List<Application>> = repository.getAllApplications()
    fun getApplicationsByStatus(status: String): Flow<List<Application>> = repository.getApplicationsByStatus(status)
    suspend fun getById(id: String): Application? = repository.getApplicationById(id)
    suspend fun getByJobId(jobId: String): Application? = repository.getApplicationByJobId(jobId)
    suspend fun getBySourceJobId(sourceJobId: String, source: String): Application? = repository.getApplicationBySourceJobId(sourceJobId, source)
}

class UpdateApplicationStatusUseCase @Inject constructor(
    private val repository: ApplicationRepository
) {
    operator suspend fun invoke(id: String, status: String, interviewDate: Long = 0, interviewDetails: String = "") {
        repository.updateApplicationStatus(id, status, interviewDate, interviewDetails)
    }
}

class GetApplicationStatsUseCase @Inject constructor(
    private val repository: ApplicationRepository
) {
    operator fun invoke(): Flow<ApplicationStats> = repository.getApplicationStats()
}