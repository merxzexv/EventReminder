package com.example.birthdayreminder.data

import java.time.LocalDate

data class Birthday(
    val id: String, // Unique ID for list keys
    val name: String,
    val date: LocalDate,
    val gender: String? = null,
    val originalLine: String // Store original line for editing
)
