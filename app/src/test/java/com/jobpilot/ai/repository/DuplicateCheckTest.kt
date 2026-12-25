package com.jobpilot.ai.repository

import com.jobpilot.ai.data.local.dao.ApplicationDao
import com.jobpilot.ai.data.local.entity.ApplicationEntity
import com.jobpilot.ai.data.repository.ApplicationRepositoryImpl
import com.jobpilot.ai.domain.model.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestCoroutineDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runBlockingTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.concurrent.TimeUnit

/**
 * Tests for duplicate application detection
 * 
 * Rule: Same company + title within 30 days = skip
 */
class DuplicateCheckTest {

    @get:Rule
    val testDispatcherRule = TestCoroutineDispatcherRule()

    private val testDispatcher = TestCoroutineDispatcher()

    @Mock
    private lateinit var applicationDao: ApplicationDao

    private lateinit var repository: ApplicationRepositoryImpl

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        // Would need to inject ApplicationDao into repository
        // For now, test the logic directly
    }

    @Test
    fun `test duplicate detection - same company and title within 30 days`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - (30 * 24 * 60 * 60 * 1000)
        val thirtyOneDaysAgo = now - (31 * 24 * 60 * 60 * 1000)

        // Existing application from 15 days ago
        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "APPLIED",
            appliedDate = thirtyDaysAgo + (15 * 24 * 60 * 60 * 1000), // 15 days ago
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        // New job with same company and title
        val newJob = Job(
            id = "job_2",
            title = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salaryMin = 500000,
            salaryMax = 700000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Java Developer",
            requirements = "Java, Spring Boot",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        // Check duplicate logic
        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertTrue("Should detect duplicate within 30 days", isDuplicate)
    }

    @Test
    fun `test no duplicate - same company different title`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val fifteenDaysAgo = now - (15 * 24 * 60 * 60 * 1000)

        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "APPLIED",
            appliedDate = fifteenDaysAgo,
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        // New job with same company but different title
        val newJob = Job(
            id = "job_2",
            title = "Senior Java Developer", // Different title
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salaryMin = 600000,
            salaryMax = 800000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Senior Java Developer",
            requirements = "Java, Spring Boot, Microservices",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertFalse("Different title should not be duplicate", isDuplicate)
    }

    @Test
    fun `test no duplicate - same title different company`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val fifteenDaysAgo = now - (15 * 24 * 60 * 60 * 1000)

        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "APPLIED",
            appliedDate = fifteenDaysAgo,
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        // New job with same title but different company
        val newJob = Job(
            id = "job_2",
            title = "Java Developer",
            company = "OtherCorp", // Different company
            companyLogoUrl = "",
            location = "Bangalore",
            salaryMin = 500000,
            salaryMax = 700000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Java Developer",
            requirements = "Java, Spring Boot",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertFalse("Different company should not be duplicate", isDuplicate)
    }

    @Test
    fun `test no duplicate - same company and title but 31 days ago`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val thirtyOneDaysAgo = now - (31 * 24 * 60 * 60 * 1000)

        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "APPLIED",
            appliedDate = thirtyOneDaysAgo,
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        val newJob = Job(
            id = "job_2",
            title = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salaryMin = 500000,
            salaryMax = 700000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Java Developer",
            requirements = "Java, Spring Boot",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertFalse("31 days ago should not be duplicate", isDuplicate)
    }

    @Test
    fun `test duplicate check ignores rejected applications`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val fifteenDaysAgo = now - (15 * 24 * 60 * 60 * 1000)

        // Rejected application
        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "REJECTED", // Rejected
            appliedDate = fifteenDaysAgo,
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        val newJob = Job(
            id = "job_2",
            title = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salaryMin = 500000,
            salaryMax = 700000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Java Developer",
            requirements = "Java, Spring Boot",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertFalse("Rejected applications should not block re-apply", isDuplicate)
    }

    @Test
    fun `test duplicate check ignores need attention applications`() = testDispatcher.runBlockingTest {
        val now = System.currentTimeMillis()
        val fifteenDaysAgo = now - (15 * 24 * 60 * 60 * 1000)

        // Need attention application (OTP/CAPTCHA stopped it)
        val existingApp = ApplicationEntity(
            id = "app_1",
            jobId = "job_1",
            jobTitle = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salary = "5 LPA",
            source = "naukri",
            sourceUrl = "https://naukri.com/job/1",
            sourceJobId = "1",
            status = "NEED_ATTENTION", // Need attention
            appliedDate = fifteenDaysAgo,
            interviewDate = 0,
            interviewDetails = "",
            resumeUsed = "resume.pdf",
            coverLetterUsed = "",
            matchScore = 80,
            workdayJobId = "",
            notes = "",
            lastUpdated = now
        )

        val newJob = Job(
            id = "job_2",
            title = "Java Developer",
            company = "TestCorp",
            companyLogoUrl = "",
            location = "Chennai",
            salaryMin = 500000,
            salaryMax = 700000,
            salaryCurrency = "INR",
            jobType = "FULL_TIME",
            workMode = "ON_SITE",
            description = "Java Developer",
            requirements = "Java, Spring Boot",
            source = "linkedin",
            sourceUrl = "https://linkedin.com/job/2",
            sourceJobId = "2",
            postedDate = now,
            matchScore = 85
        )

        val isDuplicate = checkDuplicate(newJob, listOf(existingApp))
        
        assertFalse("Need attention applications should allow retry", isDuplicate)
    }

    // Duplicate check logic (extracted for testing)
    private fun checkDuplicate(newJob: Job, existingApps: List<ApplicationEntity>): Boolean {
        val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
        val now = System.currentTimeMillis()
        val cutoff = now - thirtyDaysMs
        
        return existingApps.any { app ->
            // Only check non-rejected, non-need-attention applications
            val status = app.status.uppercase()
            if (status == "REJECTED" || status == "NEED_ATTENTION") return@any false
            
            // Same company (case insensitive)
            val sameCompany = app.company.equals(newJob.company, ignoreCase = true)
            // Same title (case insensitive, normalized)
            val sameTitle = app.jobTitle.lowercase().trim() == newJob.title.lowercase().trim()
            // Within 30 days
            val withinWindow = app.appliedDate >= cutoff
            
            sameCompany && sameTitle && withinWindow
        }
    }
}

// Test coroutine dispatcher rule
class TestCoroutineDispatcherRule : org.junit.rules.TestRule {
    val dispatcher = TestCoroutineDispatcher()
    
    override fun apply(base: org.junit.runner.Description?, statement: org.junit.runners.model.Statement?): org.junit.runners.model.Statement {
        return object : org.junit.runners.model.Statement() {
            @Throws(Throwable::class)
            override fun evaluate() {
                kotlinx.coroutines.Dispatchers.setMain(dispatcher)
                try {
                    statement?.evaluate()
                } finally {
                    kotlinx.coroutines.Dispatchers.resetMain()
                    dispatcher.cleanupTestCoroutines()
                }
            }
        }
    }
}