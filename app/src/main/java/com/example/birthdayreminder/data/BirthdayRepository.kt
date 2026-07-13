package com.example.birthdayreminder.data

import kotlinx.coroutines.flow.Flow

class BirthdayRepository(private val dataStoreManager: DataStoreManager) {

    val birthdaysText: Flow<String> = dataStoreManager.birthdaysFlow
    
    suspend fun updateBirthdaysText(text: String) {
        dataStoreManager.saveBirthdays(text)
    }

    val notificationTime: Flow<String> = dataStoreManager.notificationTimeFlow
    
    suspend fun updateNotificationTime(time: String) {
        dataStoreManager.saveNotificationTime(time)
    }

    val darkMode: Flow<String?> = dataStoreManager.darkModeFlow
    
    suspend fun updateDarkMode(mode: String?) {
        dataStoreManager.saveDarkMode(mode)
    }

    val dynamicColors: Flow<Boolean> = dataStoreManager.dynamicColorsFlow
    
    suspend fun updateDynamicColors(enabled: Boolean) {
        dataStoreManager.saveDynamicColors(enabled)
    }
}
