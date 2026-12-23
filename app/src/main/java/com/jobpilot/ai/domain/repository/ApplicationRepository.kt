package com.jobpilot.ai.domain.repository

import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.ApplicationStats
import com.jobpilot.ai.domain.model.Job
import kotlinx.coroutines.flow.Flow

interface ApplicationRepository {
    fun getAllApplications(): Flow<List<Application>>
    fun getApplicationsByStatus(status: String): Flow<List<Application>>
    suspend fun getApplicationById(id: String): Application?
    suspend fun getApplicationByJobId(jobId: String): Application?
    suspend fun getApplicationBySourceJobId(sourceJobId: String, source: String): Application?
    suspend fun saveApplication(application: Application)
    suspend fun updateApplication(application: Application)
    suspend fun updateApplicationStatus(id: String, status: String, interviewDate: Long, interviewDetails: String)
    fun getApplicationStats(): Flow<ApplicationStats>
    
    /**
     * Check if a job is a duplicate application
     * Rule: Same company + title within 30 days (excluding REJECTED and NEED_ATTENTION)
     */
    suspend fun isDuplicateApplication(job: Job): Boolean
}