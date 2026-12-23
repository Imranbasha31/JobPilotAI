package com.jobpilot.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.jobpilot.ai.data.local.converter.Converters
import kotlinx.serialization.Serializable

@Entity(tableName = "profile")
@Serializable
@TypeConverters(Converters::class)
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "Imran Basha",
    val targetRole: String = "Java Backend / Full Stack Developer - Fresher",
    val preferredLocation: String = "Chennai, India",
    val openToRemote: Boolean = true,
    val openToHybrid: Boolean = true,
    val openToOnSite: Boolean = true,
    val openToRelocate: Boolean = true,
    val education: String = "B.Sc Computer Science, 2026",
    val training: String = "QSpiders Chennai, 6-8 months Software Developer Training",
    val experienceYears: Int = 0,
    val relevantExperienceYears: Int = 1,
    val availability: String = "Immediate Joiner, Full-time",
    val skills: List<String> = listOf(
        "Java", "Spring Boot", "Hibernate ORM", "JDBC", "REST APIs",
        "Microservices", "SQL", "MySQL", "MongoDB", "Microsoft Azure",
        "Docker", "Kubernetes", "Postman", "JUnit", "API Testing",
        "Manual Testing", "Debugging", "Git", "GitHub", "OOP", "MVC",
        "SDLC", "Agile", "DSA"
    ),
    val projects: List<ProjectEntity> = listOf(
        ProjectEntity(
            name = "ApprovIQ - Digital Leave Approval System",
            description = "Spring Boot MVC application with role-based access control, 50+ Postman tests, 8 defects fixed",
            technologies = listOf("Spring Boot", "MVC", "Postman", "JUnit"),
            link = ""
        )
    ),
    val linkedinUrl: String = "https://linkedin.com/in/imranbasha021",
    val githubUrl: String = "https://github.com/Imranbasha31",
    val portfolioUrl: String = "https://imran-basha-dev-portfolio.vercel.app",
    val currentCtc: String = "1 LPA",
    val expectedCtc: String = "4 LPA",
    val noticePeriod: String = "Immediate",
    val workAuthorization: String = "Authorized to work in India, No sponsorship required",
    val resumePath: String = "",
    val resumeFileName: String = "",
    val answersBank: Map<String, String> = mapOf(
        "why_this_company" to "I'm passionate about building scalable backend systems and your company's mission aligns with my career goals.",
        "strength" to "Quick learner with strong problem-solving skills, expertise in Java/Spring Boot ecosystem, and hands-on experience with cloud technologies.",
        "relocation" to "Open to relocation anywhere in India. Immediate joiner with no notice period.",
        "notice_period" to "Immediate - currently available to join.",
        "expected_salary" to "4 LPA, negotiable based on role and responsibilities.",
        "availability" to "Available for immediate joining. Open to full-time, hybrid, or remote positions."
    ),
    val agentSettings: AgentSettingsEntity = AgentSettingsEntity(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ProjectEntity(
    val name: String = "",
    val description: String = "",
    val technologies: List<String> = emptyList(),
    val link: String = ""
)

@Serializable
data class AgentSettingsEntity(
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