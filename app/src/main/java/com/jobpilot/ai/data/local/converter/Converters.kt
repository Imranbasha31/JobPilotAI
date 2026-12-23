package com.jobpilot.ai.data.local.converter

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: String?): List<String> = value?.decodeFromString() ?: emptyList()

    @TypeConverter
    fun toStringList(list: List<String>): String = list.encodeToString()

    @TypeConverter
    fun fromStringSet(value: String?): Set<String> = value?.decodeFromString() ?: emptySet()

    @TypeConverter
    fun toStringSet(set: Set<String>): String = set.encodeToString()

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String> = value?.decodeFromString() ?: emptyMap()

    @TypeConverter
    fun toStringMap(map: Map<String, String>): String = map.encodeToString()

    @TypeConverter
    fun fromProjectList(value: String?): List<com.jobpilot.ai.data.local.entity.ProjectEntity> =
        value?.decodeFromString() ?: emptyList()

    @TypeConverter
    fun toProjectList(list: List<com.jobpilot.ai.data.local.entity.ProjectEntity>): String =
        list.encodeToString()

    @TypeConverter
    fun fromAgentSettings(value: String?): com.jobpilot.ai.data.local.entity.AgentSettingsEntity =
        value?.decodeFromString() ?: com.jobpilot.ai.data.local.entity.AgentSettingsEntity()

    @TypeConverter
    fun toAgentSettings(settings: com.jobpilot.ai.data.local.entity.AgentSettingsEntity): String =
        settings.encodeToString()
}