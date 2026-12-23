package com.jobpilot.ai.presentation.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.model.AgentSettings
import com.jobpilot.ai.domain.model.Project
import com.jobpilot.ai.domain.usecase.GetProfileUseCase
import com.jobpilot.ai.domain.usecase.UpdateProfileUseCase
import com.jobpilot.ai.domain.usecase.UploadResumeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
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
                _profile.value = profile
                _isLoading.value = false
            }
        }
    }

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