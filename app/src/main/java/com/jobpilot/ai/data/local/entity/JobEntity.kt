package com.jobpilot.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.jobpilot.ai.data.local.converter.Converters
import kotlinx.serialization.Serializable

@Entity(tableName = "jobs")
@Serializable
data class JobEntity(
    @PrimaryKey val id: String = "",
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
    val scrapedDate: Long = System.currentTimeMillis(),
    val matchScore: Int = 0,
    val isApplied: Boolean = false,
    val isSaved: Boolean = false,
    val applicationId: String = "",
    val applicationStatus: String = "PENDING",
    val appliedDate: Long = 0,
    val interviewDate: Long = 0,
    val notes: String = ""
) {
    companion object {
        fun createId(source: String, sourceJobId: String): String = "${source}_${sourceJobId}"
    }
}