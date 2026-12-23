package com.jobpilot.ai.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
import com.jobpilot.ai.domain.model.ChatMessage
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.domain.usecase.StartAutoApplyUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ChatViewModel(
    private val startAutoApplyUseCase: StartAutoApplyUseCase,
    private val getProfileUseCase: GetProfileUseCase
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage(
            content = "Hi! I'm JobPilot AI. I can help you find and apply to jobs automatically. What would you like me to do?",
            isUser = false,
            type = com.jobpilot.ai.domain.model.MessageType.SYSTEM
        )
    ))
    val messages = _messages.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping = _isTyping.asStateFlow()

    private val _suggestions = MutableStateFlow<List<String>>(listOf(
        "Apply to 20 Java jobs today",
        "Show my tracker",
        "Find Workday jobs",
        "Tailor my resume"
    ))
    val suggestions = _suggestions.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            val profile = getProfileUseCase.getOnce()
            if (profile != null) {
                addSystemMessage("Profile loaded: ${profile.fullName} - ${profile.targetRole}")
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
            // Simulate AI processing
            delay(500)
            
            val lowerText = text.lowercase()
            var response = ""
            var shouldTriggerAutoApply = false
            
            if (lowerText.contains("apply") && (lowerText.contains("job") || lowerText.contains("jobs"))) {
                shouldTriggerAutoApply = true
                response = "I'll start applying to jobs for you. Let me fetch your profile and search for matching positions."
            } else if (lowerText.contains("tracker") || lowerText.contains("application")) {
                response = "Opening your application tracker..."
            } else if (lowerText.contains("workday")) {
                response = "Searching for Workday job postings..."
            } else if (lowerText.contains("resume") || lowerText.contains("cv")) {
                response = "I can help tailor your resume for specific roles. Which job are you targeting?"
            } else if (lowerText.contains("search") || lowerText.contains("find")) {
                response = "Searching for jobs matching your profile..."
            } else if (lowerText.contains("profile") || lowerText.contains("settings")) {
                response = "Opening your profile vault..."
            } else {
                response = "I understand. Let me help you with that. You can ask me to apply to jobs, show your tracker, search for positions, or manage your profile."
            }
            
            _isTyping.value = false
            
            val agentMessage = ChatMessage(
                content = response,
                isUser = false,
                type = if (shouldTriggerAutoApply) com.jobpilot.ai.domain.model.MessageType.AGENT_LOG else com.jobpilot.ai.domain.model.MessageType.TEXT
            )
            _messages.value = _messages.value + agentMessage
            
            if (shouldTriggerAutoApply) {
                triggerAutoApply()
            }
        }
    }

    private fun triggerAutoApply() {
        viewModelScope.launch {
            val profile = getProfileUseCase.getOnce()
            profile?.let { prof ->
                val config = com.jobpilot.ai.domain.model.AutoApplyConfig(
                    maxApplications = prof.agentSettings.dailyLimit,
                    minMatchScore = prof.agentSettings.minMatchScore,
                    enabledSources = prof.agentSettings.enabledSites,
                    autoMode = prof.agentSettings.autoMode
                )
                
                // This would start the foreground service
                addSystemMessage("Starting auto-apply with ${config.maxApplications} max applications...")
            }
        }
    }

    fun onSuggestionClick(suggestion: String) {
        sendMessage(suggestion)
    }

    private fun addSystemMessage(text: String) {
        val message = ChatMessage(
            content = text,
            isUser = false,
            type = com.jobpilot.ai.domain.model.MessageType.SYSTEM
        )
        _messages.value = _messages.value + message
    }
}