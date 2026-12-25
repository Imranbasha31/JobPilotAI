package com.jobpilot.ai.domain.usecase

import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.repository.AgentLogRepository
import com.jobpilot.ai.domain.repository.ApplicationRepository
import com.jobpilot.ai.domain.repository.JobRepository
import com.jobpilot.ai.domain.repository.ProfileRepository
import com.jobpilot.ai.util.AgentController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

class LogAgentActionUseCase @Inject constructor(
    private val repository: AgentLogRepository
) {
    operator suspend fun invoke(log: AgentLog) = repository.logAction(log)
    suspend fun logActions(logs: List<AgentLog>) = repository.logActions(logs)
}

class GetAgentLogsUseCase @Inject constructor(
    private val repository: AgentLogRepository
) {
    fun getLogsBySession(sessionId: String): Flow<List<AgentLog>> = repository.getLogsBySession(sessionId)
    fun getRecentLogs(limit: Int): Flow<List<AgentLog>> = repository.getRecentLogs(limit)
    fun getLogsByJob(jobId: String): Flow<List<AgentLog>> = repository.getLogsByJob(jobId)
}

class StartAutoApplyUseCase @Inject constructor(
    private val jobRepository: JobRepository,
    private val profileRepository: ProfileRepository,
    private val applicationRepository: ApplicationRepository,
    private val agentLogRepository: AgentLogRepository
) {
    private var job: AgentController? = null
    private var isRunning = false

    operator fun invoke(
        config: AutoApplyConfig,
        scope: CoroutineScope,
        onProgress: (Int, Int, String) -> Unit,
        onLog: (String, String, String) -> Unit,
        onComplete: (Int, Int) -> Unit
    ) {
        if (isRunning) return
        isRunning = true

        scope.launch(Dispatchers.IO) {
            try {
                val profile = profileRepository.getProfileOnce() ?: return@launch
                val sessionId = createSessionId()

                // Log start
                agentLogRepository.logAction(AgentLog(
                    id = 0,
                    sessionId = sessionId,
                    timestamp = System.currentTimeMillis(),
                    action = "AUTO_APPLY_STARTED",
                    details = "Starting auto-apply with config: ${config.maxApplications} jobs, sources: ${config.enabledSources.joinToString()}",
                    status = "INFO",
                    jobId = "",
                    url = "",
                    screenshotPath = ""
                ))

                var appliedCount = 0
                var failedCount = 0

                for (source in config.enabledSources) {
                    if (!isRunning) break
                    if (appliedCount >= config.maxApplications) break

                    val sourceLimit = config.maxApplications / config.enabledSources.size
                    var sourceApplied = 0

                    // Search jobs for this source
                    val searchResults = jobRepository.refreshJobs(config.keywords, config.locations, listOf(source))
                    // Note: In real implementation, this would be a proper search call
                    
                    // Get jobs from local DB for this source
                    val jobs = jobRepository.getJobsBySource(source).first()
                    
                    for (jobItem in jobs) {
                        if (!isRunning) break
                        if (appliedCount >= config.maxApplications) break
                        if (sourceApplied >= sourceLimit) break
                        if (jobItem.isApplied) continue
                        if (jobItem.matchScore < config.minMatchScore) continue

                        // Score the job match
                        val score = jobRepository.scoreJobMatch(jobItem, profile)
                        if (score < config.minMatchScore) continue

                        // Update match score
                        jobRepository.updateJobMatchScore(jobItem.id, score)

                        // Log action
                        agentLogRepository.logAction(AgentLog(
                            id = 0,
                            sessionId = sessionId,
                            timestamp = System.currentTimeMillis(),
                            action = "ATTEMPTING_APPLY",
                            details = "Attempting to apply to ${jobItem.title} at ${jobItem.company}",
                            status = "INFO",
                            jobId = jobItem.id,
                            url = jobItem.sourceUrl,
                            screenshotPath = ""
                        ))

                        onProgress(appliedCount + 1, config.maxApplications, "${jobItem.title} at ${jobItem.company}")

                        // Simulate application process
                        val success = simulateApplication(jobItem, profile, sessionId, onLog)
                        
                        if (success) {
                            val applicationId = "app_${System.currentTimeMillis()}"
                            jobRepository.updateJobApplicationStatus(jobItem.id, true, applicationId, "APPLIED")
                            appliedCount++
                            sourceApplied++
                            
                            agentLogRepository.logAction(AgentLog(
                                id = 0,
                                sessionId = sessionId,
                                timestamp = System.currentTimeMillis(),
                                action = "APPLY_SUCCESS",
                                details = "Successfully applied to ${jobItem.title} at ${jobItem.company}",
                                status = "SUCCESS",
                                jobId = jobItem.id,
                                url = jobItem.sourceUrl,
                                screenshotPath = ""
                            ))
                        } else {
                            failedCount++
                            agentLogRepository.logAction(AgentLog(
                                id = 0,
                                sessionId = sessionId,
                                timestamp = System.currentTimeMillis(),
                                action = "APPLY_FAILED",
                                details = "Failed to apply to ${jobItem.title} at ${jobItem.company}",
                                status = "ERROR",
                                jobId = jobItem.id,
                                url = jobItem.sourceUrl,
                                screenshotPath = ""
                            ))
                        }

                        // Delay between applications
                        kotlinx.coroutines.delay(config.minMatchScore.toLong() * 10) // Using minMatchScore as proxy for delay config
                    }
                }

                // Log completion
                agentLogRepository.logAction(AgentLog(
                    id = 0,
                    sessionId = sessionId,
                    timestamp = System.currentTimeMillis(),
                    action = "AUTO_APPLY_COMPLETED",
                    details = "Auto-apply completed. Applied: $appliedCount, Failed: $failedCount",
                    status = "SUCCESS",
                    jobId = "",
                    url = "",
                    screenshotPath = ""
                ))

                onComplete(appliedCount, failedCount)

            } catch (e: Exception) {
                agentLogRepository.logAction(AgentLog(
                    id = 0,
                    sessionId = "error",
                    timestamp = System.currentTimeMillis(),
                    action = "AUTO_APPLY_ERROR",
                    details = "Auto-apply error: ${e.message}",
                    status = "ERROR",
                    jobId = "",
                    url = "",
                    screenshotPath = ""
                ))
                onComplete(0, 0)
            } finally {
                isRunning = false
            }
        }
    }

    private fun simulateApplication(
        jobItem: Job,
        profile: Profile,
        sessionId: String,
        onLog: (String, String, String) -> Unit
    ): Boolean {
        // Simulate the application steps
        val steps = listOf(
            "Navigating to job page",
            "Clicking Apply button",
            "Filling personal details",
            "Uploading resume",
            "Filling expected CTC: ${profile.expectedCtc}",
            "Filling notice period: ${profile.noticePeriod}",
            "Answering screening questions",
            "Submitting application"
        )

        for (step in steps) {
            if (!isRunning) return false
            onLog(sessionId, step, "INFO")
            Thread.sleep(500) // Simulate work
        }

        // Simulate 90% success rate
        return Math.random() > 0.1
    }

    fun stop() {
        isRunning = false
    }

    fun isActive(): Boolean = isRunning

    companion object {
        fun createSessionId(): String = "session_${System.currentTimeMillis()}"
    }
}