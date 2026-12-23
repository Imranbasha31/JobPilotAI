package com.jobpilot.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "learned_selectors", primaryKeys = ["site", "elementName"])
@Serializable
data class LearnedSelectorEntity(
    val site: String = "",
    val elementName: String = "",
    val selector: String = "",
    val confidence: Float = 1.0f,
    val useCount: Int = 0,
    val lastSuccessAt: Long = 0,
    val updatedAt: Long = System.currentTimeMillis()
)