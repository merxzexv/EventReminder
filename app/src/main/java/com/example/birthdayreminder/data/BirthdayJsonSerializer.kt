package com.example.birthdayreminder.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

object BirthdayJsonSerializer {

    fun birthdaysToJson(birthdays: List<Birthday>): String {
        val arr = JSONArray()
        for (b in birthdays) {
            val obj = JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("date", b.date.toString())
                if (b.gender != null) put("gender", b.gender)
                if (b.photoPath != null) put("photoPath", b.photoPath)
                put("categoryIds", JSONArray(b.categoryIds.toList()))
                put("reminderConfig", JSONObject().apply {
                    put("useDefault", b.reminderConfig.useDefault)
                    put("enabled", b.reminderConfig.enabled)
                    if (b.reminderConfig.customTime != null) {
                        put("customTime", b.reminderConfig.customTime.toString())
                    }
                    if (b.reminderConfig.customDaysBefore != null) {
                        put("customDaysBefore", JSONArray(b.reminderConfig.customDaysBefore.toList()))
                    }
                    if (b.reminderConfig.customSoundId != null) {
                        put("customSoundId", b.reminderConfig.customSoundId)
                    }
                })
                if (b.originalLine.isNotEmpty()) put("originalLine", b.originalLine)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun birthdaysFromJson(json: String): List<Birthday> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        val result = ArrayList<Birthday>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
            val name = obj.getString("name")
            val date = LocalDate.parse(obj.getString("date"))
            val gender = if (obj.has("gender") && !obj.isNull("gender")) obj.getString("gender") else null
            val photoPath = if (obj.has("photoPath") && !obj.isNull("photoPath")) obj.getString("photoPath") else null

            val catIds = mutableSetOf<String>()
            val catArr = obj.optJSONArray("categoryIds")
            if (catArr != null) {
                for (j in 0 until catArr.length()) {
                    catIds.add(catArr.getString(j))
                }
            }

            val rcObj = obj.optJSONObject("reminderConfig")
            val reminderConfig = if (rcObj != null) {
                val daysArr = rcObj.optJSONArray("customDaysBefore")
                val daysSet = if (daysArr != null) {
                    (0 until daysArr.length()).map { daysArr.getInt(it) }.toSet()
                } else null
                val timeStr = if (rcObj.has("customTime") && !rcObj.isNull("customTime")) {
                    rcObj.getString("customTime")
                } else null
                val soundId = if (rcObj.has("customSoundId") && !rcObj.isNull("customSoundId")) {
                    rcObj.getString("customSoundId")
                } else null
                PersonReminderConfig(
                    useDefault = rcObj.optBoolean("useDefault", true),
                    enabled = rcObj.optBoolean("enabled", true),
                    customTime = timeStr?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
                    customDaysBefore = daysSet,
                    customSoundId = soundId
                )
            } else {
                PersonReminderConfig()
            }

            val originalLine = obj.optString("originalLine", "")
            result.add(
                Birthday(
                    id = id,
                    name = name,
                    date = date,
                    gender = gender,
                    photoPath = photoPath,
                    categoryIds = catIds,
                    reminderConfig = reminderConfig,
                    originalLine = originalLine
                )
            )
        }
        return result
    }

    fun categoriesToJson(categories: List<Category>): String {
        val arr = JSONArray()
        for (c in categories) {
            val obj = JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("colorHex", c.colorHex)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun categoriesFromJson(json: String): List<Category> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        val result = ArrayList<Category>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                Category(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    colorHex = obj.optLong("colorHex", 0xFF6750A4)
                )
            )
        }
        return result
    }

    fun exportFullBackupJson(
        birthdays: List<Birthday>,
        categories: List<Category>,
        defaultSchedule: ReminderSchedule
    ): String {
        return JSONObject().apply {
            put("version", 2)
            put("categories", JSONArray(categoriesToJson(categories)))
            put("birthdays", JSONArray(birthdaysToJson(birthdays)))
            put("defaultSchedule", JSONObject().apply {
                put("enabled", defaultSchedule.enabled)
                put("time", defaultSchedule.time.toString())
                put("daysBefore", JSONArray(defaultSchedule.daysBefore.toList()))
                put("soundId", defaultSchedule.soundId)
            })
        }.toString(2)
    }
}
