package com.jobpilot.ai.di

import com.jobpilot.ai.domain.usecase.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun provideSearchJobsUseCase(repository: com.jobpilot.ai.domain.repository.JobRepository): SearchJobsUseCase {
        return SearchJobsUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetJobsUseCase(repository: com.jobpilot.ai.domain.repository.JobRepository): GetJobsUseCase {
        return GetJobsUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideSaveJobUseCase(repository: com.jobpilot.ai.domain.repository.JobRepository): SaveJobUseCase {
        return SaveJobUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideApplyToJobUseCase(repository: com.jobpilot.ai.domain.repository.JobRepository): ApplyToJobUseCase {
        return ApplyToJobUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideScoreJobMatchUseCase(repository: com.jobpilot.ai.domain.repository.JobRepository): ScoreJobMatchUseCase {
        return ScoreJobMatchUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetProfileUseCase(repository: com.jobpilot.ai.domain.repository.ProfileRepository): GetProfileUseCase {
        return GetProfileUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideUpdateProfileUseCase(repository: com.jobpilot.ai.domain.repository.ProfileRepository): UpdateProfileUseCase {
        return UpdateProfileUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideUploadResumeUseCase(repository: com.jobpilot.ai.domain.repository.ProfileRepository): UploadResumeUseCase {
        return UploadResumeUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetApplicationsUseCase(repository: com.jobpilot.ai.domain.repository.ApplicationRepository): GetApplicationsUseCase {
        return GetApplicationsUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideUpdateApplicationStatusUseCase(repository: com.jobpilot.ai.domain.repository.ApplicationRepository): UpdateApplicationStatusUseCase {
        return UpdateApplicationStatusUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetApplicationStatsUseCase(repository: com.jobpilot.ai.domain.repository.ApplicationRepository): GetApplicationStatsUseCase {
        return GetApplicationStatsUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideLogAgentActionUseCase(repository: com.jobpilot.ai.domain.repository.AgentLogRepository): LogAgentActionUseCase {
        return LogAgentActionUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetAgentLogsUseCase(repository: com.jobpilot.ai.domain.repository.AgentLogRepository): GetAgentLogsUseCase {
        return GetAgentLogsUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideStartAutoApplyUseCase(
        jobRepository: com.jobpilot.ai.domain.repository.JobRepository,
        profileRepository: com.jobpilot.ai.domain.repository.ProfileRepository,
        applicationRepository: com.jobpilot.ai.domain.repository.ApplicationRepository,
        agentLogRepository: com.jobpilot.ai.domain.repository.AgentLogRepository
    ): StartAutoApplyUseCase {
        return StartAutoApplyUseCase(
            jobRepository,
            profileRepository,
            applicationRepository,
            agentLogRepository
        )
    }
}