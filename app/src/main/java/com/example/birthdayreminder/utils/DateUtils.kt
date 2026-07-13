package com.example.birthdayreminder.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val displayFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())

    fun formatDisplayDate(date: LocalDate): String {
        return date.format(displayFormatter)
    }

    fun formatDayMonth(date: LocalDate): String {
        return date.format(dayMonthFormatter)
    }
}
