package com.jobpilot.ai.data.repository

import com.jobpilot.ai.data.local.dao.AgentLogDao
import com.jobpilot.ai.data.local.entity.AgentLogEntity
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.repository.AgentLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgentLogRepositoryImpl @Inject constructor(
    private val agentLogDao: AgentLogDao
) : AgentLogRepository {

    override fun getLogsBySession(sessionId: String): Flow<List<AgentLog>> = agentLogDao.getLogsBySession(sessionId).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getRecentLogs(limit: Int): Flow<List<AgentLog>> = agentLogDao.getRecentLogs(limit).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override fun getLogsByJob(jobId: String): Flow<List<AgentLog>> = agentLogDao.getLogsByJob(jobId).map { entities ->
        entities.map { entityToDomain(it) }
    }

    override suspend fun logAction(log: AgentLog) {
        val entity = domainToEntity(log)
        agentLogDao.insert(entity)
    }

    override suspend fun logActions(logs: List<AgentLog>) {
        val entities = logs.map { domainToEntity(it) }
        agentLogDao.insertAll(entities)
    }

    override suspend fun clearOldLogs(olderThan: Long) {
        agentLogDao.deleteOldLogs(olderThan)
    }

    override suspend fun clearAllLogs() {
        agentLogDao.clearAllLogs()
    }

    private fun entityToDomain(entity: AgentLogEntity): AgentLog {
        return AgentLog(
            id = entity.id,
            sessionId = entity.sessionId,
            timestamp = entity.timestamp,
            action = entity.action,
            details = entity.details,
            status = entity.status,
            jobId = entity.jobId,
            url = entity.url,
            screenshotPath = entity.screenshotPath
        )
    }

    private fun domainToEntity(log: AgentLog): AgentLogEntity {
        return AgentLogEntity(
            id = log.id,
            sessionId = log.sessionId,
            timestamp = log.timestamp,
            action = log.action,
            details = log.details,
            status = log.status,
            jobId = log.jobId,
            url = log.url,
            screenshotPath = log.screenshotPath
        )
    }
}