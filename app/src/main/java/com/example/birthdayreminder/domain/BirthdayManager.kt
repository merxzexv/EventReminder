package com.example.birthdayreminder.domain

import com.example.birthdayreminder.data.Birthday
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

object BirthdayManager {

    fun parseBirthdays(text: String): List<Birthday> {
        return text.lines()
            .filter { it.isNotBlank() }
            .mapIndexedNotNull { index, line ->
                parseLine(line, index)
            }
    }

    private fun parseLine(line: String, index: Int = 0): Birthday? {
        val parts = line.split(",").map { it.trim() }
        val id = "$index-${line.hashCode()}"
        
        return try {
            if (parts.size == 2) {
                // Format: Name, YYYY-MM-DD
                val name = parts[0]
                val date = LocalDate.parse(parts[1])
                Birthday(id, name, date, null, line)
            } else if (parts.size >= 6) {
                // Format: Gender, Number, String, Number, Name, YYYY-MM-DD
                val gender = parts[0]
                val name = parts[4]
                val date = LocalDate.parse(parts[5])
                Birthday(id, name, date, gender, line)
            } else {
                null
            }
        } catch (e: DateTimeParseException) {
            null
        }
    }

    fun getInvalidEntries(text: String): List<String> {
        return text.lines()
            .filter { it.isNotBlank() && parseLine(it) == null }
    }
}
