package com.jobpilot.ai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.jobpilot.ai.MainActivity
import com.jobpilot.ai.R
import com.jobpilot.ai.domain.model.AgentPhase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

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
    lateinit var agentSessionManager: AgentSessionManager

    private var wakeLock: PowerManager.WakeLock? = null
    private var notificationManager: NotificationManager? = null
    private var appliedCount = 0
    private var totalJobs = 25
    private var currentStatus = "Initializing..."

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()

        lifecycleScope.launch {
            agentSessionManager.state.collect { state ->
                appliedCount = state.appliedCount
                totalJobs = state.totalTarget.coerceAtLeast(1)
                currentStatus = state.currentAction.ifBlank { state.currentTask }.ifBlank { state.phase.name }
                if (state.phase == AgentPhase.IDLE || state.phase == AgentPhase.COMPLETED) {
                    stopSelf()
                } else {
                    updateNotification()
                }
            }
        }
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
        wakeLock?.acquire(60 * 60 * 1000L) // 1 hour max safety timeout
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        updateNotification()
        when (intent?.action) {
            ACTION_START -> {
                if (agentSessionManager.state.value.phase == AgentPhase.IDLE) {
                    agentSessionManager.startSession()
                }
            }
            ACTION_STOP -> {
                agentSessionManager.stopSession()
                stopSelf()
            }
            ACTION_PAUSE -> agentSessionManager.pauseSession()
            ACTION_RESUME -> agentSessionManager.resumeSession()
        }
        return START_STICKY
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
            .setContentText(currentStatus)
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
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)
}
