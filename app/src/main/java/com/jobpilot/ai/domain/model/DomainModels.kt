package com.jobpilot.ai.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Job(
    val id: String,
    val title: String,
    val company: String,
    val companyLogoUrl: String,
    val location: String,
    val salaryMin: Int,
    val salaryMax: Int,
    val salaryCurrency: String,
    val jobType: String,
    val workMode: String,
    val description: String,
    val requirements: String,
    val source: String,
    val sourceUrl: String,
    val sourceJobId: String,
    val postedDate: Long,
    val matchScore: Int = 0,
    val isApplied: Boolean = false,
    val isSaved: Boolean = false,
    val applicationId: String = "",
    val applicationStatus: String = "PENDING",
    val appliedDate: Long = 0,
    val interviewDate: Long = 0,
    val notes: String = ""
) {
    val salaryRange: String
        get() {
            if (salaryMin > 0 && salaryMax > 0) {
                return "₹${formatSalary(salaryMin)} - ₹${formatSalary(salaryMax)}"
            } else if (salaryMax > 0) {
                return "Up to ₹${formatSalary(salaryMax)}"
            } else if (salaryMin > 0) {
                return "From ₹${formatSalary(salaryMin)}"
            }
            return "Not disclosed"
        }

    private fun formatSalary(salary: Int): String {
        return when {
            salary >= 10000000 -> "%.1f Cr".format(salary / 10000000.0)
            salary >= 100000 -> "%.1f L".format(salary / 100000.0)
            else -> salary.toString()
        }
    }

    val matchScoreColor: Int
        get() = when {
            matchScore >= 80 -> 0xFF10B981.toInt() // Green
            matchScore >= 70 -> 0xFFF59E0B.toInt() // Yellow
            else -> 0xFFEF4444.toInt() // Red
        }

    val workModeDisplay: String
        get() = when (workMode.uppercase()) {
            "REMOTE" -> "🏠 Remote"
            "HYBRID" -> "🔄 Hybrid"
            "ON_SITE" -> "🏢 On-site"
            else -> workMode
        }
}

@Serializable
data class Application(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val company: String,
    val companyLogoUrl: String,
    val location: String,
    val salary: String,
    val source: String,
    val sourceUrl: String,
    val sourceJobId: String,
    val status: String,
    val appliedDate: Long,
    val interviewDate: Long,
    val interviewDetails: String,
    val resumeUsed: String,
    val coverLetterUsed: String,
    val matchScore: Int,
    val workdayJobId: String,
    val notes: String,
    val lastUpdated: Long
) {
    val statusColor: Int
        get() = when (status.uppercase()) {
            "APPLIED" -> 0xFF3B82F6.toInt()
            "INTERVIEW" -> 0xFF8B5CF6.toInt()
            "REJECTED" -> 0xFFEF4444.toInt()
            "PENDING" -> 0xFFF59E0B.toInt()
            "OFFER" -> 0xFF10B981.toInt()
            "NEED_ATTENTION" -> 0xFFF97316.toInt()
            else -> 0xFF6B7280.toInt()
        }

    val statusDisplay: String
        get() = when (status.uppercase()) {
            "APPLIED" -> "Applied"
            "INTERVIEW" -> "Interview"
            "REJECTED" -> "Rejected"
            "PENDING" -> "Pending"
            "OFFER" -> "Offer"
            "NEED_ATTENTION" -> "Need Attention"
            else -> status
        }
}

@Serializable
data class Profile(
    val fullName: String,
    val targetRole: String,
    val preferredLocation: String,
    val openToRemote: Boolean,
    val openToHybrid: Boolean,
    val openToOnSite: Boolean,
    val openToRelocate: Boolean,
    val education: String,
    val training: String,
    val experienceYears: Int,
    val relevantExperienceYears: Int,
    val availability: String,
    val skills: List<String>,
    val projects: List<Project>,
    val linkedinUrl: String,
    val githubUrl: String,
    val portfolioUrl: String,
    val currentCtc: String,
    val expectedCtc: String,
    val noticePeriod: String,
    val workAuthorization: String,
    val resumePath: String,
    val resumeFileName: String,
    val answersBank: Map<String, String>,
    val agentSettings: AgentSettings
)

@Serializable
data class Project(
    val name: String,
    val description: String,
    val technologies: List<String>,
    val link: String
)

@Serializable
data class AgentSettings(
    val dailyLimit: Int = 30,
    val maxPerSite: Int = 10,
    val minMatchScore: Int = 70,
    val autoMode: Boolean = true,
    val askMeMode: Boolean = false,
    val enabledSites: List<String> = listOf("naukri", "indeed", "linkedin", "workday", "glassdoor", "foundit"),
    val headlessMode: Boolean = true,
    val delayBetweenApplications: Long = 5000,
    val maxRetries: Int = 3
)

@Serializable
data class ApplicationStats(
    val applied: Int = 0,
    val interview: Int = 0,
    val rejected: Int = 0,
    val pending: Int = 0,
    val needAttention: Int = 0,
    val total: Int = 0
) {
    val applicationsNeedingAttention: Int
        get() = needAttention
}

@Serializable
data class AgentLog(
    val id: Long,
    val sessionId: String,
    val timestamp: Long,
    val action: String,
    val details: String,
    val status: String,
    val jobId: String,
    val url: String,
    val screenshotPath: String
) {
    val statusColor: Int
        get() = when (status.uppercase()) {
            "SUCCESS" -> 0xFF22C55E.toInt()
            "WARNING" -> 0xFFF59E0B.toInt()
            "ERROR" -> 0xFFEF4444.toInt()
            else -> 0xFF3B82F6.toInt()
        }
}

@Serializable
data class ChatMessage(
    val id: String = "msg_${System.currentTimeMillis()}",
    val content: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val type: MessageType = MessageType.TEXT
)

enum class MessageType {
    TEXT, SYSTEM, SUGGESTION, AGENT_LOG
}

@Serializable
data class AutoApplyConfig(
    val maxApplications: Int = 30,
    val keywords: List<String> = listOf("Java", "Spring Boot", "Backend", "Full Stack"),
    val locations: List<String> = listOf("Chennai", "Bangalore", "Hyderabad", "Pune", "Remote"),
    val minMatchScore: Int = 70,
    val enabledSources: List<String> = listOf("naukri", "indeed", "linkedin", "workday"),
    val autoMode: Boolean = true
)