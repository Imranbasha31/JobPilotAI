package com.jobpilot.ai.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class JobSearchRequest(
    val query: String = "",
    val location: String = "",
    val radius: Int = 50,
    val page: Int = 1,
    val pageSize: Int = 20,
    val filters: JobSearchFilters = JobSearchFilters()
)

@Serializable
data class JobSearchFilters(
    val salaryMin: Int = 0,
    val salaryMax: Int = 0,
    val jobType: String = "",
    val workMode: String = "",
    val experienceLevel: String = "",
    val postedWithinDays: Int = 30,
    val companySize: String = "",
    val industry: String = ""
)

@Serializable
data class JobSearchResponse(
    val jobs: List<RemoteJob> = emptyList(),
    val totalCount: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 20,
    val hasMore: Boolean = false
)

@Serializable
data class RemoteJob(
    val id: String = "",
    val title: String = "",
    val company: String = "",
    val companyLogoUrl: String = "",
    val location: String = "",
    val salaryMin: Int = 0,
    val salaryMax: Int = 0,
    val salaryCurrency: String = "INR",
    val jobType: String = "FULL_TIME",
    val workMode: String = "ON_SITE",
    val description: String = "",
    val requirements: String = "",
    val source: String = "",
    val sourceUrl: String = "",
    val sourceJobId: String = "",
    val postedDate: Long = 0,
    val benefits: List<String> = emptyList(),
    val skills: List<String> = emptyList()
)

@Serializable
data class JobDetailResponse(
    val job: RemoteJob? = null,
    val applyUrl: String = "",
    val applicationForm: ApplicationForm? = null
)

@Serializable
data class ApplicationForm(
    val fields: List<FormField> = emptyList(),
    val requiredFields: List<String> = emptyList()
)

@Serializable
data class FormField(
    val name: String = "",
    val label: String = "",
    val type: String = "text",
    val required: Boolean = false,
    val options: List<String> = emptyList(),
    val placeholder: String = ""
)