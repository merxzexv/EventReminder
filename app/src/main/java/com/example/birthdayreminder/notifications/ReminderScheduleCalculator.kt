package com.example.birthdayreminder.notifications

import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.NotificationStyle
import com.example.birthdayreminder.data.ReminderSchedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

object ReminderScheduleCalculator {

    data class ScheduledTrigger(
        val triggerTime: LocalDateTime,
        val birthday: Birthday,
        val daysBefore: Int,
        val soundId: String
    )

    /**
     * Computes the next trigger DateTime strictly after [now] for a single (birthday, daysBefore) pair.
     */
    fun nextTriggerFor(
        birthday: Birthday,
        daysBefore: Int,
        schedule: ReminderSchedule,
        now: LocalDateTime
    ): LocalDateTime {
        val today = now.toLocalDate()
        var candidateYear = today.year
        while (true) {
            val bdayInYear = safeWithYear(birthday.date, candidateYear)
            val triggerDate = bdayInYear.minusDays(daysBefore.toLong())
            val triggerDateTime = LocalDateTime.of(triggerDate, schedule.time)
            if (triggerDateTime.isAfter(now)) {
                return triggerDateTime
            }
            candidateYear++
            if (candidateYear > today.year + 5) {
                return triggerDateTime
            }
        }
    }

    fun findNextTriggerTime(
        birthdays: List<Birthday>,
        defaultSchedule: ReminderSchedule,
        now: LocalDateTime
    ): LocalDateTime? {
        var earliest: LocalDateTime? = null
        for (b in birthdays) {
            val schedule = b.reminderConfig.resolve(defaultSchedule) ?: continue
            for (daysBefore in schedule.daysBefore) {
                val trigger = nextTriggerFor(b, daysBefore, schedule, now)
                if (earliest == null || trigger.isBefore(earliest)) {
                    earliest = trigger
                }
            }
        }
        return earliest
    }

    /**
     * Finds all reminders that are due at [now] within a window (e.g., scheduled between
     * [now - windowMinutesBefore] and [now + windowMinutesAfter]).
     */
    fun findDueReminders(
        birthdays: List<Birthday>,
        defaultSchedule: ReminderSchedule,
        now: LocalDateTime,
        windowMinutesBefore: Long = 15,
        windowMinutesAfter: Long = 2
    ): List<DueReminder> {
        val due = mutableListOf<DueReminder>()
        val today = now.toLocalDate()

        for (b in birthdays) {
            val schedule = b.reminderConfig.resolve(defaultSchedule) ?: continue
            for (daysBefore in schedule.daysBefore) {
                // Check target birthday in today's year or next year (for Dec -> Jan wrap)
                for (yearOffset in 0..1) {
                    val bdayInYear = safeWithYear(b.date, today.year + yearOffset)
                    val triggerDate = bdayInYear.minusDays(daysBefore.toLong())
                    val triggerDateTime = LocalDateTime.of(triggerDate, schedule.time)
                    val diffMinutes = ChronoUnit.MINUTES.between(triggerDateTime, now)
                    if (diffMinutes in -windowMinutesAfter..windowMinutesBefore) {
                        due.add(
                            DueReminder(
                                birthday = b,
                                daysBefore = daysBefore,
                                soundId = schedule.soundId,
                                style = schedule.style
                            )
                        )
                        break
                    }
                }
            }
        }
        return due
    }

    private fun safeWithYear(date: LocalDate, year: Int): LocalDate {
        return try {
            date.withYear(year)
        } catch (e: Exception) {
            // Feb 29 on non-leap year -> Feb 28
            LocalDate.of(year, date.month, minOf(date.dayOfMonth, 28))
        }
    }
}
