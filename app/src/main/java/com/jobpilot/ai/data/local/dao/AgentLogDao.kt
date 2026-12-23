package com.jobpilot.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import com.jobpilot.ai.data.local.entity.AgentLogEntity

@Dao
interface AgentLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AgentLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<AgentLogEntity>)

    @Query("SELECT * FROM agent_logs WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    fun getLogsBySession(sessionId: String): Flow<List<AgentLogEntity>>

    @Query("SELECT * FROM agent_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<AgentLogEntity>>

    @Query("SELECT * FROM agent_logs WHERE jobId = :jobId ORDER BY timestamp DESC")
    fun getLogsByJob(jobId: String): Flow<List<AgentLogEntity>>

    @Query("DELETE FROM agent_logs WHERE timestamp < :olderThan")
    suspend fun deleteOldLogs(olderThan: Long)

    @Query("DELETE FROM agent_logs")
    suspend fun clearAllLogs()
}