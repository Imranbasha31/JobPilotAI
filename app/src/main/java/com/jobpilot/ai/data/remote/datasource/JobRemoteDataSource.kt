package com.jobpilot.ai.data.remote.datasource

import com.jobpilot.ai.data.remote.api.JobSearchApiService
import com.jobpilot.ai.data.remote.model.JobDetailResponse
import com.jobpilot.ai.data.remote.model.JobSearchRequest
import com.jobpilot.ai.data.remote.model.JobSearchResponse
import com.jobpilot.ai.data.remote.model.RemoteJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class JobRemoteDataSource(private val apiService: JobSearchApiService) {

    suspend fun searchJobs(request: JobSearchRequest): Result<JobSearchResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.searchJobs(request)
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun getJobDetail(id: String, source: String): Result<JobDetailResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getJobDetail(id, source)
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun getSupportedSources(): Result<List<String>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getSupportedSources()
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    // Fallback mock data for development/testing
    fun getMockJobs(query: String, location: String): List<RemoteJob> {
        return listOf(
            RemoteJob(
                id = "naukri_1",
                title = "Java Backend Developer",
                company = "TCS",
                companyLogoUrl = "https://logo.clearbit.com/tcs.com",
                location = "Chennai, Tamil Nadu",
                salaryMin = 300000,
                salaryMax = 600000,
                salaryCurrency = "INR",
                jobType = "FULL_TIME",
                workMode = "HYBRID",
                description = "We are looking for a Java Backend Developer with Spring Boot experience...",
                requirements = "Java, Spring Boot, Hibernate, SQL, REST APIs",
                source = "naukri",
                sourceUrl = "https://naukri.com/job-1",
                sourceJobId = "1",
                postedDate = System.currentTimeMillis() - 86400000,
                skills = listOf("Java", "Spring Boot", "Hibernate", "SQL", "REST APIs")
            ),
            RemoteJob(
                id = "indeed_1",
                title = "Full Stack Developer - Java/React",
                company = "Infosys",
                companyLogoUrl = "https://logo.clearbit.com/infosys.com",
                location = "Bangalore, Karnataka",
                salaryMin = 400000,
                salaryMax = 800000,
                salaryCurrency = "INR",
                jobType = "FULL_TIME",
                workMode = "REMOTE",
                description = "Full Stack Developer position with Java and React...",
                requirements = "Java, Spring Boot, React, JavaScript, SQL",
                source = "indeed",
                sourceUrl = "https://indeed.com/job-1",
                sourceJobId = "1",
                postedDate = System.currentTimeMillis() - 172800000,
                skills = listOf("Java", "Spring Boot", "React", "JavaScript", "SQL")
            ),
            RemoteJob(
                id = "linkedin_1",
                title = "Software Engineer - Java",
                company = "Wipro",
                companyLogoUrl = "https://logo.clearbit.com/wipro.com",
                location = "Hyderabad, Telangana",
                salaryMin = 350000,
                salaryMax = 700000,
                salaryCurrency = "INR",
                jobType = "FULL_TIME",
                workMode = "ON_SITE",
                description = "Software Engineer role focusing on Java backend development...",
                requirements = "Java, Spring Boot, Microservices, Docker, Kubernetes",
                source = "linkedin",
                sourceUrl = "https://linkedin.com/jobs/1",
                sourceJobId = "1",
                postedDate = System.currentTimeMillis() - 259200000,
                skills = listOf("Java", "Spring Boot", "Microservices", "Docker", "Kubernetes")
            ),
            RemoteJob(
                id = "workday_1",
                title = "Junior Java Developer",
                company = "Cognizant",
                companyLogoUrl = "https://logo.clearbit.com/cognizant.com",
                location = "Pune, Maharashtra",
                salaryMin = 300000,
                salaryMax = 550000,
                salaryCurrency = "INR",
                jobType = "FULL_TIME",
                workMode = "HYBRID",
                description = "Junior Java Developer position for freshers...",
                requirements = "Java, Spring Boot, SQL, Git, Agile",
                source = "workday",
                sourceUrl = "https://cognizant.wd1.myworkdayjobs.com/job-1",
                sourceJobId = "1",
                postedDate = System.currentTimeMillis() - 345600000,
                skills = listOf("Java", "Spring Boot", "SQL", "Git", "Agile")
            ),
            RemoteJob(
                id = "foundit_1",
                title = "Backend Developer - Java",
                company = "Tech Mahindra",
                companyLogoUrl = "https://logo.clearbit.com/techmahindra.com",
                location = "Chennai, Tamil Nadu",
                salaryMin = 350000,
                salaryMax = 650000,
                salaryCurrency = "INR",
                jobType = "FULL_TIME",
                workMode = "ON_SITE",
                description = "Backend Developer with strong Java and Spring Boot skills...",
                requirements = "Java, Spring Boot, Hibernate, REST APIs, MongoDB",
                source = "foundit",
                sourceUrl = "https://foundit.in/job-1",
                sourceJobId = "1",
                postedDate = System.currentTimeMillis() - 432000000,
                skills = listOf("Java", "Spring Boot", "Hibernate", "REST APIs", "MongoDB")
            )
        )
    }

    sealed class Result<out T> {
        data class Success<out T>(val data: T) : Result<T>()
        data class Failure(val exception: Exception) : Result<Nothing>()
    }
}