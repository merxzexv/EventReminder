package com.example.birthdayreminder.data

import java.time.LocalTime

enum class NotificationStyle(val id: String, val label: String, val description: String) {
    FLOATING("floating", "Floating", "Heads-up popup banner with sound/vibration"),
    STANDARD("standard", "Standard", "Normal notification in status bar & shade"),
    STICKY("sticky", "Sticky", "Pinned in shade until dismissed"),
    QUIET("quiet", "Quiet", "Silent entry in shade without popup");

    companion object {
        fun fromId(id: String?): NotificationStyle {
            return entries.firstOrNull { it.id == id } ?: FLOATING
        }
    }
}

data class AppearanceConfig(
    val darkMode: String? = null, // null = system, "light", "dark"
    val dynamicColors: Boolean = true,
    val accentColorHex: Long = 0xFF6650A4,
    val compactCards: Boolean = false
)

data class ReminderSchedule(
    val enabled: Boolean = true,
    val time: LocalTime = LocalTime.of(0, 0),
    val daysBefore: Set<Int> = setOf(0),
    val soundId: String = "morning_breeze",
    val style: NotificationStyle = NotificationStyle.FLOATING
)

data class PersonReminderConfig(
    val useDefault: Boolean = true,
    val enabled: Boolean = true,
    val customTime: LocalTime? = null,
    val customDaysBefore: Set<Int>? = null,
    val customSoundId: String? = null
) {
    fun resolve(defaultSchedule: ReminderSchedule): ReminderSchedule? {
        if (useDefault) {
            return if (defaultSchedule.enabled) defaultSchedule else null
        }
        if (!enabled) return null
        return ReminderSchedule(
            enabled = true,
            time = customTime ?: defaultSchedule.time,
            daysBefore = (customDaysBefore ?: defaultSchedule.daysBefore).ifEmpty { setOf(0) },
            soundId = customSoundId ?: defaultSchedule.soundId,
            style = defaultSchedule.style
        )
    }
}
