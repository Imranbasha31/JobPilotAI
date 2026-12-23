package com.jobpilot.ai.domain.repository

import com.jobpilot.ai.domain.model.AgentLog
import kotlinx.coroutines.flow.Flow

interface AgentLogRepository {
    fun getLogsBySession(sessionId: String): Flow<List<AgentLog>>
    fun getRecentLogs(limit: Int): Flow<List<AgentLog>>
    fun getLogsByJob(jobId: String): Flow<List<AgentLog>>
    suspend fun logAction(log: AgentLog)
    suspend fun logActions(logs: List<AgentLog>)
    suspend fun clearOldLogs(olderThan: Long)
    suspend fun clearAllLogs()
}