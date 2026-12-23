package com.jobpilot.ai.domain.usecase

import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.domain.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    operator fun invoke(): Flow<Profile?> = repository.getProfile()
    suspend fun getOnce(): Profile? = repository.getProfileOnce()
}

class UpdateProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    operator suspend fun invoke(profile: Profile) = repository.updateProfile(profile)
}

class UploadResumeUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    operator suspend fun invoke(filePath: String, fileName: String): String = repository.uploadResume(filePath, fileName)
}