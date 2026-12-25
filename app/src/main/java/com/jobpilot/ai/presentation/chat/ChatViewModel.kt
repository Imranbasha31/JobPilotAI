package com.jobpilot.ai.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.domain.model.AutoApplyConfig
import com.jobpilot.ai.domain.model.ChatMessage
import com.jobpilot.ai.domain.model.MessageType
import com.jobpilot.ai.domain.prompt.AgentTrainingSpec
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.service.AgentSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel(
    private val agentSessionManager: AgentSessionManager,
    private val getProfileUseCase: GetProfileUseCase,
    private val aiProviderRepository: AiProviderRepository
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                content = "Hi! I'm JobPilot AI. I can search jobs, auto-apply in the live browser, generate tailored cover letters, and send 6-hour progress reports.",
                isUser = false,
                type = MessageType.SYSTEM
            )
        )
    )
    val messages = _messages.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping = _isTyping.asStateFlow()

    private val _suggestions = MutableStateFlow(
        listOf(
            "Apply to 25 Java jobs",
            "Show 6-hour report",
            "Find Workday jobs",
            "Tailor my resume"
        )
    )
    val suggestions = _suggestions.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            val profile = getProfileUseCase.getOnce()
            if (profile != null) {
                val activeProvider = aiProviderRepository.getPrimaryProvider()?.name ?: "Local Fallback"
                addSystemMessage("Profile ready: ${profile.fullName} (${profile.targetRole}) • AI: $activeProvider")
            }
        }
    }

    fun sendMessage(text: String) {
        val userMessage = ChatMessage(content = text, isUser = true)
        _messages.value = _messages.value + userMessage
        _isTyping.value = true
        processUserMessage(text)
    }

    private fun processUserMessage(text: String) {
        viewModelScope.launch {
            val lower = text.lowercase()
            when {
                lower.contains("report") -> {
                    val report = agentSessionManager.state.value.latestReport
                    val reply = report?.summaryText
                        ?: "No 6-hour report generated yet. Start an auto-apply session in the Agent tab to generate your first report."
                    _isTyping.value = false
                    _messages.value = _messages.value + ChatMessage(content = reply, isUser = false, type = MessageType.AGENT_LOG)
                }
                lower.contains("apply") && (lower.contains("job") || lower.contains("jobs")) -> {
                    triggerAutoApply()
                    _isTyping.value = false
                    _messages.value = _messages.value + ChatMessage(
                        content = "Started the automated job application workflow. Open the Agent tab to watch the live browser, logs, and intervention prompts.",
                        isUser = false,
                        type = MessageType.AGENT_LOG
                    )
                }
                else -> {
                    val profile = getProfileUseCase.getOnce()
                    val systemPrompt = "${AgentTrainingSpec.MASTER_SYSTEM_PROMPT}\n\nUser profile: ${profile?.fullName ?: "User"} (${profile?.targetRole ?: "Developer"}), skills: ${profile?.skills?.take(10)?.joinToString(", ").orEmpty()}."
                    val aiResult = aiProviderRepository.generateWithFallback(
                        systemPrompt = systemPrompt,
                        userPrompt = text,
                        temperature = 0.4f,
                        maxTokens = 300
                    )
                    val reply = aiResult.fold(
                        onSuccess = { "${it.content}\n\n— ${it.providerName}" },
                        onFailure = {
                            "I can help you auto-apply to jobs, inspect your 6-hour application report, or tailor your resume. Configure an AI API key in Profile → AI API Connections for full AI chat."
                        }
                    )
                    _isTyping.value = false
                    _messages.value = _messages.value + ChatMessage(content = reply, isUser = false, type = MessageType.TEXT)
                }
            }
        }
    }

    private suspend fun triggerAutoApply() {
        val profile = getProfileUseCase.getOnce()
        val config = if (profile != null) {
            AutoApplyConfig(
                maxApplications = profile.agentSettings.dailyLimit.coerceIn(20, 30),
                minMatchScore = profile.agentSettings.minMatchScore,
                enabledSources = profile.agentSettings.enabledSites,
                autoMode = profile.agentSettings.autoMode
            )
        } else {
            AutoApplyConfig(maxApplications = 25)
        }
        agentSessionManager.startSession(config)
        addSystemMessage("Auto-apply session started (target: ${config.maxApplications} jobs).")
    }

    fun onSuggestionClick(suggestion: String) {
        sendMessage(suggestion)
    }

    private fun addSystemMessage(text: String) {
        _messages.value = _messages.value + ChatMessage(
            content = text,
            isUser = false,
            type = MessageType.SYSTEM
        )
    }
}
