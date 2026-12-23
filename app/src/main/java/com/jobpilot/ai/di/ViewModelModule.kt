package com.jobpilot.ai.di

import androidx.lifecycle.ViewModelProvider
import com.jobpilot.ai.presentation.chat.ChatViewModel
import com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel
import com.jobpilot.ai.presentation.jobs.JobsViewModel
import com.jobpilot.ai.presentation.tracker.TrackerViewModel
import com.jobpilot.ai.presentation.profile.ProfileViewModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ViewModelModule {

    @Provides
    @Singleton
    fun provideChatViewModelFactory(
        startAutoApplyUseCase: StartAutoApplyUseCase,
        getProfileUseCase: GetProfileUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel?> create(modelClass: Class<T>): T {
            if (modelClass == ChatViewModel::class.java) {
                return ChatViewModel(startAutoApplyUseCase, getProfileUseCase) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    fun provideAgentLiveViewModelFactory(
        startAutoApplyUseCase: StartAutoApplyUseCase,
        getAgentLogsUseCase: GetAgentLogsUseCase,
        logAgentActionUseCase: LogAgentActionUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel?> create(modelClass: Class<T>): T {
            if (modelClass == AgentLiveViewModel::class.java) {
                return AgentLiveViewModel(startAutoApplyUseCase, getAgentLogsUseCase, logAgentActionUseCase) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }

    @Provides
    @Singleton
    fun provideJobsViewModelFactory(
        searchJobsUseCase: SearchJobsUseCase,
        getJobsUseCase: GetJobsUseCase,
        saveJobUseCase: SaveJobUseCase,
        applyToJobUseCase: ApplyToJobUseCase,
        scoreJobMatchUseCase: ScoreJobMatchUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel?> create(modelClass: Class<T>): T {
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
    fun provideTrackerViewModelFactory(
        getApplicationsUseCase: GetApplicationsUseCase,
        updateApplicationStatusUseCase: UpdateApplicationStatusUseCase,
        getApplicationStatsUseCase: GetApplicationStatsUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel?> create(modelClass: Class<T>): T {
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
    fun provideProfileViewModelFactory(
        getProfileUseCase: GetProfileUseCase,
        updateProfileUseCase: UpdateProfileUseCase,
        uploadResumeUseCase: UploadResumeUseCase
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel?> create(modelClass: Class<T>): T {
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
}