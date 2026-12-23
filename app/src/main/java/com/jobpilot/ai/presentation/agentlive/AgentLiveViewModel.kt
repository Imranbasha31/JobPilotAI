package com.jobpilot.ai.presentation.agentlive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.model.Job
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.usecase.GetAgentLogsUseCase
import com.jobpilot.ai.domain.usecase.LogAgentActionUseCase
import com.jobpilot.ai.domain.usecase.StartAutoApplyUseCase
import com.jobpilot.ai.service.AgentWebViewManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AgentLiveViewModel(
    private val startAutoApplyUseCase: StartAutoApplyUseCase,
    private val getAgentLogsUseCase: GetAgentLogsUseCase,
    private val logAgentActionUseCase: LogAgentActionUseCase,
    private val webViewManager: AgentWebViewManager
) : ViewModel() {

    private val _status = MutableStateFlow("Idle")
    val status = _status.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress = _progress.asStateFlow()

    private val _currentJob = MutableStateFlow("")
    val currentJob = _currentJob.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning = _isRunning.asStateFlow()

    private val _logs = MutableStateFlow<List<AgentLog>>(emptyList())
    val logs = _logs.asStateFlow()

    private val _currentUrl = MutableStateFlow("")
    val currentUrl = _currentUrl.asStateFlow()

    fun startAutoApply(config: AutoApplyConfig, profile: Profile, jobs: List<Job>) {
        _isRunning.value = true
        _status.value = "Starting..."
        _progress.value = 0

        startAutoApplyUseCase.invoke(
            config = config,
            scope = viewModelScope,
            onProgress = { current, total, jobName ->
                _progress.value = (current * 100 / total.coerceAtLeast(1))
                _currentJob.value = jobName
                _status.value = "Applying to $jobName ($current/$total)"
            },
            onLog = { sessionId, action, details ->
                val log = AgentLog(
                    id = System.currentTimeMillis(),
                    sessionId = sessionId,
                    timestamp = System.currentTimeMillis(),
                    action = action,
                    details = details,
                    status = "INFO",
                    jobId = "",
                    url = _currentUrl.value
                )
                logAgentActionUseCase(log)
                _logs.value = _logs.value + log
            },
            onComplete = { applied, failed ->
                _isRunning.value = false
                _status.value = if (applied > 0) "Completed: $applied applied, $failed failed" else "Completed with errors"
                _progress.value = 100
            }
        )
    }

    fun pauseAgent() {
        // Implementation would call service pause
        _status.value = "Paused"
    }

    fun resumeAgent() {
        // Implementation would call service resume
        _status.value = "Resuming..."
    }

    fun stopAgent() {
        _isRunning.value = false
        _status.value = "Stopped"
        _progress.value = 0
        _currentJob.value = ""
    }

    fun loadLogs(sessionId: String) {
        viewModelScope.launch {
            getAgentLogsUseCase.getLogsBySession(sessionId).collect { logs ->
                _logs.value = logs
            }
        }
    }

    fun loadRecentLogs(limit: Int = 50) {
        viewModelScope.launch {
            getAgentLogsUseCase.getRecentLogs(limit).collect { logs ->
                _logs.value = logs
            }
        }
    }

    fun updateUrl(url: String) {
        _currentUrl.value = url
    }

    fun getWebViewManager(): AgentWebViewManager {
        return webViewManager
    }
}