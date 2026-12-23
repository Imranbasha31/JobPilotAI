package com.jobpilot.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.jobpilot.ai.data.local.converter.Converters
import com.jobpilot.ai.data.local.dao.AgentLogDao
import com.jobpilot.ai.data.local.dao.ApplicationDao
import com.jobpilot.ai.data.local.dao.JobDao
import com.jobpilot.ai.data.local.dao.ProfileDao
import com.jobpilot.ai.data.local.entity.AgentLogEntity
import com.jobpilot.ai.data.local.entity.ApplicationEntity
import com.jobpilot.ai.data.local.entity.JobEntity
import com.jobpilot.ai.data.local.entity.LearnedSelectorEntity
import com.jobpilot.ai.data.local.entity.ProfileEntity

@Database(
    entities = [
        JobEntity::class,
        ApplicationEntity::class,
        ProfileEntity::class,
        AgentLogEntity::class,
        LearnedSelectorEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class JobPilotDatabase : RoomDatabase() {
    abstract fun jobDao(): JobDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun profileDao(): ProfileDao
    abstract fun agentLogDao(): AgentLogDao
    abstract fun learnedSelectorDao(): LearnedSelectorDao

    companion object {
        @Volatile private var INSTANCE: JobPilotDatabase? = null

        fun getInstance(context: Context): JobPilotDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JobPilotDatabase::class.java,
                    "jobpilot_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}