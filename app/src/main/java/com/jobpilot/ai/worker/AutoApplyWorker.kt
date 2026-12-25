package com.jobpilot.ai.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.hilt.work.HiltWorker
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.usecase.GetJobsUseCase
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.domain.usecase.StartAutoApplyUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker for periodic auto-apply with constraints:
 * - Battery > 20% (not charging required, but not low battery)
 * - WiFi connected (unmetered network)
 *
 * Runs every 4 hours during daytime (configurable)
 */
@HiltWorker
class AutoApplyWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val jobsUseCase: GetJobsUseCase,
    private val profileUseCases: GetProfileUseCase,
    private val startAutoApplyUseCase: StartAutoApplyUseCase
) : CoroutineWorker(context, params) {

    companion object {
        private const val WORK_NAME = "auto_apply_work"
        private const val INTERVAL_HOURS = 6L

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

    override suspend fun doWork(): Result {
        return try {
            withContext(Dispatchers.IO) {
                // Get profile and check if auto-apply is enabled
                val profile = profileUseCases.getOnce() ?: return@withContext Result.success()
                if (!profile.agentSettings.autoMode) {
                    return@withContext Result.success()
                }

                // Check if we should run (daytime hours, etc.)
                if (!shouldRunNow(profile)) {
                    return@withContext Result.success()
                }

                // Search for jobs
                val jobs = jobsUseCase.searchJobs(profile.targetRole).first()

                // Filter by match score (target 20-30 every 6 hours)
                val targetLimit = profile.agentSettings.dailyLimit.coerceIn(20, 30)
                val eligibleJobs = jobs.filter {
                    it.matchScore >= profile.agentSettings.minMatchScore
                }.take(targetLimit)

                if (eligibleJobs.isEmpty()) {
                    return@withContext Result.success()
                }

                // Start auto-apply via use case
                val config = AutoApplyConfig(
                    maxApplications = targetLimit,
                    keywords = profile.targetRole.split(" "),
                    locations = listOf(profile.preferredLocation),
                    minMatchScore = profile.agentSettings.minMatchScore,
                    enabledSources = profile.agentSettings.enabledSites,
                    autoMode = true
                )

                startAutoApplyUseCase(
                    config = config,
                    scope = CoroutineScope(Dispatchers.IO),
                    onProgress = { current, total, jobName ->
                        // Progress callback - could log to database
                    },
                    onLog = { sessionId, action, details ->
                        // Log callback
                    },
                    onComplete = { appliedCount, failedCount ->
                        // Completion callback
                    }
                )

                Result.success()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun shouldRunNow(profile: com.jobpilot.ai.domain.model.Profile): Boolean {
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)

        // Run between 9 AM and 8 PM
        return hour >= 9 && hour <= 20
    }
}
