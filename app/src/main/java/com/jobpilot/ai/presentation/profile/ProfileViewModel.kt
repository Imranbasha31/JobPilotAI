package com.jobpilot.ai.presentation.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.model.AgentSettings
import com.jobpilot.ai.domain.model.Project
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.domain.usecase.UpdateProfileUseCase
import com.jobpilot.ai.domain.usecase.UploadResumeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val getProfileUseCase: GetProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val uploadResumeUseCase: UploadResumeUseCase
) : ViewModel() {

    private val _profile = MutableStateFlow<Profile?>(null)
    val profile = _profile.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _resumeUri = MutableStateFlow<Uri?>(null)
    val resumeUri = _resumeUri.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        _isLoading.value = true
        viewModelScope.launch {
            getProfileUseCase().collect { profile ->
                if (profile == null) {
                    val defaultProfile = createDefaultProfile()
                    _profile.value = defaultProfile
                    _isLoading.value = false
                    updateProfileUseCase(defaultProfile)
                } else {
                    _profile.value = profile
                    _isLoading.value = false
                }
            }
        }
    }

    private fun createDefaultProfile(): Profile = Profile(
        fullName = "Imran Basha",
        targetRole = "Java Backend / Full Stack Developer - Fresher",
        preferredLocation = "Chennai, India",
        openToRemote = true,
        openToHybrid = true,
        openToOnSite = true,
        openToRelocate = true,
        education = "B.Sc Computer Science, 2026",
        training = "QSpiders Chennai, 6-8 months Software Developer Training",
        experienceYears = 0,
        relevantExperienceYears = 1,
        availability = "Immediate Joiner, Full-time",
        skills = listOf(
            "Java", "Spring Boot", "Hibernate ORM", "JDBC", "REST APIs",
            "Microservices", "SQL", "MySQL", "MongoDB", "Microsoft Azure",
            "Docker", "Kubernetes", "Postman", "JUnit", "Git", "GitHub", "DSA"
        ),
        projects = listOf(
            Project(
                name = "ApprovIQ - Digital Leave Approval System",
                description = "Spring Boot MVC application with role-based access control, 50+ Postman tests, 8 defects fixed",
                technologies = listOf("Spring Boot", "MVC", "Postman", "JUnit"),
                link = ""
            )
        ),
        linkedinUrl = "https://linkedin.com/in/imranbasha021",
        githubUrl = "https://github.com/Imranbasha31",
        portfolioUrl = "https://imran-basha-dev-portfolio.vercel.app",
        currentCtc = "1 LPA",
        expectedCtc = "4 LPA",
        noticePeriod = "Immediate",
        workAuthorization = "Authorized to work in India, No sponsorship required",
        resumePath = "",
        resumeFileName = "",
        answersBank = mapOf(
            "why_this_company" to "I'm passionate about building scalable backend systems and your company's mission aligns with my career goals.",
            "strength" to "Quick learner with strong problem-solving skills, expertise in Java/Spring Boot ecosystem, and hands-on experience with cloud technologies.",
            "relocation" to "Open to relocation anywhere in India. Immediate joiner with no notice period.",
            "notice_period" to "Immediate - currently available to join.",
            "expected_salary" to "4 LPA, negotiable based on role and responsibilities.",
            "availability" to "Available for immediate joining. Open to full-time, hybrid, or remote positions."
        ),
        agentSettings = AgentSettings()
    )

    fun updatePersonalInfo(
        fullName: String,
        targetRole: String,
        preferredLocation: String,
        openToRemote: Boolean,
        openToHybrid: Boolean,
        openToOnSite: Boolean,
        openToRelocate: Boolean,
        education: String,
        training: String,
        experienceYears: Int,
        relevantExperienceYears: Int,
        availability: String
    ) {
        _profile.value?.let { current ->
            val updated = current.copy(
                fullName = fullName,
                targetRole = targetRole,
                preferredLocation = preferredLocation,
                openToRemote = openToRemote,
                openToHybrid = openToHybrid,
                openToOnSite = openToOnSite,
                openToRelocate = openToRelocate,
                education = education,
                training = training,
                experienceYears = experienceYears,
                relevantExperienceYears = relevantExperienceYears,
                availability = availability
            )
            saveProfile(updated)
        }
    }

    fun updateSalaryInfo(currentCtc: String, expectedCtc: String, noticePeriod: String, workAuthorization: String) {
        _profile.value?.let { current ->
            val updated = current.copy(
                currentCtc = currentCtc,
                expectedCtc = expectedCtc,
                noticePeriod = noticePeriod,
                workAuthorization = workAuthorization
            )
            saveProfile(updated)
        }
    }

    fun updateLinks(linkedinUrl: String, githubUrl: String, portfolioUrl: String) {
        _profile.value?.let { current ->
            val updated = current.copy(
                linkedinUrl = linkedinUrl,
                githubUrl = githubUrl,
                portfolioUrl = portfolioUrl
            )
            saveProfile(updated)
        }
    }

    fun updateSkills(skills: List<String>) {
        _profile.value?.let { current ->
            val updated = current.copy(skills = skills)
            saveProfile(updated)
        }
    }

    fun addSkill(skill: String) {
        _profile.value?.let { current ->
            if (skill.isNotBlank() && !current.skills.contains(skill)) {
                val updated = current.copy(skills = current.skills + skill)
                saveProfile(updated)
            }
        }
    }

    fun removeSkill(skill: String) {
        _profile.value?.let { current ->
            val updated = current.copy(skills = current.skills.filter { it != skill })
            saveProfile(updated)
        }
    }

    fun updateProjects(projects: List<Project>) {
        _profile.value?.let { current ->
            val updated = current.copy(projects = projects)
            saveProfile(updated)
        }
    }

    fun addProject(project: Project) {
        _profile.value?.let { current ->
            val updated = current.copy(projects = current.projects + project)
            saveProfile(updated)
        }
    }

    fun removeProject(projectName: String) {
        _profile.value?.let { current ->
            val updated = current.copy(projects = current.projects.filter { it.name != projectName })
            saveProfile(updated)
        }
    }

    fun updateAnswersBank(answers: Map<String, String>) {
        _profile.value?.let { current ->
            val updated = current.copy(answersBank = answers)
            saveProfile(updated)
        }
    }

    fun updateAgentSettings(settings: AgentSettings) {
        _profile.value?.let { current ->
            val updated = current.copy(agentSettings = settings)
            saveProfile(updated)
        }
    }

    fun setResumeUri(uri: Uri) {
        _resumeUri.value = uri
        uploadResume(uri)
    }

    private fun uploadResume(uri: Uri) {
        _isSaving.value = true
        viewModelScope.launch {
            try {
                // Convert URI to file path and upload
                val filePath = uri.path ?: ""
                val fileName = "resume_${System.currentTimeMillis()}.pdf"
                val savedPath = uploadResumeUseCase(filePath, fileName)
                
                _profile.value?.let { current ->
                    val updated = current.copy(
                        resumePath = savedPath,
                        resumeFileName = fileName
                    )
                    saveProfile(updated)
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isSaving.value = false
            }
        }
    }

    private fun saveProfile(profile: Profile) {
        _isSaving.value = true
        viewModelScope.launch {
            updateProfileUseCase(profile)
            _isSaving.value = false
        }
    }
}