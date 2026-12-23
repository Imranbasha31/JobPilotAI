package com.jobpilot.ai.util

import java.util.concurrent.TimeUnit

/**
 * Anti-Detection Utilities for the auto-apply agent.
 * Provides user-agent rotation, human-like delays, and Workday-compliant password generation.
 */
object AntiDetectionUtil {

    private val userAgents = listOf(
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.6099.144 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.6099.144 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.6045.163 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; SM-G998B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.6167.143 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; Xiaomi 13 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.6045.163 Mobile Safari/537.36"
    )

    fun getRandomUserAgent(): String = userAgents.random()

    fun getRandomDelay(min: Long = 3000, max: Long = 7000): Long {
        return (min + Math.random() * (max - min)).toLong()
    }

    fun getRandomScrollAmount(): Int = (200 + Math.random() * 600).toInt()

    // Generate Workday-compliant password: 8+ chars, 1 upper, 1 number, 1 special
    fun generateWorkdayPassword(baseName: String = "Imran"): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val specialChars = "@#$%&*"
        val special = specialChars.random()
        return "$baseName$special$year${(10..99).random()}Job!"
    }
}
