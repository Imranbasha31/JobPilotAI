package com.jobpilot.ai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import com.jobpilot.ai.MainActivity
import com.jobpilot.ai.R
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.util.AgentController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AgentForegroundService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "jobpilot_agent_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.jobpilot.ai.ACTION_START_AUTO_APPLY"
        const val ACTION_STOP = "com.jobpilot.ai.ACTION_STOP_AUTO_APPLY"
        const val ACTION_PAUSE = "com.jobpilot.ai.ACTION_PAUSE_AUTO_APPLY"
        const val ACTION_RESUME = "com.jobpilot.ai.ACTION_RESUME_AUTO_APPLY"
    }

    @Inject
    lateinit var agentController: AgentController

    private var wakeLock: PowerManager.WakeLock? = null
    private var notificationManager: NotificationManager? = null
    private var scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
    private var currentJob: CoroutineJob? = null
    private var appliedCount = 0
    private var totalJobs = 0
    private var currentStatus = "Initializing..."

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()
    }

    private fun createNotificationChannel() {
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_agent),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_agent_desc)
                setShowBadge(false)
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "JobPilotAgent::WakeLock")
        wakeLock?.acquire()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            when (it.action) {
                ACTION_START -> startDefaultAutoApply()
                ACTION_STOP -> stopAutoApply()
                ACTION_PAUSE -> pauseAutoApply()
                ACTION_RESUME -> resumeAutoApply()
            }
        }
        return START_STICKY
    }

    private fun startDefaultAutoApply() {
        totalJobs = 5 // Default limit for background runs
        appliedCount = 0
        currentStatus = "Starting..."

        updateNotification()

        currentJob = scope.launch(Dispatchers.IO) {
            agentController.startAutoApply(
                profile = com.jobpilot.ai.domain.model.Profile(
                    fullName = "Imran Basha",
                    targetRole = "Java Backend Developer",
                    preferredLocation = "Chennai",
                    openToRemote = true,
                    openToHybrid = true,
                    openToOnSite = true,
                    openToRelocate = false,
                    education = "Bachelor of Technology",
                    training = "Java, Spring Boot, Microservices",
                    experienceYears = 3,
                    relevantExperienceYears = 3,
                    availability = "Immediate",
                    skills = listOf("Java", "Spring Boot", "Microservices", "REST API", "SQL", "Git"),
                    projects = emptyList(),
                    linkedinUrl = "",
                    githubUrl = "",
                    portfolioUrl = "",
                    currentCtc = "8 LPA",
                    expectedCtc = "12 LPA",
                    noticePeriod = "30 days",
                    workAuthorization = "Indian Citizen",
                    resumePath = "",
                    resumeFileName = "",
                    answersBank = mutableMapOf(),
                    agentSettings = com.jobpilot.ai.domain.model.AgentSettings(
                        dailyLimit = 30,
                        maxPerSite = 10,
                        minMatchScore = 70,
                        autoMode = true,
                        askMeMode = false,
                        enabledSites = listOf("naukri", "indeed", "linkedin", "workday", "glassdoor", "foundit"),
                        headlessMode = true,
                        delayBetweenApplications = 5000,
                        maxRetries = 3
                    )
                ),
                jobs = emptyList(), // Will be populated from database/remote
                maxApplications = 5,
                scope = scope,
                onProgress = { current, total, jobName ->
                    appliedCount = current
                    currentStatus = "Applying to $jobName ($current/$total)"
                    updateNotification()
                },
                onLog = { action, details, status ->
                    // Log to database via repository
                },
                onComplete = { success, message ->
                    currentStatus = if (success) "Completed: $message" else "Failed: $message"
                    updateNotification()
                    stopSelf()
                }
            )
        }
    }

    private fun stopAutoApply() {
        agentController.stop()
        currentJob?.cancel()
        currentStatus = "Stopped"
        updateNotification()
        stopSelf()
    }

    private fun pauseAutoApply() {
        agentController.pause()
        currentStatus = "Paused"
        updateNotification()
    }

    private fun resumeAutoApply() {
        agentController.resume()
        currentStatus = "Resuming..."
        updateNotification()
    }

    private fun updateNotification() {
        val notification = buildNotification()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
        )
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, AgentForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val pauseIntent = Intent(this, AgentForegroundService::class.java).apply {
            action = ACTION_PAUSE
        }
        val pausePendingIntent = PendingIntent.getService(
            this, 1, pauseIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(getString(R.string.notification_channel_agent))
            .setContentText(getString(R.string.notification_agent_text, appliedCount, totalJobs - appliedCount))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(totalJobs, appliedCount, false)
            .addAction(R.drawable.ic_pause, "Pause", pausePendingIntent)
            .addAction(R.drawable.ic_stop, "Stop", stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)
}
