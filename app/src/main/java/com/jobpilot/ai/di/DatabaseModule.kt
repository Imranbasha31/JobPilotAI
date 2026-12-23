package com.jobpilot.ai.di

import android.content.Context
import com.jobpilot.ai.data.local.JobPilotDatabase
import com.jobpilot.ai.data.local.dao.AgentLogDao
import com.jobpilot.ai.data.local.dao.ApplicationDao
import com.jobpilot.ai.data.local.dao.JobDao
import com.jobpilot.ai.data.local.dao.LearnedSelectorDao
import com.jobpilot.ai.data.local.dao.ProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): JobPilotDatabase {
        return JobPilotDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideJobDao(database: JobPilotDatabase): JobDao = database.jobDao()

    @Provides
    @Singleton
    fun provideApplicationDao(database: JobPilotDatabase): ApplicationDao = database.applicationDao()

    @Provides
    @Singleton
    fun provideProfileDao(database: JobPilotDatabase): ProfileDao = database.profileDao()

    @Provides
    @Singleton
    fun provideAgentLogDao(database: JobPilotDatabase): AgentLogDao = database.agentLogDao()

    @Provides
    @Singleton
    fun provideLearnedSelectorDao(database: JobPilotDatabase): LearnedSelectorDao = database.learnedSelectorDao()
}