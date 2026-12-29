package com.example.birthdayreminder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "birthday_prefs")

class DataStoreManager(private val context: Context) {

    companion object {
        val BIRTHDAYS_KEY = stringPreferencesKey("birthdays_text")
        val NOTIFICATION_TIME_KEY = stringPreferencesKey("notification_time")
        val DEFAULT_DAYS_BEFORE_KEY = stringPreferencesKey("default_days_before")
        val DEFAULT_SOUND_ID_KEY = stringPreferencesKey("default_sound_id")
        val DEFAULT_STYLE_ID_KEY = stringPreferencesKey("default_notification_style")
        val DEFAULT_REMINDER_ENABLED_KEY = booleanPreferencesKey("default_reminder_enabled")
        val DARK_MODE_KEY = stringPreferencesKey("dark_mode")
        val DYNAMIC_COLORS_KEY = booleanPreferencesKey("dynamic_colors")
        val ACCENT_COLOR_KEY = longPreferencesKey("accent_color_hex")
        val COMPACT_CARDS_KEY = booleanPreferencesKey("compact_cards")
        val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        val MIGRATED_V2_KEY = booleanPreferencesKey("migrated_v2")

        const val DEFAULT_BIRTHDAYS = """John Smith, 1995-05-15
Jane Doe, 1998-10-22
Male, 1, Blue, 10, Robert Brown, 1980-03-12
Female, 2, Red, 5, Mary White, 1992-07-30"""
    }

    val birthdaysFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[BIRTHDAYS_KEY] ?: DEFAULT_BIRTHDAYS
        }

    suspend fun saveBirthdays(text: String) {
        context.dataStore.edit { preferences ->
            preferences[BIRTHDAYS_KEY] = text
        }
    }

    val notificationTimeFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[NOTIFICATION_TIME_KEY] ?: "00:00"
        }

    suspend fun saveNotificationTime(time: String) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATION_TIME_KEY] = time
        }
    }

    val defaultReminderScheduleFlow: Flow<ReminderSchedule> = context.dataStore.data
        .map { preferences ->
            val enabled = preferences[DEFAULT_REMINDER_ENABLED_KEY] ?: true
            val timeStr = preferences[NOTIFICATION_TIME_KEY] ?: "00:00"
            val time = runCatching { LocalTime.parse(timeStr) }.getOrElse { LocalTime.of(0, 0) }
            val daysStr = preferences[DEFAULT_DAYS_BEFORE_KEY] ?: "0"
            val days = daysStr.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it >= 0 }
                .toSet()
                .ifEmpty { setOf(0) }
            val soundId = preferences[DEFAULT_SOUND_ID_KEY] ?: "morning_breeze"
            val style = NotificationStyle.fromId(preferences[DEFAULT_STYLE_ID_KEY])
            ReminderSchedule(
                enabled = enabled,
                time = time,
                daysBefore = days,
                soundId = soundId,
                style = style
            )
        }

    suspend fun saveDefaultReminderSchedule(schedule: ReminderSchedule) {
        context.dataStore.edit { preferences ->
            preferences[DEFAULT_REMINDER_ENABLED_KEY] = schedule.enabled
            preferences[NOTIFICATION_TIME_KEY] = String.format(
                "%02d:%02d",
                schedule.time.hour,
                schedule.time.minute
            )
            preferences[DEFAULT_DAYS_BEFORE_KEY] = schedule.daysBefore.sorted().joinToString(",")
            preferences[DEFAULT_SOUND_ID_KEY] = schedule.soundId
            preferences[DEFAULT_STYLE_ID_KEY] = schedule.style.id
        }
    }

    val migratedV2Flow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[MIGRATED_V2_KEY] ?: false
        }

    suspend fun markMigratedV2() {
        context.dataStore.edit { preferences ->
            preferences[MIGRATED_V2_KEY] = true
        }
    }

    val darkModeFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[DARK_MODE_KEY]
        }

    suspend fun saveDarkMode(mode: String?) {
        context.dataStore.edit { preferences ->
            if (mode == null) preferences.remove(DARK_MODE_KEY)
            else preferences[DARK_MODE_KEY] = mode
        }
    }

    val dynamicColorsFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[DYNAMIC_COLORS_KEY] ?: true
        }

    suspend fun saveDynamicColors(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DYNAMIC_COLORS_KEY] = enabled
        }
    }

    val accentColorFlow: Flow<Long> = context.dataStore.data
        .map { preferences ->
            preferences[ACCENT_COLOR_KEY] ?: 0xFF6650A4L
        }

    suspend fun saveAccentColor(colorHex: Long) {
        context.dataStore.edit { preferences ->
            preferences[ACCENT_COLOR_KEY] = colorHex
        }
    }

    val compactCardsFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[COMPACT_CARDS_KEY] ?: false
        }

    suspend fun saveCompactCards(compact: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[COMPACT_CARDS_KEY] = compact
        }
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] ?: false
        }

    suspend fun saveOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = completed
        }
    }
}
