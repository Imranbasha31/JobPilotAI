package com.jobpilot.ai.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AgentPhase {
    IDLE,
    LOADING,
    RUNNING,
    PAUSED,
    WAITING_FOR_USER,
    MANUAL_CONTROL,
    COMPLETED,
    ERROR
}

@Serializable
enum class InterventionType {
    LOGIN,
    CAPTCHA,
    OTP,
    VERIFICATION,
    FILE_UPLOAD
}

enum class InterventionDecision {
    RESUME,
    SKIP,
    STOP
}

@Serializable
data class InterventionRequest(
    val type: InterventionType,
    val title: String,
    val message: String,
    val jobTitle: String,
    val company: String,
    val url: String
)

@Serializable
data class SixHourReport(
    val reportId: String,
    val generatedAt: Long,
    val windowStart: Long,
    val windowEnd: Long,
    val discoveredCount: Int = 0,
    val evaluatedCount: Int = 0,
    val shortlistedCount: Int = 0,
    val confirmedApplications: Int,
    val unverifiedApplications: Int = 0,
    val targetApplications: Int,
    val failedApplications: Int,
    val skippedDuplicates: Int,
    val awaitingReviewCount: Int = 0,
    val roleBreakdown: Map<String, Int>,
    val topMatches: List<String>,
    val nextReportAt: Long,
    val summaryText: String
)

@Serializable
data class AgentSessionState(
    val sessionId: String = "",
    val phase: AgentPhase = AgentPhase.IDLE,
    val currentWebsite: String = "",
    val currentUrl: String = "",
    val currentTask: String = "",
    val currentAction: String = "",
    val aiSummary: String = "",
    val appliedCount: Int = 0,
    val failedCount: Int = 0,
    val pendingCount: Int = 0,
    val skippedCount: Int = 0,
    val totalTarget: Int = 25,
    val progressPercent: Int = 0,
    val intervention: InterventionRequest? = null,
    val errorMessage: String? = null,
    val latestReport: SixHourReport? = null,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)
