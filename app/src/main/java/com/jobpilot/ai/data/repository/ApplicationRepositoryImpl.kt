package com.jobpilot.ai.data.repository

import com.jobpilot.ai.data.local.dao.ApplicationDao
import com.jobpilot.ai.data.local.entity.ApplicationEntity
import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.ApplicationStats
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.repository.ApplicationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApplicationRepositoryImpl @Inject constructor(
    private val applicationDao: ApplicationDao
) : ApplicationRepository {

    override fun getAllApplications(): Flow<List<Application>> = applicationDao.getAllApplications().map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getApplicationsByStatus(status: String): Flow<List<Application>> = applicationDao.getApplicationsByStatus(status).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override suspend fun getApplicationById(id: String): Application? {
        val entity = applicationDao.getById(id)
        return entity?.let { entityToDomain(it) }
    }

    override suspend fun getApplicationByJobId(jobId: String): Application? {
        val entity = applicationDao.getByJobId(jobId)
        return entity?.let { entityToDomain(it) }
    }

    override suspend fun getApplicationBySourceJobId(sourceJobId: String, source: String): Application? {
        val entity = applicationDao.getBySourceJobId(sourceJobId, source)
        return entity?.let { entityToDomain(it) }
    }

    override suspend fun saveApplication(application: Application) {
        val entity = domainToEntity(application)
        applicationDao.insert(entity)
    }

    override suspend fun updateApplication(application: Application) {
        val entity = domainToEntity(application)
        applicationDao.update(entity)
    }

    override suspend fun updateApplicationStatus(id: String, status: String, interviewDate: Long, interviewDetails: String) {
        val entity = applicationDao.getById(id)
        entity?.let {
            val updated = it.copy(
                status = status,
                interviewDate = interviewDate,
                interviewDetails = interviewDetails,
                lastUpdated = System.currentTimeMillis()
            )
            applicationDao.update(updated)
        }
    }

    override fun getApplicationStats(): Flow<ApplicationStats> {
        return combine(
            flow { emit(applicationDao.getAppliedCount()) },
            flow { emit(applicationDao.getInterviewCount()) },
            flow { emit(applicationDao.getRejectedCount()) },
            flow { emit(applicationDao.getPendingCount()) },
            flow { emit(applicationDao.getNeedAttentionCount()) }
        ) { applied, interview, rejected, pending, needAttention ->
            ApplicationStats(
                applied = applied,
                interview = interview,
                rejected = rejected,
                pending = pending,
                needAttention = needAttention,
                total = applied + interview + rejected + pending + needAttention
            )
        }
    }

    override suspend fun isDuplicateApplication(job: Job): Boolean {
        return withContext(Dispatchers.IO) {
            val allApps = applicationDao.getAllApplicationsSync()
            checkDuplicate(job, allApps)
        }
    }

    private fun checkDuplicate(job: Job, existingApps: List<ApplicationEntity>): Boolean {
        val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
        val now = System.currentTimeMillis()
        val cutoff = now - thirtyDaysMs

        return existingApps.any { app ->
            // Only check non-rejected, non-need-attention applications
            val status = app.status.uppercase()
            if (status == "REJECTED" || status == "NEED_ATTENTION") return@any false

            // Same company (case insensitive)
            val sameCompany = app.company.equals(job.company, ignoreCase = true)
            // Same title (case insensitive, normalized)
            val sameTitle = app.jobTitle.lowercase().trim() == job.title.lowercase().trim()
            // Within 30 days
            val withinWindow = app.appliedDate >= cutoff

            sameCompany && sameTitle && withinWindow
        }
    }

    private fun entityToDomain(entity: ApplicationEntity): Application {
        return Application(
            id = entity.id,
            jobId = entity.jobId,
            jobTitle = entity.jobTitle,
            company = entity.company,
            companyLogoUrl = entity.companyLogoUrl,
            location = entity.location,
            salary = entity.salary,
            source = entity.source,
            sourceUrl = entity.sourceUrl,
            sourceJobId = entity.sourceJobId,
            status = entity.status,
            appliedDate = entity.appliedDate,
            interviewDate = entity.interviewDate,
            interviewDetails = entity.interviewDetails,
            resumeUsed = entity.resumeUsed,
            coverLetterUsed = entity.coverLetterUsed,
            matchScore = entity.matchScore,
            workdayJobId = entity.workdayJobId,
            notes = entity.notes,
            lastUpdated = entity.lastUpdated
        )
    }

    private fun domainToEntity(application: Application): ApplicationEntity {
        return ApplicationEntity(
            id = application.id,
            jobId = application.jobId,
            jobTitle = application.jobTitle,
            company = application.company,
            companyLogoUrl = application.companyLogoUrl,
            location = application.location,
            salary = application.salary,
            source = application.source,
            sourceUrl = application.sourceUrl,
            sourceJobId = application.sourceJobId,
            status = application.status,
            appliedDate = application.appliedDate,
            interviewDate = application.interviewDate,
            interviewDetails = application.interviewDetails,
            resumeUsed = application.resumeUsed,
            coverLetterUsed = application.coverLetterUsed,
            matchScore = application.matchScore,
            workdayJobId = application.workdayJobId,
            notes = application.notes,
            lastUpdated = application.lastUpdated
        )
    }
}