package com.jobpilot.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.List
import com.jobpilot.ai.data.local.entity.JobEntity

@Dao
interface JobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(jobs: List<JobEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: JobEntity): Long

    @Update
    suspend fun update(job: JobEntity)

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getById(id: String): JobEntity?

    @Query("SELECT * FROM jobs WHERE id = :id")
    fun getByIdFlow(id: String): Flow<JobEntity?>

    @Query("SELECT * FROM jobs ORDER BY matchScore DESC, scrapedDate DESC")
    fun getAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE isSaved = 1 ORDER BY scrapedDate DESC")
    fun getSavedJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE isApplied = 1 ORDER BY appliedDate DESC")
    fun getAppliedJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE source = :source ORDER BY matchScore DESC")
    fun getJobsBySource(source: String): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE matchScore >= :minScore ORDER BY matchScore DESC")
    fun getJobsByMinMatchScore(minScore: Int): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE (title LIKE :query OR company LIKE :query OR description LIKE :query) ORDER BY matchScore DESC")
    fun searchJobs(query: String): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE location LIKE :location ORDER BY matchScore DESC")
    fun getJobsByLocation(location: String): Flow<List<JobEntity>>

    @Query("DELETE FROM jobs WHERE scrapedDate < :olderThan")
    suspend fun deleteOldJobs(olderThan: Long)

    @Query("DELETE FROM jobs")
    suspend fun clearAllJobs()

    @Query("SELECT COUNT(*) FROM jobs WHERE isApplied = 1")
    suspend fun getAppliedCount(): Int

    @Query("SELECT COUNT(*) FROM jobs WHERE isSaved = 1")
    suspend fun getSavedCount(): Int

    @Query("UPDATE jobs SET isApplied = :applied, applicationId = :appId, applicationStatus = :status, appliedDate = :date WHERE id = :id")
    suspend fun updateApplicationStatus(id: String, applied: Boolean, appId: String, status: String, date: Long)

    @Query("UPDATE jobs SET isSaved = :saved WHERE id = :id")
    suspend fun updateSavedStatus(id: String, saved: Boolean)

    @Query("UPDATE jobs SET matchScore = :score WHERE id = :id")
    suspend fun updateMatchScore(id: String, score: Int)
}