package com.jobpilot.ai.di

import androidx.lifecycle.ViewModelProvider
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.domain.usecase.ApplyToJobUseCase
import com.jobpilot.ai.domain.usecase.GetApplicationStatsUseCase
import com.jobpilot.ai.domain.usecase.GetApplicationsUseCase
import com.jobpilot.ai.domain.usecase.GetJobsUseCase
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.domain.usecase.ScoreJobMatchUseCase
import com.jobpilot.ai.domain.usecase.SearchJobsUseCase
import com.jobpilot.ai.domain.usecase.SaveJobUseCase
import com.jobpilot.ai.domain.usecase.UpdateApplicationStatusUseCase
import com.jobpilot.ai.domain.usecase.UploadResumeUseCase
import com.jobpilot.ai.domain.usecase.GetAgentLogsUseCase
import com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel
import com.jobpilot.ai.presentation.apiconfig.AiConnectionsViewModel
import com.jobpilot.ai.presentation.chat.ChatViewModel
import com.jobpilot.ai.presentation.jobs.JobsViewModel
import com.jobpilot.ai.presentation.profile.ProfileViewModel
import com.jobpilot.ai.presentation.tracker.TrackerViewModel
import com.jobpilot.ai.service.AgentSessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ViewModelModule {

    @Provides
    @Singleton
    @Named("chat")
    fun provideChatViewModelFactory(
        agentSessionManager: AgentSessionManager,
        getProfileUseCase: GetProfileUseCase,
        aiProviderRepository: AiProviderRepository
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == ChatViewModel::class.java) {
                return ChatViewModel(agentSessionManager, getProfileUseCase, aiProviderRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    @Named("agent_live")
    fun provideAgentLiveViewModelFactory(
        agentSessionManager: AgentSessionManager,
        getAgentLogsUseCase: GetAgentLogsUseCase,
        getProfileUseCase: GetProfileUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == AgentLiveViewModel::class.java) {
                return AgentLiveViewModel(agentSessionManager, getAgentLogsUseCase, getProfileUseCase) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    @Named("jobs")
    fun provideJobsViewModelFactory(
        searchJobsUseCase: SearchJobsUseCase,
        getJobsUseCase: GetJobsUseCase,
        saveJobUseCase: SaveJobUseCase,
        applyToJobUseCase: ApplyToJobUseCase,
        scoreJobMatchUseCase: ScoreJobMatchUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == JobsViewModel::class.java) {
                return JobsViewModel(
                    searchJobsUseCase,
                    getJobsUseCase,
                    saveJobUseCase,
                    applyToJobUseCase,
                    scoreJobMatchUseCase
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    @Named("tracker")
    fun provideTrackerViewModelFactory(
        getApplicationsUseCase: GetApplicationsUseCase,
        updateApplicationStatusUseCase: UpdateApplicationStatusUseCase,
        getApplicationStatsUseCase: GetApplicationStatsUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == TrackerViewModel::class.java) {
                return TrackerViewModel(
                    getApplicationsUseCase,
                    updateApplicationStatusUseCase,
                    getApplicationStatsUseCase
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    @Named("profile")
    fun provideProfileViewModelFactory(
        getProfileUseCase: GetProfileUseCase,
        updateProfileUseCase: com.jobpilot.ai.domain.usecase.UpdateProfileUseCase,
        uploadResumeUseCase: UploadResumeUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == ProfileViewModel::class.java) {
                return ProfileViewModel(
                    getProfileUseCase,
                    updateProfileUseCase,
                    uploadResumeUseCase
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    @Named("ai_connections")
    fun provideAiConnectionsViewModelFactory(
        aiProviderRepository: AiProviderRepository
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass == AiConnectionsViewModel::class.java) {
                return AiConnectionsViewModel(aiProviderRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
