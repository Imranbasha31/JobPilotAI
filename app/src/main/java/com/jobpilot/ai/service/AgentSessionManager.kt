package com.jobpilot.ai.service

import android.content.Context
import android.net.Uri
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.model.AgentPhase
import com.jobpilot.ai.domain.model.AgentSessionState
import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.model.InterventionDecision
import com.jobpilot.ai.domain.model.InterventionRequest
import com.jobpilot.ai.domain.model.InterventionType
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.model.SixHourReport
import com.jobpilot.ai.domain.prompt.AgentTrainingSpec
import com.jobpilot.ai.domain.repository.AgentLogRepository
import com.jobpilot.ai.domain.repository.ApplicationRepository
import com.jobpilot.ai.domain.repository.JobRepository
import com.jobpilot.ai.domain.repository.ProfileRepository
import com.jobpilot.ai.util.AntiDetectionUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates the interactive automated job application workflow, duplicate detection,
 * AI cover letter generation, user intervention (CAPTCHA/OTP/login), 6-hour reports,
 * and session recovery.
 */
@Singleton
class AgentSessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    val webViewManager: AgentWebViewManager,
    private val jobRepository: JobRepository,
    private val profileRepository: ProfileRepository,
    private val applicationRepository: ApplicationRepository,
    private val agentLogRepository: AgentLogRepository,
    private val aiProviderRepository: AiProviderRepository
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(restoreSessionState())
    val state: StateFlow<AgentSessionState> = _state.asStateFlow()

    private var activeRunJob: CoroutineJob? = null
    private var interventionDeferred: CompletableDeferred<InterventionDecision>? = null
    private var isPausedFlag = false
    private var lastConfig: AutoApplyConfig = AutoApplyConfig(maxApplications = 25)

    private fun restoreSessionState(): AgentSessionState {
        val raw = prefs.getString(KEY_STATE, null) ?: return AgentSessionState()
        return try {
            val restored = json.decodeFromString<AgentSessionState>(raw)
            // If app was killed mid-run, surface as PAUSED so user can resume cleanly
            if (restored.phase == AgentPhase.RUNNING || restored.phase == AgentPhase.LOADING) {
                restored.copy(
                    phase = AgentPhase.PAUSED,
                    currentAction = "Session recovered — tap Resume to continue",
                    intervention = null
                )
            } else {
                restored.copy(intervention = null)
            }
        } catch (_: Exception) {
            AgentSessionState()
        }
    }

    private fun persistState(newState: AgentSessionState) {
        _state.value = newState
        try {
            prefs.edit().putString(KEY_STATE, json.encodeToString(newState)).apply()
        } catch (_: Exception) {
        }
    }

    private fun updateState(transform: (AgentSessionState) -> AgentSessionState) {
        persistState(transform(_state.value).copy(lastUpdatedAt = System.currentTimeMillis()))
    }

    fun startSession(config: AutoApplyConfig = AutoApplyConfig(maxApplications = 25)) {
        if (activeRunJob?.isActive == true) return
        lastConfig = config
        isPausedFlag = false

        activeRunJob = managerScope.launch {
            val sessionId = "session_${System.currentTimeMillis()}"
            val targetCount = config.maxApplications.coerceIn(1, 30)

            updateState {
                it.copy(
                    sessionId = sessionId,
                    phase = AgentPhase.LOADING,
                    currentTask = "Loading profile & searching matching jobs…",
                    currentAction = "Initializing AI agent",
                    aiSummary = "Preparing job search across ${config.enabledSources.joinToString(", ")}",
                    appliedCount = 0,
                    failedCount = 0,
                    pendingCount = 0,
                    skippedCount = 0,
                    totalTarget = targetCount,
                    progressPercent = 0,
                    intervention = null,
                    errorMessage = null
                )
            }

            try {
                val profile = profileRepository.getProfileOnce()
                if (profile == null) {
                    updateState {
                        it.copy(
                            phase = AgentPhase.ERROR,
                            errorMessage = "Profile not found. Open Profile Vault to save your details first."
                        )
                    }
                    return@launch
                }

                logEvent(sessionId, "SESSION_STARTED", "Target: $targetCount applications across ${config.enabledSources.joinToString()}", "INFO")

                // Refresh jobs from remote/mock sources
                updateState { it.copy(currentAction = "Searching job portals for ${profile.targetRole}…") }
                jobRepository.refreshJobs(config.keywords, config.locations, config.enabledSources)

                val allJobs = jobRepository.getAllJobs().first()
                val discoveredCount = allJobs.size
                val candidates = mutableListOf<Job>()
                var skippedDuplicates = 0
                var evaluatedCount = 0

                for (job in allJobs) {
                    if (job.isApplied) continue
                    evaluatedCount++
                    if (applicationRepository.isDuplicateApplication(job)) {
                        skippedDuplicates++
                        logEvent(sessionId, "SKIPPED_DUPLICATE", "Skipped duplicate: ${job.title} at ${job.company}", "WARNING", job.id, job.sourceUrl)
                        continue
                    }
                    val score = if (job.matchScore > 0) job.matchScore else jobRepository.scoreJobMatch(job, profile).also {
                        jobRepository.updateJobMatchScore(job.id, it)
                    }
                    if (score >= config.minMatchScore) {
                        candidates.add(job.copy(matchScore = score))
                    }
                }

                val queue = candidates.take(targetCount)
                if (queue.isEmpty()) {
                    val report = buildSixHourReport(sessionId, emptyList(), discoveredCount, evaluatedCount, 0, 0, 0, skippedDuplicates, targetCount)
                    updateState {
                        it.copy(
                            phase = AgentPhase.COMPLETED,
                            skippedCount = skippedDuplicates,
                            pendingCount = 0,
                            progressPercent = 100,
                            currentTask = "No new eligible jobs found",
                            currentAction = "All matching jobs were already applied or below ${config.minMatchScore}% match",
                            aiSummary = report.summaryText,
                            latestReport = report
                        )
                    }
                    return@launch
                }

                updateState {
                    it.copy(
                        phase = AgentPhase.RUNNING,
                        pendingCount = queue.size,
                        skippedCount = skippedDuplicates
                    )
                }

                val appliedJobs = mutableListOf<Job>()
                var applied = 0
                var unverified = 0
                var failed = 0

                for ((index, job) in queue.withIndex()) {
                    while (isPausedFlag) {
                        delay(500)
                    }

                    val domain = extractHost(job.sourceUrl)
                    updateState {
                        it.copy(
                            phase = AgentPhase.RUNNING,
                            currentWebsite = domain,
                            currentUrl = job.sourceUrl,
                            currentTask = "Applying (${index + 1}/${queue.size}): ${job.title} at ${job.company}",
                            currentAction = "Navigating to $domain…",
                            pendingCount = (queue.size - index).coerceAtLeast(0),
                            progressPercent = ((index * 100) / queue.size.coerceAtLeast(1))
                        )
                    }

                    logEvent(sessionId, "NAVIGATING", "Opening ${job.title} at ${job.company}", "INFO", job.id, job.sourceUrl)
                    val loaded = webViewManager.executeAction(
                        JSONObject().put("action", "navigate").put("url", job.sourceUrl).put("site", job.source)
                    )

                    if (!loaded) {
                        failed++
                        logEvent(sessionId, "LOAD_FAILED", "Could not load ${job.sourceUrl}", "ERROR", job.id, job.sourceUrl)
                        updateState {
                            it.copy(
                                failedCount = failed,
                                aiSummary = "Page failed to load for ${job.company}; moving to next job."
                            )
                        }
                        continue
                    }

                    // Check page content for login/CAPTCHA/OTP intervention
                    val pageSnapshot = webViewManager.getCleanPageForAI()
                    val detectedIntervention = detectIntervention(pageSnapshot, job)
                    if (detectedIntervention != null) {
                        val decision = requestUserIntervention(sessionId, detectedIntervention, job)
                        when (decision) {
                            InterventionDecision.SKIP -> {
                                skippedDuplicates++
                                updateState { it.copy(skippedCount = skippedDuplicates, intervention = null) }
                                logEvent(sessionId, "USER_SKIPPED", "Skipped ${job.title} at ${job.company}", "WARNING", job.id, job.sourceUrl)
                                continue
                            }
                            InterventionDecision.STOP -> {
                                break
                            }
                            InterventionDecision.RESUME -> {
                                updateState { it.copy(phase = AgentPhase.RUNNING, intervention = null, currentAction = "Resuming application…") }
                            }
                        }
                    }

                    // Generate tailored cover letter
                    updateState { it.copy(currentAction = "Generating tailored cover letter & filling form…") }
                    val coverLetter = generateCoverLetter(job, profile)

                    // Attempt smart form fill & apply click
                    webViewManager.executeAction(JSONObject().put("action", "click").put("selector", "Apply").put("site", job.source))
                    webViewManager.executeAction(JSONObject().put("action", "fill").put("selector", "Expected CTC").put("value", profile.expectedCtc).put("site", job.source))
                    webViewManager.executeAction(JSONObject().put("action", "fill").put("selector", "Notice period").put("value", profile.noticePeriod).put("site", job.source))

                    // Verify submission evidence on resulting page (Observe -> Verify -> Learn)
                    updateState { it.copy(currentAction = "Verifying submission evidence…") }
                    val postPage = AgentTrainingSpec.sanitizeUntrustedContent(webViewManager.getCleanPageForAI())
                    val hasConfirmation = listOf("submitted", "thank you", "application received", "confirmation", "applied")
                        .any { postPage.lowercase().contains(it) }

                    val finalStatus = if (hasConfirmation) "APPLIED" else "UNVERIFIED"
                    val appId = com.jobpilot.ai.data.local.entity.ApplicationEntity.createId()
                    val application = Application(
                        id = appId,
                        jobId = job.id,
                        jobTitle = job.title,
                        company = job.company,
                        companyLogoUrl = job.companyLogoUrl,
                        location = job.location,
                        salary = job.salaryRange,
                        source = job.source,
                        sourceUrl = job.sourceUrl,
                        sourceJobId = job.sourceJobId,
                        status = finalStatus,
                        appliedDate = System.currentTimeMillis(),
                        interviewDate = 0L,
                        interviewDetails = "",
                        resumeUsed = profile.resumeFileName.ifBlank { "Default Profile Resume" },
                        coverLetterUsed = coverLetter,
                        matchScore = job.matchScore,
                        workdayJobId = if (job.source.equals("workday", true)) job.sourceJobId else "",
                        notes = if (hasConfirmation) "Confirmed via JobPilot AI Agent" else "UNVERIFIED: No confirmation evidence observed on page",
                        lastUpdated = System.currentTimeMillis()
                    )
                    applicationRepository.saveApplication(application)
                    jobRepository.updateJobApplicationStatus(job.id, hasConfirmation, appId, finalStatus)

                    if (hasConfirmation) {
                        applied++
                        appliedJobs.add(job)
                        logEvent(sessionId, "APPLY_CONFIRMED", "Confirmed application: ${job.title} at ${job.company}", "SUCCESS", job.id, job.sourceUrl)
                    } else {
                        unverified++
                        logEvent(sessionId, "APPLY_UNVERIFIED", "No confirmation evidence for ${job.title} at ${job.company}; marked UNVERIFIED", "WARNING", job.id, job.sourceUrl)
                    }
                    val summary = summarizeAction(job, applied, queue.size, hasConfirmation)

                    updateState {
                        it.copy(
                            appliedCount = applied,
                            pendingCount = (queue.size - (index + 1)).coerceAtLeast(0),
                            progressPercent = (((index + 1) * 100) / queue.size.coerceAtLeast(1)),
                            aiSummary = summary
                        )
                    }

                    delay(AntiDetectionUtil.getRandomDelay(1500, 3000))
                }

                val report = buildSixHourReport(sessionId, appliedJobs, discoveredCount, evaluatedCount, candidates.size, unverified, failed, skippedDuplicates, targetCount)
                logEvent(sessionId, "REPORT_GENERATED", report.summaryText, "SUCCESS")

                updateState {
                    it.copy(
                        phase = AgentPhase.COMPLETED,
                        pendingCount = 0,
                        progressPercent = 100,
                        currentTask = "Session complete: $applied applied",
                        currentAction = "6-hour report generated",
                        aiSummary = report.summaryText,
                        latestReport = report
                    )
                }
            } catch (e: Exception) {
                logEvent(sessionId, "SESSION_ERROR", e.message ?: "Unexpected error", "ERROR")
                updateState {
                    it.copy(
                        phase = AgentPhase.ERROR,
                        errorMessage = e.message ?: "Unexpected error during auto-apply"
                    )
                }
            }
        }
    }

    private suspend fun requestUserIntervention(
        sessionId: String,
        request: InterventionRequest,
        job: Job
    ): InterventionDecision {
        val deferred = CompletableDeferred<InterventionDecision>()
        interventionDeferred = deferred
        logEvent(sessionId, "USER_INTERVENTION_REQUIRED", "${request.title}: ${request.message}", "WARNING", job.id, job.sourceUrl)
        updateState {
            it.copy(
                phase = AgentPhase.WAITING_FOR_USER,
                currentAction = request.title,
                intervention = request
            )
        }
        return deferred.await()
    }

    fun takeManualControl() {
        updateState {
            it.copy(
                phase = AgentPhase.MANUAL_CONTROL,
                currentAction = "Manual browser control active — tap Return Control when ready"
            )
        }
    }

    fun returnControlToAgent() {
        val deferred = interventionDeferred
        if (deferred != null && !deferred.isCompleted) {
            interventionDeferred = null
            deferred.complete(InterventionDecision.RESUME)
        } else {
            isPausedFlag = false
            updateState {
                it.copy(
                    phase = AgentPhase.RUNNING,
                    currentAction = "Control returned to AI agent"
                )
            }
        }
    }

    fun skipCurrentIntervention() {
        val deferred = interventionDeferred
        if (deferred != null && !deferred.isCompleted) {
            interventionDeferred = null
            deferred.complete(InterventionDecision.SKIP)
        }
    }

    fun pauseSession() {
        isPausedFlag = true
        updateState {
            it.copy(
                phase = AgentPhase.PAUSED,
                currentAction = "Paused by user"
            )
        }
    }

    fun resumeSession() {
        if (activeRunJob?.isActive != true) {
            startSession(lastConfig)
            return
        }
        isPausedFlag = false
        val deferred = interventionDeferred
        if (deferred != null && !deferred.isCompleted) {
            interventionDeferred = null
            deferred.complete(InterventionDecision.RESUME)
        } else {
            updateState {
                it.copy(
                    phase = AgentPhase.RUNNING,
                    currentAction = "Resuming automated workflow…"
                )
            }
        }
    }

    fun stopSession() {
        isPausedFlag = false
        interventionDeferred?.complete(InterventionDecision.STOP)
        interventionDeferred = null
        activeRunJob?.cancel()
        activeRunJob = null
        updateState {
            it.copy(
                phase = AgentPhase.IDLE,
                currentAction = "Stopped by user",
                intervention = null
            )
        }
    }

    fun retryLastSession() {
        stopSession()
        startSession(lastConfig)
    }

    private fun detectIntervention(pageJson: String, job: Job): InterventionRequest? {
        val lower = pageJson.lowercase()
        return when {
            lower.contains("captcha") || lower.contains("recaptcha") || lower.contains("verify you are human") ->
                InterventionRequest(
                    type = InterventionType.CAPTCHA,
                    title = "CAPTCHA verification required",
                    message = "Please solve the CAPTCHA in the browser, then tap Return Control.",
                    jobTitle = job.title,
                    company = job.company,
                    url = job.sourceUrl
                )
            lower.contains("otp") || lower.contains("verification code") || lower.contains("two-factor") ->
                InterventionRequest(
                    type = InterventionType.OTP,
                    title = "OTP / 2FA required",
                    message = "Enter the verification code in the browser, then tap Return Control.",
                    jobTitle = job.title,
                    company = job.company,
                    url = job.sourceUrl
                )
            lower.contains("sign in") || lower.contains("log in") ->
                InterventionRequest(
                    type = InterventionType.LOGIN,
                    title = "Portal login required",
                    message = "Sign in to ${extractHost(job.sourceUrl)} in the browser, then tap Return Control.",
                    jobTitle = job.title,
                    company = job.company,
                    url = job.sourceUrl
                )
            else -> null
        }
    }

    private suspend fun generateCoverLetter(job: Job, profile: Profile): String {
        val prompt = """
            Write a concise 3-sentence cover letter for ${profile.fullName} applying for ${job.title} at ${job.company}.
            Key skills: ${profile.skills.take(6).joinToString(", ")}.
            Education: ${profile.education}. Availability: ${profile.availability}.
        """.trimIndent()
        val ai = aiProviderRepository.generateWithFallback(
            systemPrompt = AgentTrainingSpec.MASTER_SYSTEM_PROMPT,
            userPrompt = prompt,
            temperature = 0.4f,
            maxTokens = 180
        )
        return ai.getOrNull()?.content ?: (
            "Dear ${job.company} Hiring Team, I am ${profile.fullName}, a ${profile.targetRole} skilled in " +
                "${profile.skills.take(4).joinToString(", ")}. I am excited to apply for ${job.title} and am available ${profile.availability}."
            )
    }

    private suspend fun summarizeAction(job: Job, applied: Int, total: Int, confirmed: Boolean): String {
        val outcome = if (confirmed) "confirmed" else "marked UNVERIFIED (no confirmation page)"
        val ai = aiProviderRepository.generateWithFallback(
            systemPrompt = AgentTrainingSpec.MASTER_SYSTEM_PROMPT,
            userPrompt = "Summarize in one short sentence (max 18 words): ${job.title} at ${job.company} (${job.matchScore}% match) was $outcome. Confirmed so far: $applied/$total.",
            temperature = 0.2f,
            maxTokens = 40
        )
        return ai.getOrNull()?.content ?: "${job.title} at ${job.company} (${job.matchScore}% match) $outcome."
    }

    private fun buildSixHourReport(
        sessionId: String,
        appliedJobs: List<Job>,
        discoveredCount: Int,
        evaluatedCount: Int,
        shortlistedCount: Int,
        unverifiedCount: Int,
        failedCount: Int,
        skippedDuplicates: Int,
        targetCount: Int
    ): SixHourReport {
        val now = System.currentTimeMillis()
        val sixHoursMs = 6L * 60 * 60 * 1000
        val windowStart = now - sixHoursMs
        val nextReportAt = now + sixHoursMs
        val fmt = SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault())

        val breakdown = appliedJobs.groupingBy { job ->
            when {
                job.title.contains("Full Stack", true) -> "Full Stack"
                job.title.contains("Backend", true) -> "Backend"
                job.title.contains("Java", true) -> "Java Developer"
                else -> "Software Engineering"
            }
        }.eachCount()

        val topMatches = appliedJobs.sortedByDescending { it.matchScore }.take(3).map {
            "${it.company} (${it.title} • ${it.matchScore}%)"
        }

        val summary = buildString {
            append("Job application report | ${fmt.format(Date(windowStart))} – ${fmt.format(Date(now))}\n")
            append("Discovered: $discoveredCount • Evaluated: $evaluatedCount • Shortlisted: $shortlistedCount\n")
            append("Confirmed: ${appliedJobs.size} (target: $targetCount) • Unverified: $unverifiedCount • Failed: $failedCount\n")
            append("Duplicate skips: $skippedDuplicates\n")
            if (breakdown.isNotEmpty()) {
                breakdown.forEach { (role, count) -> append("• $role: $count\n") }
            }
            if (topMatches.isNotEmpty()) {
                append("Top matches: ${topMatches.joinToString(", ")}\n")
            }
            append("Next report: ${fmt.format(Date(nextReportAt))}")
        }

        return SixHourReport(
            reportId = "rep_$sessionId",
            generatedAt = now,
            windowStart = windowStart,
            windowEnd = now,
            discoveredCount = discoveredCount,
            evaluatedCount = evaluatedCount,
            shortlistedCount = shortlistedCount,
            confirmedApplications = appliedJobs.size,
            unverifiedApplications = unverifiedCount,
            targetApplications = targetCount,
            failedApplications = failedCount,
            skippedDuplicates = skippedDuplicates,
            roleBreakdown = breakdown,
            topMatches = topMatches,
            nextReportAt = nextReportAt,
            summaryText = summary
        )
    }

    private fun extractHost(url: String): String {
        return try {
            Uri.parse(url).host?.removePrefix("www.") ?: url
        } catch (_: Exception) {
            url
        }
    }

    private suspend fun logEvent(
        sessionId: String,
        action: String,
        details: String,
        status: String,
        jobId: String = "",
        url: String = ""
    ) {
        agentLogRepository.logAction(
            AgentLog(
                id = 0L,
                sessionId = sessionId,
                timestamp = System.currentTimeMillis(),
                action = action,
                details = details,
                status = status,
                jobId = jobId,
                url = url,
                screenshotPath = ""
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "jobpilot_agent_session"
        private const val KEY_STATE = "session_state_json"
    }
}
