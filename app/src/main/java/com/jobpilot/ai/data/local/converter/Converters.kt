package com.jobpilot.ai.data.local.converter

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromStringList(value: String?): List<String> =
        if (value == null || value.isEmpty()) emptyList() else value.split(",").toList()

    @TypeConverter
    fun toStringList(list: List<String>): String = list.joinToString(",")

    @TypeConverter
    fun fromStringSet(value: String?): Set<String> =
        if (value == null || value.isEmpty()) emptySet() else value.split(",").toSet()

    @TypeConverter
    fun toStringSet(set: Set<String>): String = set.joinToString(",")

    @TypeConverter
    fun fromStringMap(value: String?): Map<String, String> =
        if (value == null || value.isEmpty()) emptyMap()
        else value.split(";").filter { it.isNotEmpty() }.associate { entry ->
            val parts = entry.split("=", limit = 2)
            parts[0] to parts.getOrElse(1) { "" }
        }

    @TypeConverter
    fun toStringMap(map: Map<String, String>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    @TypeConverter
    fun fromProjectList(value: String?): List<com.jobpilot.ai.data.local.entity.ProjectEntity> =
        if (value == null || value.isEmpty()) emptyList()
        else value.split("||").filter { it.isNotEmpty() }.map { entry ->
            val parts = entry.split("|@@|", limit = 4)
            com.jobpilot.ai.data.local.entity.ProjectEntity(
                name = parts.getOrElse(0) { "" },
                description = parts.getOrElse(1) { "" },
                technologies = parts.getOrElse(2) { "" }.split(",").filter { it.isNotEmpty() },
                link = parts.getOrElse(3) { "" }
            )
        }

    @TypeConverter
    fun toProjectList(list: List<com.jobpilot.ai.data.local.entity.ProjectEntity>): String =
        list.joinToString("||") { entity ->
            "${entity.name}|@@|${entity.description}|@@|${entity.technologies.joinToString(",")}|@@|${entity.link}"
        }

    @TypeConverter
    fun fromAgentSettings(value: String?): com.jobpilot.ai.data.local.entity.AgentSettingsEntity =
        if (value == null || value.isEmpty())
            com.jobpilot.ai.data.local.entity.AgentSettingsEntity()
        else {
            val map = value.split(";").filter { it.isNotEmpty() }.associate { entry ->
                val parts = entry.split("=", limit = 2)
                parts[0] to parts.getOrElse(1) { "" }
            }
            com.jobpilot.ai.data.local.entity.AgentSettingsEntity(
                dailyLimit = map["dailyLimit"]?.toIntOrNull() ?: 0,
                maxPerSite = map["maxPerSite"]?.toIntOrNull() ?: 0,
                minMatchScore = map["minMatchScore"]?.toIntOrNull() ?: 0,
                autoMode = map["autoMode"]?.toBooleanOrNull() ?: false,
                askMeMode = map["askMeMode"]?.toBooleanOrNull() ?: false,
                enabledSites = map["enabledSites"]?.let { it.split(",").filter { it.isNotEmpty() } } ?: emptyList(),
                headlessMode = map["headlessMode"]?.toBooleanOrNull() ?: false,
                delayBetweenApplications = map["delayBetweenApplications"]?.toLongOrNull() ?: 0,
                maxRetries = map["maxRetries"]?.toIntOrNull() ?: 0
            )
        }

    @TypeConverter
    fun toAgentSettings(settings: com.jobpilot.ai.data.local.entity.AgentSettingsEntity): String =
        listOf(
            "dailyLimit=${settings.dailyLimit}",
            "maxPerSite=${settings.maxPerSite}",
            "minMatchScore=${settings.minMatchScore}",
            "autoMode=${settings.autoMode}",
            "askMeMode=${settings.askMeMode}",
            "enabledSites=${settings.enabledSites.joinToString(",")}",
            "headlessMode=${settings.headlessMode}",
            "delayBetweenApplications=${settings.delayBetweenApplications}",
            "maxRetries=${settings.maxRetries}"
        ).joinToString(";")
}
