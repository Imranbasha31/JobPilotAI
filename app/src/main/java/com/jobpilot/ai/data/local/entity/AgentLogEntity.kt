package com.jobpilot.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "agent_logs")
@Serializable
data class AgentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val action: String = "",
    val details: String = "",
    val status: String = "INFO",
    val jobId: String = "",
    val url: String = "",
    val screenshotPath: String = ""
) {
    companion object {
        fun createSessionId(): String = "session_${System.currentTimeMillis()}"
    }
}