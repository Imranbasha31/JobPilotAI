package com.jobpilot.ai.data.repository

import com.jobpilot.ai.data.local.dao.JobDao
import com.jobpilot.ai.data.local.entity.JobEntity
import com.jobpilot.ai.data.local.entity.createJobId
import com.jobpilot.ai.data.remote.datasource.JobRemoteDataSource
import com.jobpilot.ai.data.remote.datasource.NimRemoteDataSource
import com.jobpilot.ai.data.remote.model.RemoteJob
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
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
    private val nimRemoteDataSource: NimRemoteDataSource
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
        // Use AI to score the job match
        return withContext(Dispatchers.IO) {
            try {
                val prompt = buildScoringPrompt(job, profile)
                val request = com.jobpilot.ai.data.remote.model.NimChatRequest(
                    messages = listOf(
                        com.jobpilot.ai.data.remote.model.NimMessage("system", "You are an expert job matching AI. Score the job match from 0-100 based on how well the candidate profile matches the job requirements. Return ONLY the numeric score."),
                        com.jobpilot.ai.data.remote.model.NimMessage("user", prompt)
                    ),
                    temperature = 0.1f,
                    max_tokens = 10
                )
                
                val result = nimRemoteDataSource.chatCompletion(request)
                when (result) {
                    is NimRemoteDataSource.Result.Success -> {
                        val content = result.data.choices.firstOrNull()?.message?.content?.trim() ?: "0"
                        content.toIntOrNull() ?: calculateBasicMatchScore(job, profile)
                    }
                    is NimRemoteDataSource.Result.Failure -> calculateBasicMatchScore(job, profile)
                }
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
        var score = 0
        
        // Skill match (40 points max)
        val jobSkills = (job.requirements + " " + job.description).lowercase().split(" ").toSet()
        val profileSkills = profile.skills.map { it.lowercase() }.toSet()
        var matchingCount = 0
        for (skill in jobSkills) {
            if (profileSkills.contains(skill)) matchingCount++
        }
        val skillScore = (matchingCount.toDouble() / (if (jobSkills.size > 0) jobSkills.size else 1) * 40).toInt()
        score += skillScore.coerceAtMost(40)
        
        // Location match (20 points max)
        val locationMatch = when {
            job.workMode.uppercase() == "REMOTE" && profile.openToRemote -> 20
            job.workMode.uppercase() == "HYBRID" && profile.openToHybrid -> 20
            job.workMode.uppercase() == "ON_SITE" && profile.openToOnSite -> 20
            profile.openToRelocate && job.location.contains(profile.preferredLocation, ignoreCase = true) -> 20
            job.location.contains(profile.preferredLocation, ignoreCase = true) -> 15
            else -> 5
        }
        score += locationMatch
        
        // Experience match (20 points max)
        val expMatch = when {
            job.title.lowercase().contains("junior") || job.title.lowercase().contains("fresher") -> 20
            job.title.lowercase().contains("senior") && profile.experienceYears >= 3 -> 20
            job.title.lowercase().contains("lead") && profile.experienceYears >= 5 -> 20
            else -> 15
        }
        score += expMatch
        
        // Salary match (10 points max)
        val expectedLpa = profile.expectedCtc.replace("LPA", "").replace("L", "").trim().toDoubleOrNull() ?: 4.0
        val jobMaxLpa = job.salaryMax / 100000.0
        val salaryMatch = if (jobMaxLpa >= expectedLpa * 0.8) 10 else 5
        score += salaryMatch
        
        // Work mode preference (10 points max)
        val workModeMatch = when {
            job.workMode.uppercase() == "REMOTE" && profile.openToRemote -> 10
            job.workMode.uppercase() == "HYBRID" && profile.openToHybrid -> 10
            job.workMode.uppercase() == "ON_SITE" && profile.openToOnSite -> 10
            else -> 5
        }
        score += workModeMatch
        
        return score.coerceAtMost(100).coerceAtLeast(0)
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