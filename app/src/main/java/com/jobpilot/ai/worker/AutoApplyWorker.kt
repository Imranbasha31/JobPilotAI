package com.jobpilot.ai.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.jobpilot.ai.domain.usecase.AgentUseCases
import com.jobpilot.ai.domain.usecase.JobUseCases
import com.jobpilot.ai.domain.usecase.ProfileUseCases
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker for periodic auto-apply with constraints:
 * - Battery > 20% (not charging required, but not low battery)
 * - WiFi connected (unmetered network)
 * - Device idle (optional)
 * 
 * Runs every 4 hours during daytime (configurable)
 */
@AndroidEntryPoint
class AutoApplyWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val jobUseCases: JobUseCases by lazy { 
        com.jobpilot.ai.JobPilotApplication.getAppComponent().jobUseCases() 
    }
    private val profileUseCases: ProfileUseCases by lazy { 
        com.jobpilot.ai.JobPilotApplication.getAppComponent().profileUseCases() 
    }
    private val agentUseCases: AgentUseCases by lazy { 
        com.jobpilot.ai.JobPilotApplication.getAppComponent().agentUseCases() 
    }

    override suspend fun doWork(): Result {
        return try {
            withContext(Dispatchers.IO) {
                // Get profile and check if auto-apply is enabled
                val profile = profileUseCases.getProfile()
                if (!profile.agentSettings.autoMode) {
                    return@withContext Result.success()
                }
                
                // Check if we should run (daytime hours, etc.)
                if (!shouldRunNow(profile)) {
                    return@withContext Result.success()
                }
                
                // Search for jobs
                val jobs = jobUseCases.searchJobs(
                    query = profile.targetRole,
                    location = profile.preferredLocation,
                    pageSize = 50
                )
                
                // Filter by match score
                val eligibleJobs = jobs.filter { 
                    it.matchScore >= profile.agentSettings.minMatchScore 
                }.take(profile.agentSettings.dailyLimit)
                
                if (eligibleJobs.isEmpty()) {
                    return@withContext Result.success()
                }
                
                // Start auto-apply (this will run in background service)
                val config = com.jobpilot.ai.domain.model.AutoApplyConfig(
                    maxApplications = profile.agentSettings.dailyLimit,
                    keywords = profile.targetRole.split(" "),
                    locations = listOf(profile.preferredLocation),
                    minMatchScore = profile.agentSettings.minMatchScore,
                    enabledSources = profile.agentSettings.enabledSites,
                    autoMode = true
                )
                
                agentUseCases.startAutoApply(config)
                
                Result.success()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
    
    private fun shouldRunNow(profile: Profile): Boolean {
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        
        // Run between 9 AM and 8 PM
        return hour >= 9 && hour <= 20
    }

    companion object {
        private const val WORK_NAME = "auto_apply_work"
        private const val INTERVAL_HOURS = 4L
        
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // WiFi only
                .setRequiresBatteryNotLow(true) // Battery > 20%
                .setRequiresDeviceIdle(false) // Don't require idle
                .build()
            
            val request = PeriodicWorkRequest.Builder(AutoApplyWorker::class.java, INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .addTag("jobpilot_auto_apply")
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
        
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
        
        fun isScheduled(context: Context): Boolean {
            return WorkManager.getInstance(context)
                .getWorkInfosByTagLiveData("jobpilot_auto_apply")
                .value?.any { it.state.isFinished.not() } ?: false
        }
    }
}