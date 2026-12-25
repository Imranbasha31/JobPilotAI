package com.jobpilot.ai.di

import android.content.Context
import com.jobpilot.ai.data.local.dao.AgentLogDao
import com.jobpilot.ai.data.local.dao.ApplicationDao
import com.jobpilot.ai.data.local.dao.JobDao
import com.jobpilot.ai.data.local.dao.ProfileDao
import com.jobpilot.ai.data.remote.api.JobSearchApiService
import com.jobpilot.ai.data.remote.api.NimApiService
import com.jobpilot.ai.data.remote.datasource.JobRemoteDataSource
import com.jobpilot.ai.data.remote.datasource.NimRemoteDataSource
import com.jobpilot.ai.data.repository.JobRepositoryImpl
import com.jobpilot.ai.data.repository.AiProviderRepository
import com.jobpilot.ai.data.repository.ProfileRepositoryImpl
import com.jobpilot.ai.data.repository.ApplicationRepositoryImpl
import com.jobpilot.ai.data.repository.AgentLogRepositoryImpl
import com.jobpilot.ai.domain.repository.JobRepository
import com.jobpilot.ai.domain.repository.ProfileRepository
import com.jobpilot.ai.domain.repository.ApplicationRepository
import com.jobpilot.ai.domain.repository.AgentLogRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideJobRemoteDataSource(apiService: JobSearchApiService): JobRemoteDataSource {
        return JobRemoteDataSource(apiService)
    }

    @Provides
    @Singleton
    fun provideNimRemoteDataSource(apiService: NimApiService): NimRemoteDataSource {
        return NimRemoteDataSource(apiService)
    }

    @Provides
    @Singleton
    fun provideJobRepository(
        jobDao: JobDao,
        jobRemoteDataSource: JobRemoteDataSource,
        nimRemoteDataSource: NimRemoteDataSource,
        aiProviderRepository: AiProviderRepository
    ): JobRepository {
        return JobRepositoryImpl(jobDao, jobRemoteDataSource, nimRemoteDataSource, aiProviderRepository)
    }

    @Provides
    @Singleton
    fun provideProfileRepository(
        profileDao: ProfileDao,
        @ApplicationContext context: Context
    ): ProfileRepository {
        return ProfileRepositoryImpl(profileDao, context)
    }

    @Provides
    @Singleton
    fun provideApplicationRepository(applicationDao: ApplicationDao): ApplicationRepository {
        return ApplicationRepositoryImpl(applicationDao)
    }

    @Provides
    @Singleton
    fun provideAgentLogRepository(agentLogDao: AgentLogDao): AgentLogRepository {
        return AgentLogRepositoryImpl(agentLogDao)
    }
}