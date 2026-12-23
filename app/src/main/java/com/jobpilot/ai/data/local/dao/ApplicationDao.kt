package com.jobpilot.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import com.jobpilot.ai.data.local.entity.ApplicationEntity

@Dao
interface ApplicationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(application: ApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(applications: List<ApplicationEntity>)

    @Update
    suspend fun update(application: ApplicationEntity)

    @Query("SELECT * FROM applications WHERE id = :id")
    suspend fun getById(id: String): ApplicationEntity?

    @Query("SELECT * FROM applications WHERE id = :id")
    fun getByIdFlow(id: String): Flow<ApplicationEntity?>

    @Query("SELECT * FROM applications ORDER BY appliedDate DESC")
    fun getAllApplications(): Flow<List<ApplicationEntity>>

    @Query("SELECT * FROM applications WHERE status = :status ORDER BY appliedDate DESC")
    fun getApplicationsByStatus(status: String): Flow<List<ApplicationEntity>>

    @Query("SELECT * FROM applications WHERE jobId = :jobId")
    suspend fun getByJobId(jobId: String): ApplicationEntity?

    @Query("SELECT * FROM applications WHERE sourceJobId = :sourceJobId AND source = :source")
    suspend fun getBySourceJobId(sourceJobId: String, source: String): ApplicationEntity?

    @Query("SELECT COUNT(*) FROM applications WHERE status = 'APPLIED'")
    suspend fun getAppliedCount(): Int

    @Query("SELECT COUNT(*) FROM applications WHERE status = 'INTERVIEW'")
    suspend fun getInterviewCount(): Int

    @Query("SELECT COUNT(*) FROM applications WHERE status = 'REJECTED'")
    suspend fun getRejectedCount(): Int

    @Query("SELECT COUNT(*) FROM applications WHERE status = 'PENDING'")
    suspend fun getPendingCount(): Int

    @Query("SELECT COUNT(*) FROM applications WHERE status = 'NEED_ATTENTION'")
    suspend fun getNeedAttentionCount(): Int

    @Query("DELETE FROM applications WHERE appliedDate < :olderThan")
    suspend fun deleteOldApplications(olderThan: Long)

    @Query("SELECT * FROM applications ORDER BY appliedDate DESC")
    suspend fun getAllApplicationsSync(): List<ApplicationEntity>
}