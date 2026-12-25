package com.jobpilot.ai.data.repository

import com.jobpilot.ai.data.local.dao.JobDao
import com.jobpilot.ai.data.local.entity.JobEntity
import com.jobpilot.ai.data.local.entity.createJobId
import com.jobpilot.ai.data.remote.datasource.JobRemoteDataSource
import com.jobpilot.ai.data.remote.datasource.NimRemoteDataSource
import com.jobpilot.ai.data.remote.model.RemoteJob
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.prompt.AgentTrainingSpec
import com.jobpilot.ai.domain.repository.JobRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobRepositoryImpl @Inject constructor(
    private val jobDao: JobDao,
    private val jobRemoteDataSource: JobRemoteDataSource,
    private val nimRemoteDataSource: NimRemoteDataSource,
    private val aiProviderRepository: AiProviderRepository
) : JobRepository {

    override fun getAllJobs(): Flow<List<Job>> = jobDao.getAllJobs().map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getSavedJobs(): Flow<List<Job>> = jobDao.getSavedJobs().map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getAppliedJobs(): Flow<List<Job>> = jobDao.getAppliedJobs().map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getJobsBySource(source: String): Flow<List<Job>> = jobDao.getJobsBySource(source).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getJobsByMinMatchScore(minScore: Int): Flow<List<Job>> = jobDao.getJobsByMinMatchScore(minScore).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun searchJobs(query: String): Flow<List<Job>> = jobDao.searchJobs("%$query%").map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getJobsByLocation(location: String): Flow<List<Job>> = jobDao.getJobsByLocation("%$location%").map { entities ->
        entities.map { entityToDomain(it) }
    }

    override suspend fun refreshJobs(keywords: List<String>, locations: List<String>, sources: List<String>): Int {
        var totalNewJobs = 0
        
        for (source in sources) {
            for (keyword in keywords) {
                for (location in locations) {
                    val request = com.jobpilot.ai.data.remote.model.JobSearchRequest(
                        query = keyword,
                        location = location,
                        page = 1,
                        pageSize = 20
                    )
                    
                    val result = jobRemoteDataSource.searchJobs(request)
                    
                    when (result) {
                        is JobRemoteDataSource.Result.Success -> {
                            val jobs = result.data.jobs.map { remoteToEntity(it, source) }
                            jobDao.insertAll(jobs)
                            totalNewJobs += jobs.size
                        }
                        is JobRemoteDataSource.Result.Failure -> {
                            // Fallback to mock data for development
                            if (source == "naukri" || source == "indeed" || source == "linkedin" || source == "workday" || source == "foundit") {
                                val mockJobs = jobRemoteDataSource.getMockJobs(keyword, location)
                                    .filter { it.source == source }
                                    .map { remoteToEntity(it, source) }
                                jobDao.insertAll(mockJobs)
                                totalNewJobs += mockJobs.size
                            }
                        }
                    }
                }
            }
        }
        
        return totalNewJobs
    }

    override suspend fun updateJobMatchScore(jobId: String, score: Int) {
        jobDao.updateMatchScore(jobId, score)
    }

    override suspend fun updateJobApplicationStatus(jobId: String, applied: Boolean, applicationId: String, status: String) {
        jobDao.updateApplicationStatus(jobId, applied, applicationId, status, System.currentTimeMillis())
    }

    override suspend fun updateJobSavedStatus(jobId: String, saved: Boolean) {
        jobDao.updateSavedStatus(jobId, saved)
    }

    override suspend fun scoreJobMatch(job: Job, profile: Profile): Int {
        // Use active AI provider (with fallback) to score the job match
        return withContext(Dispatchers.IO) {
            try {
                val prompt = buildScoringPrompt(job, profile)
                val system = "You are an expert job matching AI. Score the job match from 0-100 based on how well the candidate profile matches the job requirements. Return ONLY the numeric score."
                val aiResult = aiProviderRepository.generateWithFallback(
                    systemPrompt = system,
                    userPrompt = prompt,
                    temperature = 0.1f,
                    maxTokens = 10
                )
                aiResult.getOrNull()?.content?.filter { it.isDigit() }?.toIntOrNull()?.coerceIn(0, 100)
                    ?: calculateBasicMatchScore(job, profile)
            } catch (e: Exception) {
                calculateBasicMatchScore(job, profile)
            }
        }
    }

    private fun buildScoringPrompt(job: Job, profile: Profile): String {
        return """
            Job: ${job.title} at ${job.company}
            Location: ${job.location}
            Work Mode: ${job.workMode}
            Salary: ${job.salaryRange}
            Description: ${job.description}
            Requirements: ${job.requirements}
            
            Candidate Profile:
            Name: ${profile.fullName}
            Target Role: ${profile.targetRole}
            Preferred Location: ${profile.preferredLocation}
            Open to Remote: ${profile.openToRemote}
            Open to Hybrid: ${profile.openToHybrid}
            Open to On-site: ${profile.openToOnSite}
            Open to Relocate: ${profile.openToRelocate}
            Experience: ${profile.experienceYears} years (${profile.relevantExperienceYears} relevant)
            Skills: ${profile.skills.joinToString(", ")}
            Education: ${profile.education}
            Expected CTC: ${profile.expectedCtc}
            Notice Period: ${profile.noticePeriod}
            
            Score this match from 0-100. Consider: skill match, location preference, experience level, salary expectations, work mode preference.
            Return ONLY the numeric score.
        """.trimIndent()
    }

    private fun calculateBasicMatchScore(job: Job, profile: Profile): Int {
        return AgentTrainingSpec.computeWeightedScore(job, profile)
    }

    private fun entityToDomain(entity: JobEntity): Job {
        return Job(
            id = entity.id,
            title = entity.title,
            company = entity.company,
            companyLogoUrl = entity.companyLogoUrl,
            location = entity.location,
            salaryMin = entity.salaryMin,
            salaryMax = entity.salaryMax,
            salaryCurrency = entity.salaryCurrency,
            jobType = entity.jobType,
            workMode = entity.workMode,
            description = entity.description,
            requirements = entity.requirements,
            source = entity.source,
            sourceUrl = entity.sourceUrl,
            sourceJobId = entity.sourceJobId,
            postedDate = entity.postedDate,
            matchScore = entity.matchScore,
            isApplied = entity.isApplied,
            isSaved = entity.isSaved,
            applicationId = entity.applicationId,
            applicationStatus = entity.applicationStatus,
            appliedDate = entity.appliedDate,
            interviewDate = entity.interviewDate,
            notes = entity.notes
        )
    }

    private fun remoteToEntity(remote: RemoteJob, source: String): JobEntity {
        return JobEntity(
            id = createJobId(source, remote.sourceJobId),
            title = remote.title,
            company = remote.company,
            companyLogoUrl = remote.companyLogoUrl,
            location = remote.location,
            salaryMin = remote.salaryMin,
            salaryMax = remote.salaryMax,
            salaryCurrency = remote.salaryCurrency,
            jobType = remote.jobType,
            workMode = remote.workMode,
            description = remote.description,
            requirements = remote.requirements,
            source = source,
            sourceUrl = remote.sourceUrl,
            sourceJobId = remote.sourceJobId,
            postedDate = remote.postedDate,
            scrapedDate = System.currentTimeMillis(),
            matchScore = 0,
            isApplied = false,
            isSaved = false
        )
    }
}