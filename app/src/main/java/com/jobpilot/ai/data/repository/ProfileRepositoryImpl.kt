package com.jobpilot.ai.data.repository

import android.content.Context
import com.jobpilot.ai.data.local.dao.ProfileDao
import com.jobpilot.ai.data.local.entity.AgentSettingsEntity
import com.jobpilot.ai.data.local.entity.ProjectEntity
import com.jobpilot.ai.data.local.entity.ProfileEntity
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.model.Project
import com.jobpilot.ai.domain.model.AgentSettings
import com.jobpilot.ai.domain.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val profileDao: ProfileDao,
    @ApplicationContext private val context: Context
) : ProfileRepository {

    override fun getProfile(): Flow<Profile?> = profileDao.getProfileFlow().map { entity ->
        entity?.let { entityToDomain(it) }
    }

    override suspend fun getProfileOnce(): Profile? {
        val entity = profileDao.getProfile()
        return entity?.let { entityToDomain(it) }
    }

    override suspend fun saveProfile(profile: Profile) {
        val entity = domainToEntity(profile)
        profileDao.insert(entity)
    }

    override suspend fun updateProfile(profile: Profile) {
        val entity = domainToEntity(profile)
        profileDao.update(entity)
    }

    override suspend fun uploadResume(filePath: String, fileName: String): String {
        return withContext(Dispatchers.IO) {
            val sourceFile = File(filePath)
            val destDir = File(context.filesDir, "resumes")
            destDir.mkdirs()
            val destFile = File(destDir, fileName)
            
            sourceFile.copyTo(destFile, overwrite = true)
            destFile.absolutePath
        }
    }

    override suspend fun deleteResume() {
        val destDir = File(context.filesDir, "resumes")
        if (destDir.exists()) {
            destDir.deleteRecursively()
        }
    }

    private fun entityToDomain(entity: ProfileEntity): Profile {
        return Profile(
            fullName = entity.fullName,
            targetRole = entity.targetRole,
            preferredLocation = entity.preferredLocation,
            openToRemote = entity.openToRemote,
            openToHybrid = entity.openToHybrid,
            openToOnSite = entity.openToOnSite,
            openToRelocate = entity.openToRelocate,
            education = entity.education,
            training = entity.training,
            experienceYears = entity.experienceYears,
            relevantExperienceYears = entity.relevantExperienceYears,
            availability = entity.availability,
            skills = entity.skills,
            projects = entity.projects.map { projectEntityToDomain(it) },
            linkedinUrl = entity.linkedinUrl,
            githubUrl = entity.githubUrl,
            portfolioUrl = entity.portfolioUrl,
            currentCtc = entity.currentCtc,
            expectedCtc = entity.expectedCtc,
            noticePeriod = entity.noticePeriod,
            workAuthorization = entity.workAuthorization,
            resumePath = entity.resumePath,
            resumeFileName = entity.resumeFileName,
            answersBank = entity.answersBank,
            agentSettings = agentSettingsEntityToDomain(entity.agentSettings)
        )
    }

    private fun domainToEntity(profile: Profile): ProfileEntity {
        return ProfileEntity(
            id = 1,
            fullName = profile.fullName,
            targetRole = profile.targetRole,
            preferredLocation = profile.preferredLocation,
            openToRemote = profile.openToRemote,
            openToHybrid = profile.openToHybrid,
            openToOnSite = profile.openToOnSite,
            openToRelocate = profile.openToRelocate,
            education = profile.education,
            training = profile.training,
            experienceYears = profile.experienceYears,
            relevantExperienceYears = profile.relevantExperienceYears,
            availability = profile.availability,
            skills = profile.skills,
            projects = profile.projects.map { projectDomainToEntity(it) },
            linkedinUrl = profile.linkedinUrl,
            githubUrl = profile.githubUrl,
            portfolioUrl = profile.portfolioUrl,
            currentCtc = profile.currentCtc,
            expectedCtc = profile.expectedCtc,
            noticePeriod = profile.noticePeriod,
            workAuthorization = profile.workAuthorization,
            resumePath = profile.resumePath,
            resumeFileName = profile.resumeFileName,
            answersBank = profile.answersBank,
            agentSettings = agentSettingsDomainToEntity(profile.agentSettings),
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun projectEntityToDomain(entity: ProjectEntity): Project {
        return Project(
            name = entity.name,
            description = entity.description,
            technologies = entity.technologies,
            link = entity.link
        )
    }

    private fun projectDomainToEntity(project: Project): ProjectEntity {
        return ProjectEntity(
            name = project.name,
            description = project.description,
            technologies = project.technologies,
            link = project.link
        )
    }

    private fun agentSettingsEntityToDomain(entity: AgentSettingsEntity): AgentSettings {
        return AgentSettings(
            dailyLimit = entity.dailyLimit,
            maxPerSite = entity.maxPerSite,
            minMatchScore = entity.minMatchScore,
            autoMode = entity.autoMode,
            askMeMode = entity.askMeMode,
            enabledSites = entity.enabledSites,
            headlessMode = entity.headlessMode,
            delayBetweenApplications = entity.delayBetweenApplications,
            maxRetries = entity.maxRetries
        )
    }

    private fun agentSettingsDomainToEntity(settings: AgentSettings): AgentSettingsEntity {
        return AgentSettingsEntity(
            dailyLimit = settings.dailyLimit,
            maxPerSite = settings.maxPerSite,
            minMatchScore = settings.minMatchScore,
            autoMode = settings.autoMode,
            askMeMode = settings.askMeMode,
            enabledSites = settings.enabledSites,
            headlessMode = settings.headlessMode,
            delayBetweenApplications = settings.delayBetweenApplications,
            maxRetries = settings.maxRetries
        )
    }
}