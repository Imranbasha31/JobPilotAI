package com.jobpilot.ai.data.local.converter

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: String?): List<String> =
        if (value == null) emptyList() else json.decodeFromString<List<String>>(value)

    @TypeConverter
    fun toStringList(list: List<String>): String = json.encodeToString(list)

    @TypeConverter
    fun fromStringSet(value: String?): Set<String> =
        if (value == null) emptySet() else json.decodeFromString<Set<String>>(value)

    @TypeConverter
    fun toStringSet(set: Set<String>): String = json.encodeToString(set)

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String> =
        if (value == null) emptyMap() else json.decodeFromString<Map<String, String>>(value)

    @TypeConverter
    fun toStringMap(map: Map<String, String>): String = json.encodeToString(map)

    @TypeConverter
    fun fromProjectList(
        value: String?
    ): List<com.jobpilot.ai.data.local.entity.ProjectEntity> =
        if (value == null)
            emptyList()
        else
            json.decodeFromString<List<com.jobpilot.ai.data.local.entity.ProjectEntity>>(value)

    @TypeConverter
    fun toProjectList(list: List<com.jobpilot.ai.data.local.entity.ProjectEntity>): String =
        json.encodeToString(list)

    @TypeConverter
    fun fromAgentSettings(
        value: String?
    ): com.jobpilot.ai.data.local.entity.AgentSettingsEntity =
        if (value == null)
            com.jobpilot.ai.data.local.entity.AgentSettingsEntity()
        else
            json.decodeFromString<com.jobpilot.ai.data.local.entity.AgentSettingsEntity>(value)

    @TypeConverter
    fun toAgentSettings(
        settings: com.jobpilot.ai.data.local.entity.AgentSettingsEntity
    ): String = json.encodeToString(settings)
}
