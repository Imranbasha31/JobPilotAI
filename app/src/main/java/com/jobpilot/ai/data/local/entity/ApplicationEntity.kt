package com.jobpilot.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "applications")
@Serializable
data class ApplicationEntity(
    @PrimaryKey val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val companyLogoUrl: String = "",
    val location: String = "",
    val salary: String = "",
    val source: String = "",
    val sourceUrl: String = "",
    val sourceJobId: String = "",
    val status: String = "APPLIED",
    val appliedDate: Long = System.currentTimeMillis(),
    val interviewDate: Long = 0,
    val interviewDetails: String = "",
    val resumeUsed: String = "",
    val coverLetterUsed: String = "",
    val matchScore: Int = 0,
    val workdayJobId: String = "",
    val notes: String = "",
    val lastUpdated: Long = System.currentTimeMillis()
) {
    companion object {
        fun createId(): String = "app_${System.currentTimeMillis()}_${(Math.random() * 10000).toInt()}"
    }
}