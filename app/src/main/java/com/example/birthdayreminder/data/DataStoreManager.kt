package com.example.birthdayreminder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "birthday_prefs")

class DataStoreManager(private val context: Context) {

    companion object {
        val BIRTHDAYS_KEY = stringPreferencesKey("birthdays_text")
        val NOTIFICATION_TIME_KEY = stringPreferencesKey("notification_time")
        val DARK_MODE_KEY = stringPreferencesKey("dark_mode")
        val DYNAMIC_COLORS_KEY = booleanPreferencesKey("dynamic_colors")
        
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
}
