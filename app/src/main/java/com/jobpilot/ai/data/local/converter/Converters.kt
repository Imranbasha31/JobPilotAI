package com.jobpilot.ai.data.local.converter

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.PolymorphicSerializer

class Converters {
    private val json = Json { ignoreUnknownKeys = true }
    
    private val serializersModule = SerializersModule {
        polymorphic<List<String>>()
        polymorphic<Set<String>>()
        polymorphic<Map<String, String>>()
        polymorphic<List<com.jobpilot.ai.data.local.entity.ProjectEntity>>()
        polymorphic<com.jobpilot.ai.data.local.entity.AgentSettingsEntity>()
    }

    @TypeConverter
    fun fromStringList(value: String?): List<String> = value?.decodeFromString(serializersModule) ?: emptyList()

    @TypeConverter
    fun toStringList(list: List<String>): String = list.encodeToString(serializersModule)

    @TypeConverter
    fun fromStringSet(value: String?): Set<String> = value?.decodeFromString(serializersModule) ?: emptySet()

    @TypeConverter
    fun toStringSet(set: Set<String>): String = set.encodeToString(serializersModule)

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String> = value?.decodeFromString(serializersModule) ?: emptyMap()

    @TypeConverter
    fun toStringMap(map: Map<String, String>): String = map.encodeToString(serializersModule)

    @TypeConverter
    fun fromProjectList(value: String?): List<com.jobpilot.ai.data.local.entity.ProjectEntity> = 
        value?.decodeFromString(serializersModule) ?: emptyList()

    @TypeConverter
    fun toProjectList(list: List<com.jobpilot.ai.data.local.entity.ProjectEntity>): String = 
        list.encodeToString(serializersModule)

    @TypeConverter
    fun fromAgentSettings(value: String?): com.jobpilot.ai.data.local.entity.AgentSettingsEntity = 
        value?.decodeFromString(serializersModule) ?: com.jobpilot.ai.data.local.entity.AgentSettingsEntity()

    @TypeConverter
    fun toAgentSettings(settings: com.jobpilot.ai.data.local.entity.AgentSettingsEntity): String = 
        settings.encodeToString(serializersModule)
}