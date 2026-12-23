package com.jobpilot.ai.domain.repository

import com.jobpilot.ai.domain.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun getProfile(): Flow<Profile?>
    suspend fun getProfileOnce(): Profile?
    suspend fun saveProfile(profile: Profile)
    suspend fun updateProfile(profile: Profile)
    suspend fun uploadResume(filePath: String, fileName: String): String
    suspend fun deleteResume()
}