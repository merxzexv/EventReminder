package com.example.birthdayreminder.domain

import com.example.birthdayreminder.data.Birthday
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

enum class ImportFormat(val label: String) {
    AUTO("Auto-detect (Default)"),
    SIMPLE_CSV("2-column: Name, YYYY-MM-DD"),
    EXTENDED_CSV("6-column: Gender, Num, Tag, Num, Name, YYYY-MM-DD"),
    JSON("JSON Backup")
}

data class FormatCheckResult(
    val detectedFormat: ImportFormat,
    val validCount: Int,
    val invalidCount: Int
)

object BirthdayManager {

    fun detectFormat(text: String): ImportFormat {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ImportFormat.AUTO
        if (trimmed.startsWith("{")) {
            val isJson = runCatching { JSONObject(trimmed).has("birthdays") }.getOrDefault(false)
            if (isJson) return ImportFormat.JSON
        }

        val lines = trimmed.lines().filter { it.isNotBlank() }
        var twoColValid = 0
        var sixColValid = 0
        for (line in lines.take(20)) {
            val parts = line.split(",").map { it.trim() }
            when {
                parts.size == 2 && parseDateSafe(parts[1]) != null -> twoColValid++
                parts.size >= 6 && parseDateSafe(parts[5]) != null -> sixColValid++
            }
        }
        return when {
            sixColValid > twoColValid -> ImportFormat.EXTENDED_CSV
            twoColValid > 0 -> ImportFormat.SIMPLE_CSV
            else -> ImportFormat.AUTO
        }
    }

    fun checkFormat(text: String, format: ImportFormat = ImportFormat.AUTO): FormatCheckResult {
        val detected = detectFormat(text)
        val effective = if (format == ImportFormat.AUTO) detected else format
        if (effective == ImportFormat.JSON) {
            val count = runCatching {
                val obj = JSONObject(text.trim())
                obj.optJSONArray("birthdays")?.length() ?: 0
            }.getOrDefault(0)
            return FormatCheckResult(detected, count, if (count == 0) 1 else 0)
        }
        val nonBlank = text.lines().filter { it.isNotBlank() }
        val valid = parseBirthdays(text, effective)
        return FormatCheckResult(
            detectedFormat = detected,
            validCount = valid.size,
            invalidCount = (nonBlank.size - valid.size).coerceAtLeast(0)
        )
    }

    fun parseBirthdays(text: String, format: ImportFormat = ImportFormat.AUTO): List<Birthday> {
        return text.lines()
            .filter { it.isNotBlank() }
            .mapIndexedNotNull { index, line ->
                parseLine(line, index, format)
            }
    }

    private fun parseLine(
        line: String,
        index: Int = 0,
        format: ImportFormat = ImportFormat.AUTO
    ): Birthday? {
        val parts = line.split(",").map { it.trim() }
        val id = UUID.nameUUIDFromBytes("$index:$line".toByteArray()).toString()

        return try {
            when (format) {
                ImportFormat.SIMPLE_CSV -> {
                    if (parts.size != 2) return null
                    val name = parts[0]
                    if (name.isBlank()) return null
                    val date = LocalDate.parse(parts[1])
                    Birthday(id = id, name = name, date = date, gender = null, originalLine = line)
                }
                ImportFormat.EXTENDED_CSV -> {
                    if (parts.size < 6) return null
                    val gender = parts[0].ifBlank { null }
                    val name = parts[4]
                    if (name.isBlank()) return null
                    val date = LocalDate.parse(parts[5])
                    Birthday(id = id, name = name, date = date, gender = gender, originalLine = line)
                }
                ImportFormat.AUTO, ImportFormat.JSON -> {
                    if (parts.size == 2) {
                        val name = parts[0]
                        if (name.isBlank()) return null
                        val date = LocalDate.parse(parts[1])
                        Birthday(id = id, name = name, date = date, gender = null, originalLine = line)
                    } else if (parts.size >= 6) {
                        val gender = parts[0].ifBlank { null }
                        val name = parts[4]
                        if (name.isBlank()) return null
                        val date = LocalDate.parse(parts[5])
                        Birthday(id = id, name = name, date = date, gender = gender, originalLine = line)
                    } else {
                        null
                    }
                }
            }
        } catch (e: DateTimeParseException) {
            null
        }
    }

    private fun parseDateSafe(value: String): LocalDate? {
        return try {
            LocalDate.parse(value)
        } catch (e: DateTimeParseException) {
            null
        }
    }

    fun getInvalidEntries(text: String, format: ImportFormat = ImportFormat.AUTO): List<String> {
        return text.lines()
            .filter { it.isNotBlank() && parseLine(it, format = format) == null }
    }

    fun toCsvText(birthdays: List<Birthday>): String {
        return birthdays.joinToString("\n") { b ->
            if (b.originalLine.isNotBlank() && b.originalLine.contains(b.name) && b.originalLine.contains(b.date.toString())) {
                b.originalLine
            } else {
                "${b.name}, ${b.date}"
            }
        }
    }
}
