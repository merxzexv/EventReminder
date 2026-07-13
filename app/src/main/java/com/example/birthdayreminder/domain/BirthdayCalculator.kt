package com.example.birthdayreminder.domain

import com.example.birthdayreminder.data.Birthday
import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit

object BirthdayCalculator {

    fun getAge(birthday: LocalDate, referenceDate: LocalDate = LocalDate.now()): Int {
        return ChronoUnit.YEARS.between(birthday, referenceDate).toInt()
    }

    fun getNextBirthdayDate(birthday: LocalDate, referenceDate: LocalDate = LocalDate.now()): LocalDate {
        val next = birthday.withYear(referenceDate.year)
        return if (next.isBefore(referenceDate) || next.isEqual(referenceDate)) {
            next.plusYears(1)
        } else {
            next
        }
    }

    fun getDaysUntilNextBirthday(birthday: LocalDate, referenceDate: LocalDate = LocalDate.now()): Long {
        val nextBirthday = getNextBirthdayDate(birthday, referenceDate)
        return ChronoUnit.DAYS.between(referenceDate, nextBirthday)
    }

    fun getUpcomingAge(birthday: LocalDate, referenceDate: LocalDate = LocalDate.now()): Int {
        val nextBirthday = getNextBirthdayDate(birthday, referenceDate)
        return ChronoUnit.YEARS.between(birthday, nextBirthday).toInt()
    }

    fun isToday(birthday: LocalDate, referenceDate: LocalDate = LocalDate.now()): Boolean {
        return birthday.month == referenceDate.month && birthday.dayOfMonth == referenceDate.dayOfMonth
    }

    fun getStatistics(birthdays: List<Birthday>, referenceDate: LocalDate = LocalDate.now()) : Map<String, Int> {
        var thisMonthCount = 0
        var next7DaysCount = 0
        
        birthdays.forEach { 
            if (it.date.month == referenceDate.month) {
                thisMonthCount++
            }
            val days = getDaysUntilNextBirthday(it.date, referenceDate)
            if (days in 1..7) {
                next7DaysCount++
            }
        }
        
        return mapOf(
            "Total People" to birthdays.size,
            "This Month" to thisMonthCount,
            "Next 7 Days" to next7DaysCount
        )
    }
    
    fun getBirthdaysOnDate(birthdays: List<Birthday>, date: LocalDate): List<Birthday> {
        return birthdays.filter { it.date.month == date.month && it.date.dayOfMonth == date.dayOfMonth }
    }
}
