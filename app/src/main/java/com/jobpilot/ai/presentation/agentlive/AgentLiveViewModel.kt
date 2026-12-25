package com.jobpilot.ai.presentation.agentlive

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.model.AgentSessionState
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.usecase.GetAgentLogsUseCase
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.service.AgentForegroundService
import com.jobpilot.ai.service.AgentSessionManager
import com.jobpilot.ai.service.AgentWebViewManager
import com.jobpilot.ai.worker.AutoApplyWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AgentLiveViewModel(
    private val agentSessionManager: AgentSessionManager,
    private val getAgentLogsUseCase: GetAgentLogsUseCase,
    private val getProfileUseCase: GetProfileUseCase
) : ViewModel() {

    val sessionState: StateFlow<AgentSessionState> = agentSessionManager.state

    private val _logs = MutableStateFlow<List<AgentLog>>(emptyList())
    val logs = _logs.asStateFlow()

    init {
        loadRecentLogs(60)
    }

    fun startSession(context: Context? = null) {
        viewModelScope.launch {
            val profile = getProfileUseCase.getOnce()
            val config = if (profile != null) {
                AutoApplyConfig(
                    maxApplications = profile.agentSettings.dailyLimit.coerceIn(20, 30),
                    keywords = profile.targetRole.split("/", ",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Java", "Spring Boot") },
                    locations = profile.preferredLocation.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Chennai", "Remote") },
                    minMatchScore = profile.agentSettings.minMatchScore,
                    enabledSources = profile.agentSettings.enabledSites.ifEmpty { listOf("naukri", "indeed", "linkedin", "workday") },
                    autoMode = profile.agentSettings.autoMode
                )
            } else {
                AutoApplyConfig(maxApplications = 25)
            }
            agentSessionManager.startSession(config)
            context?.let { ctx ->
                AutoApplyWorker.schedule(ctx)
                try {
                    val intent = Intent(ctx, AgentForegroundService::class.java).apply {
                        action = AgentForegroundService.ACTION_START
                    }
                    ctx.startForegroundService(intent)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun pauseAgent() = agentSessionManager.pauseSession()

    fun resumeAgent() = agentSessionManager.resumeSession()

    fun stopAgent(context: Context? = null) {
        agentSessionManager.stopSession()
        context?.let { ctx ->
            try {
                ctx.startService(Intent(ctx, AgentForegroundService::class.java).apply {
                    action = AgentForegroundService.ACTION_STOP
                })
            } catch (_: Exception) {
            }
        }
    }

    fun takeManualControl() = agentSessionManager.takeManualControl()

    fun returnControlToAgent() = agentSessionManager.returnControlToAgent()

    fun skipIntervention() = agentSessionManager.skipCurrentIntervention()

    fun retrySession() = agentSessionManager.retryLastSession()

    fun loadRecentLogs(limit: Int = 60) {
        viewModelScope.launch {
            getAgentLogsUseCase.getRecentLogs(limit).collect { recent ->
                _logs.value = recent
            }
        }
    }

    fun getWebViewManager(): AgentWebViewManager = agentSessionManager.webViewManager
}
