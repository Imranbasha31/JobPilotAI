package com.jobpilot.ai.data.local.converter

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToString
import kotlinx.serialization.json.decodeFromString

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: String?): List<String> =
        if (value == null) emptyList() else decodeFromString(json, value)

    @TypeConverter
    fun toStringList(list: List<String>): String = encodeToString(json, list)

    @TypeConverter
    fun fromStringSet(value: String?): Set<String> =
        if (value == null) emptySet() else decodeFromString(json, value)

    @TypeConverter
    fun toStringSet(set: Set<String>): String = encodeToString(json, set)

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String> =
        if (value == null) emptyMap() else decodeFromString(json, value)

    @TypeConverter
    fun toStringMap(map: Map<String, String>): String = encodeToString(json, map)

    @TypeConverter
    fun fromProjectList(
        value: String?
    ): List<com.jobpilot.ai.data.local.entity.ProjectEntity> =
        if (value == null) emptyList() else decodeFromString(json, value)

    @TypeConverter
    fun toProjectList(list: List<com.jobpilot.ai.data.local.entity.ProjectEntity>): String =
        encodeToString(json, list)

    @TypeConverter
    fun fromAgentSettings(
        value: String?
    ): com.jobpilot.ai.data.local.entity.AgentSettingsEntity =
        if (value == null)
            com.jobpilot.ai.data.local.entity.AgentSettingsEntity()
        else decodeFromString(json, value)

    @TypeConverter
    fun toAgentSettings(
        settings: com.jobpilot.ai.data.local.entity.AgentSettingsEntity
    ): String = encodeToString(json, settings)
}
