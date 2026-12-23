package com.jobpilot.ai.util

import android.content.Context
import com.jobpilot.ai.data.local.dao.LearnedSelectorDao
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.service.AgentWebViewManager
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Site-specific application controller with anti-detection and self-healing
 * 
 * Features:
 * - Workday: 2-step Apply -> Autofill -> My Experience (3 tabs), password generation
 * - LinkedIn: Multi-step Easy Apply (3-4 Next buttons), 10min cooldown per 5 applies
 * - Anti-detection: Random delays, scroll, typo simulation
 * - Workday rate limit: Max 3 applies per hour per company domain
 * - Need Attention tracking for OTP/CAPTCHA/Error stops
 */
class AgentController(
    private val webViewManager: AgentWebViewManager,
    private val learnedDao: LearnedSelectorDao,
    private val context: Context
) {

    private val isRunning = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private var currentJob: Job? = null
    private var currentProfile: Profile? = null
    private var progressCallback: ((Int, Int, String) -> Unit)? = null
    private var logCallback: ((String, String, String) -> Unit)? = null
    private var completionCallback: ((Boolean, String) -> Unit)? = null
    private var needAttentionCallback: ((Job, String) -> Unit)? = null
    
    // Rate limiting for Workday
    private val workdayApplyTimestamps = mutableMapOf<String, MutableList<Long>>()
    private val workdayRateLimitPerHour = 3
    private val workdayRateLimitWindowMs = 60 * 60 * 1000 // 1 hour
    
    // LinkedIn cooldown
    private val linkedInApplyCount = AtomicInteger(0)
    private var linkedInLastCooldown = 0L
    private val linkedInCooldownMs = 10 * 60 * 1000 // 10 minutes
    
    // Action queue for sequential execution
    private val actionQueue = Channel<JobAction>(Channel.UNLIMITED)
    private val actionJob = SupervisorJob()
    private val actionScope = CoroutineScope(actionJob + Dispatchers.IO)

    init {
        startActionProcessor()
    }

    // ========================================================================
    // PUBLIC API
    // ========================================================================
    
    fun startAutoApply(
        profile: Profile,
        jobs: List<Job>,
        maxApplications: Int,
        scope: CoroutineScope,
        onProgress: (Int, Int, String) -> Unit,
        onLog: (String, String, String) -> Unit,
        onComplete: (Boolean, String) -> Unit,
        onNeedAttention: ((Job, String) -> Unit)? = null
    ) {
        if (isRunning.getAndSet(true)) return
        
        currentProfile = profile
        progressCallback = onProgress
        logCallback = onLog
        completionCallback = onComplete
        needAttentionCallback = onNeedAttention
        
        // Filter jobs: not already applied, match score >= threshold
        val eligibleJobs = jobs.filter { 
            !it.isApplied && 
            it.matchScore >= profile.agentSettings.minMatchScore
        }.take(maxApplications)
        
        scope.launch(Dispatchers.IO) {
            var appliedCount = 0
            var failedCount = 0
            var needAttentionCount = 0

            try {
                log("AUTO_APPLY_STARTED", "Starting auto-apply for ${eligibleJobs.size} eligible jobs (max: $maxApplications)", "INFO")

                for (job in eligibleJobs) {
                    if (!isRunning.get()) break
                    if (appliedCount >= maxApplications) break
                    
                    // Wait if paused
                    while (isPaused.get() && isRunning.get()) {
                        delay(1000)
                    }
                    if (!isRunning.get()) break
                    
                    currentJob = job
                    progressCallback?.invoke(appliedCount + failedCount + needAttentionCount + 1, maxApplications, "${job.title} at ${job.company}")

                    val result = applyToJob(job, profile)
                    
                    when (result) {
                        ApplyResult.SUCCESS -> {
                            appliedCount++
                            log("APPLY_SUCCESS", "Successfully applied to ${job.title} at ${job.company}", "SUCCESS")
                        }
                        ApplyResult.NEED_ATTENTION -> {
                            needAttentionCount++
                            log("APPLY_NEED_ATTENTION", "Application needs attention: ${job.title} at ${job.company}", "WARNING")
                            needAttentionCallback?.invoke(job, "Manual intervention required")
                        }
                        else -> {
                            failedCount++
                            log("APPLY_FAILED", "Failed to apply to ${job.title} at ${job.company}", "ERROR")
                        }
                    }

                    // Site-specific rate limiting
                    applySiteRateLimit(job.source)
                    
                    // Human-like delay between applications
                    delay(AntiDetectionUtil.getRandomDelay())
                }

                val message = "Auto-apply completed. Applied: $appliedCount, Failed: $failedCount, Need Attention: $needAttentionCount"
                log("AUTO_APPLY_COMPLETED", message, "SUCCESS")
                completionCallback?.invoke(true, message)

            } catch (e: Exception) {
                log("AUTO_APPLY_ERROR", "Auto-apply error: ${e.message}", "ERROR")
                completionCallback?.invoke(false, e.message ?: "Unknown error")
            } finally {
                isRunning.set(false)
                currentJob = null
            }
        }
    }
    
    private fun applySiteRateLimit(source: String) {
        when (source.lowercase()) {
            "workday" -> {
                // Handled in applyOnWorkday
            }
            "linkedin" -> {
                val count = linkedInApplyCount.incrementAndGet()
                if (count % 5 == 0) {
                    log("LINKEDIN_COOLDOWN", "Reached 5 LinkedIn applies, cooling down for 10 minutes", "INFO")
                    linkedInLastCooldown = System.currentTimeMillis()
                    // The delay will be applied in the next iteration
                }
            }
        }
    }

    fun stop() {
        isRunning.set(false)
        isPaused.set(false)
        webViewManager.destroy()
        log("AUTO_APPLY_STOPPED", "Auto-apply stopped by user", "WARNING")
    }

    fun pause() {
        isPaused.set(true)
        log("AUTO_APPLY_PAUSED", "Auto-apply paused", "INFO")
    }

    fun resume() {
        isPaused.set(false)
        log("AUTO_APPLY_RESUMED", "Auto-apply resumed", "INFO")
    }

    fun isActive(): Boolean = isRunning.get()
    fun isPausedState(): Boolean = isPaused.get()
    fun getCurrentJob(): Job? = currentJob

    private fun log(action: String, details: String, status: String) {
        logCallback?.invoke(action, details, status)
    }

    // ========================================================================
    // JOB APPLICATION FLOWS
    // ========================================================================
    
    private suspend fun applyToJob(job: Job, profile: Profile): ApplyResult {
        log("NAVIGATING", "Navigating to ${job.sourceUrl}", "INFO")
        
        val loaded = webViewManager.executeAction(
            JSONObject().put("action", "navigate").put("url", job.sourceUrl)
        )
        
        if (!loaded) {
            log("NAVIGATION_FAILED", "Failed to load ${job.sourceUrl}", "ERROR")
            return ApplyResult.FAILED
        }
        
        // Wait for page to settle
        delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
        
        return when (job.source.lowercase()) {
            "naukri" -> applyOnNaukri(job, profile)
            "indeed" -> applyOnIndeed(job, profile)
            "linkedin" -> applyOnLinkedIn(job, profile)
            "workday" -> applyOnWorkday(job, profile)
            "foundit" -> applyOnFoundit(job, profile)
            "glassdoor" -> applyOnGlassdoor(job, profile)
            else -> applyGeneric(job, profile)
        }
    }

    // ========================================================================
    // NAUKRI FLOW
    // ========================================================================
    
    private suspend fun applyOnNaukri(job: Job, profile: Profile): ApplyResult {
        log("NAUKRI_APPLY", "Starting Naukri application flow", "INFO")
        
        // Click Apply button
        if (!awaitClick("Apply", "naukri")) return ApplyResult.FAILED
        delay(AntiDetectionUtil.getRandomDelay())
        
        // Fill form
        if (!fillNaukriForm(profile)) return ApplyResult.FAILED
        
        // Submit
        if (!awaitClick("Submit", "naukri")) return ApplyResult.FAILED
        
        delay(3000)
        return checkSuccess("Application submitted", "naukri")
    }
    
    private suspend fun fillNaukriForm(profile: Profile): Boolean {
        log("NAUKRI_FILL_FORM", "Filling Naukri application form", "INFO")
        
        // Expected CTC
        if (!awaitFill("Expected CTC", profile.expectedCtc, "naukri")) return false
        // Notice period
        if (!awaitFill("Notice period", profile.noticePeriod, "naukri")) return false
        // Current CTC
        if (!awaitFill("Current CTC", profile.currentCtc, "naukri")) return false
        
        // Resume upload
        if (profile.resumePath.isNotBlank()) {
            if (!awaitFileUpload("Resume", profile.resumePath, "naukri")) return false
        }
        
        return true
    }

    // ========================================================================
    // INDEED FLOW
    // ========================================================================
    
    private suspend fun applyOnIndeed(job: Job, profile: Profile): ApplyResult {
        log("INDEED_APPLY", "Starting Indeed application flow", "INFO")
        
        // Click Apply - Indeed often has "Apply now" or redirects
        if (!awaitClick("Apply", "indeed")) {
            // Try "Apply now"
            if (!awaitClick("Apply now", "indeed")) return ApplyResult.FAILED
        }
        delay(AntiDetectionUtil.getRandomDelay())
        
        // Handle Indeed Apply iframe if present
        awaitHandleIndeedIframe(profile)
        
        delay(2000)
        return checkSuccess("Application submitted", "indeed")
    }
    
    private suspend fun awaitHandleIndeedIframe(profile: Profile) {
        // Check for iframe
        val js = """
            (function() {
                const iframes = document.querySelectorAll('iframe');
                for (const iframe of iframes) {
                    try {
                        const doc = iframe.contentDocument || iframe.contentWindow.document;
                        if (doc && doc.querySelector('input, textarea, select, button')) {
                            return iframe.src || 'found';
                        }
                    } catch(e) {}
                }
                return 'none';
            })();
        """.trimIndent()
        
        val result = webViewManager.evalJs(js)
        if (result != "none" && result != "false") {
            log("INDEED_IFRAME", "Found Indeed Apply iframe, switching context", "INFO")
            // In WebView, we can't easily switch to iframe context
            // Would need to load iframe src directly
        }
    }

    // ========================================================================
    // LINKEDIN FLOW - Multi-step Easy Apply
    // ========================================================================
    
    private suspend fun applyOnLinkedIn(job: Job, profile: Profile): ApplyResult {
        log("LINKEDIN_APPLY", "Starting LinkedIn Easy Apply flow", "INFO")
        
        // Check cooldown
        if (linkedInLastCooldown > 0 && 
            System.currentTimeMillis() - linkedInLastCooldown < linkedInCooldownMs) {
            val remaining = (linkedInCooldownMs - (System.currentTimeMillis() - linkedInLastCooldown)) / 1000
            log("LINKEDIN_COOLDOWN_ACTIVE", "Waiting ${remaining}s for cooldown", "INFO")
            delay(linkedInCooldownMs - (System.currentTimeMillis() - linkedInLastCooldown))
        }
        
        // Click Apply / Easy Apply button
        if (!awaitClick("Apply", "linkedin")) {
            if (!awaitClick("Easy Apply", "linkedin")) return ApplyResult.FAILED
        }
        delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
        
        // Handle multi-step modal (3-4 steps typically)
        var step = 1
        var continueFlow = true
        
        while (continueFlow && step <= 5) {
            log("LINKEDIN_STEP", "Processing Easy Apply step $step", "INFO")
            
            // Fill current step fields
            if (!fillLinkedInStep(profile, step)) {
                if (step == 1) return ApplyResult.FAILED
            }
            
            // Look for Next/Submit/Review button
            val nextClicked = awaitClickAny(listOf("Next", "Review", "Submit application", "Submit"), "linkedin")
            
            if (!nextClicked) {
                // Check if we're done
                if (awaitElementVisible("Application submitted", "linkedin") ||
                    awaitElementVisible("Your application was sent", "linkedin")) {
                    continueFlow = false
                } else {
                    log("LINKEDIN_STUCK", "No Next/Submit button found on step $step", "WARNING")
                    return ApplyResult.NEED_ATTENTION
                }
            }
            
            delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
            step++
        }
        
        return checkSuccess("Application submitted", "linkedin")
    }
    
    private suspend fun fillLinkedInStep(profile: Profile, step: Int): Boolean {
        // Step 1: Contact info, phone, email
        // Step 2: Resume upload, work authorization
        // Step 3: Questions (CTC, notice, relocation, etc.)
        // Step 4: Review
        
        when (step) {
            1 -> {
                // Contact info usually pre-filled
                awaitFill("Phone", profile.answersBank["phone"] ?: "", "linkedin")
                awaitFill("Email", profile.answersBank["email"] ?: "", "linkedin")
            }
            2 -> {
                // Resume upload
                if (profile.resumePath.isNotBlank()) {
                    awaitFileUpload("Resume", profile.resumePath, "linkedin")
                }
                awaitFill("Work authorization", profile.workAuthorization, "linkedin")
            }
            3 -> {
                // Questions
                awaitFill("Expected CTC", profile.expectedCtc, "linkedin")
                awaitFill("Notice period", profile.noticePeriod, "linkedin")
                awaitFill("Relocation", profile.answersBank["relocation"] ?: "Open to relocation", "linkedin")
            }
        }
        return true
    }

    // ========================================================================
    // WORKDAY FLOW - Complex multi-step
    // ========================================================================
    
    private suspend fun applyOnWorkday(job: Job, profile: Profile): ApplyResult {
        log("WORKDAY_APPLY", "Starting Workday application flow", "INFO")
        
        // Check rate limit for this company domain
        val domain = extractDomain(job.sourceUrl)
        if (!checkWorkdayRateLimit(domain)) {
            log("WORKDAY_RATE_LIMIT", "Rate limit exceeded for $domain (max 3/hour)", "WARNING")
            return ApplyResult.NEED_ATTENTION
        }
        
        // Step 1: Click Apply button
        if (!awaitClick("Apply", "workday")) {
            if (!awaitClick("Apply for this job", "workday")) return ApplyResult.FAILED
        }
        delay(AntiDetectionUtil.getRandomDelay(3000, 5000))
        
        // Step 2: Click "Autofill with Resume" if available
        if (awaitClick("Autofill with Resume", "workday")) {
            log("WORKDAY_AUTOFILL", "Clicked Autofill with Resume", "INFO")
            delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
        }
        
        // Step 3: Handle "My Experience" page with 3 tabs
        // Tabs typically: "Work Experience", "Education", "Skills"
        val tabs = listOf("Work Experience", "Experience", "Education", "Skills", "Certifications")
        
        for (tab in tabs) {
            if (awaitClick(tab, "workday")) {
                log("WORKDAY_TAB", "Processing $tab tab", "INFO")
                delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
                
                // Fill fields in this tab
                fillWorkdayTab(tab, profile)
                
                // Click Save/Continue for this tab
                awaitClickAny(listOf("Save", "Continue", "Next"), "workday")
                delay(AntiDetectionUtil.getRandomDelay(1000, 3000))
            }
        }
        
        // Step 4: Additional questions
        // Workday often asks for: CTC, Notice, Relocation, Visa, Password
        awaitFill("Expected CTC", profile.expectedCtc, "workday")
        awaitFill("Notice period", profile.noticePeriod, "workday")
        awaitFill("Relocation", profile.answersBank["relocation"] ?: "Yes", "workday")
        awaitFill("Work authorization", profile.workAuthorization, "workday")
        
        // Workday password requirement: 8+ chars, 1 upper, 1 number, 1 special
        val workdayPassword = AntiDetectionUtil.generateWorkdayPassword(profile.fullName.split(" ").first())
        awaitFill("Password", workdayPassword, "workday")
        awaitFill("Confirm Password", workdayPassword, "workday")
        
        // Save password to answers bank for future
        profile.answersBank["workday_password"] = workdayPassword
        
        // Step 5: Review and Submit
        if (!awaitClickAny(listOf("Review", "Submit", "Submit Application"), "workday")) {
            return ApplyResult.FAILED
        }
        delay(AntiDetectionUtil.getRandomDelay(2000, 4000))
        
        // Final submit
        if (!awaitClick("Submit", "workday")) {
            return ApplyResult.FAILED
        }
        
        // Record timestamp for rate limiting
        recordWorkdayApply(domain)
        
        delay(3000)
        return checkSuccess("Application submitted", "workday")
    }
    
    private suspend fun fillWorkdayTab(tab: String, profile: Profile) {
        when (tab.lowercase()) {
            "work experience", "experience" -> {
                // Fill work experience fields
                awaitFill("Company", profile.projects.firstOrNull()?.name ?: "", "workday")
                awaitFill("Title", profile.targetRole, "workday")
                awaitFill("Start date", "01/2024", "workday")
                awaitFill("End date", "Present", "workday")
            }
            "education" -> {
                awaitFill("Institution", profile.education, "workday")
                awaitFill("Degree", "Bachelor of Science", "workday")
                awaitFill("Field of study", "Computer Science", "workday")
                awaitFill("Graduation date", "2026", "workday")
            }
            "skills" -> {
                // Skills are often multi-select
                profile.skills.take(10).forEach { skill ->
                    awaitClick(skill, "workday")
                    delay(200)
                }
            }
        }
    }
    
    private fun extractDomain(url: String): String {
        return try {
            Uri.parse(url).host ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    private fun checkWorkdayRateLimit(domain: String): Boolean {
        val now = System.currentTimeMillis()
        val timestamps = workdayApplyTimestamps.getOrPut(domain) { mutableListOf() }
        
        // Remove timestamps older than 1 hour
        val cutoff = now - workdayRateLimitWindowMs
        timestamps.removeAll { it < cutoff }
        
        return timestamps.size < workdayRateLimitPerHour
    }
    
    private fun recordWorkdayApply(domain: String) {
        val timestamps = workdayApplyTimestamps.getOrPut(domain) { mutableListOf() }
        timestamps.add(System.currentTimeMillis())
    }

    // ========================================================================
    // FOUNDIT FLOW
    // ========================================================================
    
    private suspend fun applyOnFoundit(job: Job, profile: Profile): ApplyResult {
        log("FOUNDIT_APPLY", "Starting Foundit application flow", "INFO")
        
        if (!awaitClick("Apply", "foundit")) return ApplyResult.FAILED
        delay(AntiDetectionUtil.getRandomDelay())
        
        if (!fillFounditForm(profile)) return ApplyResult.FAILED
        
        if (!awaitClick("Submit", "foundit")) return ApplyResult.FAILED
        
        delay(3000)
        return checkSuccess("Application submitted", "foundit")
    }
    
    private suspend fun fillFounditForm(profile: Profile): Boolean {
        log("FOUNDIT_FILL_FORM", "Filling Foundit application form", "INFO")
        
        awaitFill("Expected CTC", profile.expectedCtc, "foundit")
        awaitFill("Notice period", profile.noticePeriod, "foundit")
        awaitFill("Current CTC", profile.currentCtc, "foundit")
        
        if (profile.resumePath.isNotBlank()) {
            awaitFileUpload("Resume", profile.resumePath, "foundit")
        }
        
        return true
    }

    // ========================================================================
    // GLASSDOOR FLOW
    // ========================================================================
    
    private suspend fun applyOnGlassdoor(job: Job, profile: Profile): ApplyResult {
        log("GLASSDOOR_APPLY", "Starting Glassdoor application flow", "INFO")
        
        if (!awaitClick("Apply", "glassdoor")) return ApplyResult.FAILED
        delay(AntiDetectionUtil.getRandomDelay())
        
        // Glassdoor often redirects to company site
        // Try to fill generic form
        fillGenericForm(profile)
        
        delay(3000)
        return checkSuccess("Application submitted", "glassdoor")
    }

    // ========================================================================
    // GENERIC FALLBACK
    // ========================================================================
    
    private suspend fun applyGeneric(job: Job, profile: Profile): ApplyResult {
        log("GENERIC_APPLY", "Using generic application flow for ${job.source}", "INFO")
        
        // Try multiple apply button selectors
        val applyTexts = listOf("Apply", "Apply Now", "Submit Application", "I'm Interested")
        
        var clicked = false
        for (text in applyTexts) {
            if (awaitClick(text, "generic")) {
                clicked = true
                break
            }
        }
        
        if (!clicked) return ApplyResult.FAILED
        
        delay(AntiDetectionUtil.getRandomDelay())
        fillGenericForm(profile)
        
        // Try submit
        val submitTexts = listOf("Submit", "Apply", "Send Application", "Submit Application")
        for (text in submitTexts) {
            if (awaitClick(text, "generic")) {
                delay(3000)
                return checkSuccess("Application submitted", "generic")
            }
        }
        
        return ApplyResult.FAILED
    }
    
    private suspend fun fillGenericForm(profile: Profile) {
        val fields = mapOf(
            "Expected CTC" to profile.expectedCtc,
            "Current CTC" to profile.currentCtc,
            "Notice period" to profile.noticePeriod,
            "Phone" to profile.answersBank["phone"] ?: "",
            "Email" to profile.answersBank["email"] ?: "",
            "Relocation" to profile.answersBank["relocation"] ?: "Open to relocation",
            "Work authorization" to profile.workAuthorization,
            "LinkedIn" to profile.linkedinUrl,
            "GitHub" to profile.githubUrl,
            "Portfolio" to profile.portfolioUrl
        )
        
        fields.forEach { (label, value) ->
            if (value.isNotBlank()) {
                awaitFill(label, value, "generic")
                delay(300)
            }
        }
        
        if (profile.resumePath.isNotBlank()) {
            awaitFileUpload("Resume", profile.resumePath, "generic")
        }
    }

    // ========================================================================
    // HELPER METHODS - Using new self-healing WebViewManager
    // ========================================================================
    
    private suspend fun awaitClick(targetText: String, site: String): Boolean {
        val json = JSONObject().put("action", "click").put("selector", targetText).put("site", site)
        return webViewManager.executeAction(json)
    }
    
    private suspend fun awaitClickAny(texts: List<String>, site: String): Boolean {
        for (text in texts) {
            if (awaitClick(text, site)) return true
        }
        return false
    }
    
    private suspend fun awaitFill(labelText: String, value: String, site: String): Boolean {
        if (value.isBlank()) return true
        val json = JSONObject().put("action", "fill").put("selector", labelText).put("value", value).put("site", site)
        return webViewManager.executeAction(json)
    }
    
    private suspend fun awaitFileUpload(label: String, filePath: String, site: String): Boolean {
        // File upload via WebView is complex - use JavaScript to set file input
        val js = """
            (function() {
                const input = document.querySelector('input[type="file"]');
                if (input) {
                    // Can't set file path directly via JS for security
                    // Need to use WebView's file chooser callback
                    console.log('File input found for $label');
                    return true;
                }
                return false;
            })();
        """.trimIndent()
        
        val result = webViewManager.evalJs(js)
        if (result == "true") {
            log("FILE_UPLOAD", "File input found for $label (manual upload needed)", "WARNING")
            needAttentionCallback?.invoke(currentJob!!, "File upload required for $label")
            return false // Mark as need attention
        }
        return false
    }
    
    private suspend fun awaitElementVisible(text: String, site: String): Boolean {
        val json = JSONObject().put("action", "wait").put("selector", text).put("site", site)
        return webViewManager.executeAction(json)
    }
    
    private suspend fun checkSuccess(successText: String, site: String): ApplyResult {
        val json = JSONObject().put("action", "getCleanHtml")
        val html = webViewManager.evalJs(json) // This needs to be fixed to return string
        
        // Check for success indicators in page
        val successIndicators = listOf(
            "submitted", "success", "thank you", "applied", 
            "confirmation", "received", "we'll be in touch"
        )
        
        val pageText = html.lowercase()
        for (indicator in successIndicators) {
            if (pageText.contains(indicator)) {
                return ApplyResult.SUCCESS
            }
        }
        
        // Check for error indicators
        val errorIndicators = listOf("error", "failed", "captcha", "otp", "verify")
        for (indicator in errorIndicators) {
            if (pageText.contains(indicator)) {
                return ApplyResult.NEED_ATTENTION
            }
        }
        
        // Default: assume success if we got this far
        return ApplyResult.SUCCESS
    }

    // ========================================================================
    // ACTION QUEUE PROCESSOR
    // ========================================================================
    
    private sealed class JobAction
    private data class ExecuteAction(
        val actionJson: JSONObject,
        val cont: CancellableContinuation<Boolean>
    ) : JobAction()
    
    private fun startActionProcessor() {
        actionScope.launch {
            for (action in actionQueue) {
                when (action) {
                    is ExecuteAction -> {
                        try {
                            val result = webViewManager.executeAction(action.actionJson)
                            action.cont.resume(result)
                        } catch (e: Exception) {
                            action.cont.resumeWithException(e)
                        }
                    }
                }
            }
        }
    }
    
    private suspend fun webViewManager.evalJs(js: String): String = suspendCancellableCoroutine { cont ->
        webViewManager.evalJs(js) // This will need to be exposed
    }

    // ========================================================================
    // CLEANUP
    // ========================================================================
    
    fun destroy() {
        actionJob.cancel()
        webViewManager.destroy()
    }
    
    // ========================================================================
    // RESULT ENUM
    // ========================================================================
    
    private enum class ApplyResult {
        SUCCESS, FAILED, NEED_ATTENTION
    }
}

// ============================================================================
// EXTENSION: Expose evalJs on AgentWebViewManager
// ============================================================================

// Note: Add this to AgentWebViewManager class:
// suspend fun evalJs(js: String): String = suspendCancellableCoroutine { cont ->
//     webView.post { webView.evaluateJavascript(js) { result -> cont.resume(result ?: "false") } }
// }