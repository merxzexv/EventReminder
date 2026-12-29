package com.example.birthdayreminder

import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.BirthdayJsonSerializer
import com.example.birthdayreminder.data.Category
import com.example.birthdayreminder.data.DefaultCategories
import com.example.birthdayreminder.data.PersonReminderConfig
import com.example.birthdayreminder.data.ReminderSchedule
import com.example.birthdayreminder.domain.BirthdayManager
import com.example.birthdayreminder.domain.ImportFormat
import com.example.birthdayreminder.notifications.ReminderScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class BirthdayReminderTests {

    @Test
    fun parseBirthdays_supportsBothFormats() {
        val text = """
            John Smith, 1995-05-15
            Male, 1, Blue, 10, Robert Brown, 1980-03-12
            Invalid line
        """.trimIndent()

        val parsed = BirthdayManager.parseBirthdays(text)
        assertEquals(2, parsed.size)
        assertEquals("John Smith", parsed[0].name)
        assertEquals(LocalDate.of(1995, 5, 15), parsed[0].date)
        assertEquals("Robert Brown", parsed[1].name)
        assertEquals("Male", parsed[1].gender)
    }

    @Test
    fun defaultCategories_hasSixExpectedDefaults() {
        val names = DefaultCategories.all.map { it.name }.toSet()
        assertEquals(setOf("School", "College", "Relatives", "Friends", "Family", "Office"), names)
    }

    @Test
    fun reminderConfig_resolveAndRestoreDefault() {
        val defaultSchedule = ReminderSchedule(
            enabled = true,
            time = LocalTime.of(9, 0),
            daysBefore = setOf(0, 1),
            soundId = "gentle_chime"
        )

        val defaultPerson = PersonReminderConfig(useDefault = true)
        assertEquals(defaultSchedule, defaultPerson.resolve(defaultSchedule))

        val mutedPerson = PersonReminderConfig(useDefault = false, enabled = false)
        assertNull(mutedPerson.resolve(defaultSchedule))

        val customPerson = PersonReminderConfig(
            useDefault = false,
            enabled = true,
            customTime = LocalTime.of(18, 30),
            customDaysBefore = setOf(3),
            customSoundId = "silent"
        )
        val resolved = customPerson.resolve(defaultSchedule)
        assertNotNull(resolved)
        assertEquals(LocalTime.of(18, 30), resolved!!.time)
        assertEquals(setOf(3), resolved.daysBefore)
        assertEquals("silent", resolved.soundId)
    }

    @Test
    fun reminderScheduleCalculator_findsNextAndDueReminders() {
        val defaultSchedule = ReminderSchedule(
            enabled = true,
            time = LocalTime.of(9, 0),
            daysBefore = setOf(0),
            soundId = "gentle_chime"
        )
        val alice = Birthday(
            id = "1",
            name = "Alice",
            date = LocalDate.of(1995, 5, 15),
            categoryIds = setOf("cat_friends"),
            reminderConfig = PersonReminderConfig(useDefault = true)
        )
        val bob = Birthday(
            id = "2",
            name = "Bob",
            date = LocalDate.of(1990, 5, 20),
            reminderConfig = PersonReminderConfig(
                useDefault = false,
                enabled = true,
                customTime = LocalTime.of(8, 0),
                customDaysBefore = setOf(5),
                customSoundId = "classic_ding"
            )
        )

        val now = LocalDateTime.of(2026, 5, 15, 7, 55)
        val next = ReminderScheduleCalculator.findNextTriggerTime(listOf(alice, bob), defaultSchedule, now)
        assertEquals(LocalDateTime.of(2026, 5, 15, 8, 0), next)

        val atEight = LocalDateTime.of(2026, 5, 15, 8, 1)
        val due = ReminderScheduleCalculator.findDueReminders(listOf(alice, bob), defaultSchedule, atEight)
        assertEquals(1, due.size)
        assertEquals("Bob", due[0].birthday.name)
        assertEquals(5, due[0].daysBefore)
        assertEquals("classic_ding", due[0].soundId)
    }

    @Test
    fun jsonSerializer_roundTripPreservesAllFields() {
        val cats = listOf(Category("cat_1", "VIP", 0xFF1E88E5))
        val birthdays = listOf(
            Birthday(
                id = "b1",
                name = "Alice",
                date = LocalDate.of(1995, 5, 15),
                gender = "Female",
                photoPath = "/data/user/0/app/files/avatars/b1.jpg",
                categoryIds = setOf("cat_1"),
                reminderConfig = PersonReminderConfig(
                    useDefault = false,
                    enabled = true,
                    customTime = LocalTime.of(10, 15),
                    customDaysBefore = setOf(0, 7),
                    customSoundId = "birthday_harp"
                )
            )
        )

        val catsJson = BirthdayJsonSerializer.categoriesToJson(cats)
        val decodedCats = BirthdayJsonSerializer.categoriesFromJson(catsJson)
        assertEquals(cats, decodedCats)

        val bJson = BirthdayJsonSerializer.birthdaysToJson(birthdays)
        val decodedBirthdays = BirthdayJsonSerializer.birthdaysFromJson(bJson)
        assertEquals(1, decodedBirthdays.size)
        assertEquals(birthdays[0], decodedBirthdays[0])
        assertTrue(decodedBirthdays[0].categoryIds.contains("cat_1"))
    }

    @Test
    fun formatChecker_detectsSixColumnAndTwoColumnFormats() {
        val sixCol = "Male, 1, Blue, 10, Robert Brown, 1980-03-12\nFemale, 2, Red, 5, Mary White, 1992-07-30"
        val checkSix = BirthdayManager.checkFormat(sixCol)
        assertEquals(ImportFormat.EXTENDED_CSV, checkSix.detectedFormat)
        assertEquals(2, checkSix.validCount)
        assertEquals(0, checkSix.invalidCount)

        val twoCol = "John Smith, 1995-05-15\nJane Doe, 1998-10-22"
        val checkTwo = BirthdayManager.checkFormat(twoCol)
        assertEquals(ImportFormat.SIMPLE_CSV, checkTwo.detectedFormat)
        assertEquals(2, checkTwo.validCount)

        assertEquals(0, BirthdayManager.parseBirthdays(twoCol, ImportFormat.EXTENDED_CSV).size)
    }
}
