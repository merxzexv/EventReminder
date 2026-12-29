package com.example.birthdayreminder.data

import java.time.LocalDate

data class Birthday(
    val id: String,
    val name: String,
    val date: LocalDate,
    val gender: String? = null,
    val photoPath: String? = null,
    val categoryIds: Set<String> = emptySet(),
    val reminderConfig: PersonReminderConfig = PersonReminderConfig(),
    val originalLine: String = ""
)
