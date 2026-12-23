package com.jobpilot.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jobpilot.ai.data.local.entity.LearnedSelectorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LearnedSelectorDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(selector: LearnedSelectorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(selectors: List<LearnedSelectorEntity>)

    @Update
    suspend fun update(selector: LearnedSelectorEntity)

    @Query("SELECT * FROM learned_selectors WHERE site = :site AND elementName = :elementName")
    suspend fun getSelector(site: String, elementName: String): LearnedSelectorEntity?

    @Query("SELECT * FROM learned_selectors WHERE site = :site")
    suspend fun getSelectorsBySite(site: String): List<LearnedSelectorEntity>

    @Query("SELECT * FROM learned_selectors")
    fun getAllSelectors(): Flow<List<LearnedSelectorEntity>>

    @Query("UPDATE learned_selectors SET useCount = useCount + 1, lastSuccessAt = :now WHERE site = :site AND elementName = :elementName")
    suspend fun incrementUseCount(site: String, elementName: String, now: Long)

    @Query("UPDATE learned_selectors SET confidence = :confidence WHERE site = :site AND elementName = :elementName")
    suspend fun updateConfidence(site: String, elementName: String, confidence: Float)

    @Query("DELETE FROM learned_selectors WHERE site = :site AND elementName = :elementName")
    suspend fun deleteSelector(site: String, elementName: String)

    @Query("DELETE FROM learned_selectors WHERE updatedAt < :olderThan")
    suspend fun deleteOldSelectors(olderThan: Long)
}