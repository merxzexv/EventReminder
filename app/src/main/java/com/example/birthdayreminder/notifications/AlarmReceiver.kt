package com.example.birthdayreminder.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.birthdayreminder.data.BirthdayRepository
import com.example.birthdayreminder.data.DataStoreManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_DISMISS_NOTIFICATION) {
            val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
            if (notifId != -1) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(notifId)
            }
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val isSystemRescheduleEvent = action == Intent.ACTION_BOOT_COMPLETED ||
                    action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
                    action == Intent.ACTION_TIME_CHANGED ||
                    action == Intent.ACTION_TIMEZONE_CHANGED ||
                    action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)

                if (!isSystemRescheduleEvent) {
                    val dataStore = DataStoreManager(appContext)
                    val repository = BirthdayRepository(appContext, dataStore)
                    repository.ensureInitialized()
                    val birthdays = repository.birthdays.value
                    val defaultSchedule = repository.defaultReminderSchedule.first()
                    val now = LocalDateTime.now()

                    val due = ReminderScheduleCalculator.findDueReminders(
                        birthdays = birthdays,
                        defaultSchedule = defaultSchedule,
                        now = now
                    )
                    val filteredDue = filterUnnotified(appContext, due, now.toLocalDate())
                    if (filteredDue.isNotEmpty()) {
                        NotificationHelper(appContext).showDueReminders(filteredDue, now.toLocalDate())
                        markNotified(appContext, filteredDue, now.toLocalDate())
                    }
                }

                scheduleNextAlarmBlocking(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun filterUnnotified(
        context: Context,
        due: List<DueReminder>,
        today: LocalDate
    ): List<DueReminder> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sentToday = prefs.getStringSet(today.toString(), emptySet()) ?: emptySet()
        return due.filter { "${it.birthday.id}:${it.daysBefore}" !in sentToday }
    }

    private fun markNotified(
        context: Context,
        due: List<DueReminder>,
        today: LocalDate
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = today.toString()
        val existing = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        due.forEach { existing.add("${it.birthday.id}:${it.daysBefore}") }
        val editor = prefs.edit()
        // Prune keys older than 2 days
        prefs.all.keys.filter { it != key && it != today.minusDays(1).toString() }.forEach {
            editor.remove(it)
        }
        editor.putStringSet(key, existing).apply()
    }

    companion object {
        const val ACTION_DISMISS_NOTIFICATION = "com.example.birthdayreminder.ACTION_DISMISS_NOTIFICATION"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        private const val PREFS_NAME = "reminder_delivery_log"
        private const val REQUEST_CODE = 1001

        fun canScheduleExactAlarms(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return alarmManager.canScheduleExactAlarms()
        }

        fun scheduleDailyAlarm(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                scheduleNextAlarmBlocking(appContext)
            }
        }

        suspend fun scheduleNextAlarmBlocking(context: Context): LocalDateTime? {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dataStore = DataStoreManager(context)
            val repository = BirthdayRepository(context, dataStore)
            repository.ensureInitialized()

            val birthdays = repository.birthdays.value
            val defaultSchedule = repository.defaultReminderSchedule.first()
            val now = LocalDateTime.now()
            val nextTrigger = ReminderScheduleCalculator.findNextTriggerTime(
                birthdays = birthdays,
                defaultSchedule = defaultSchedule,
                now = now
            )

            if (nextTrigger == null) {
                alarmManager.cancel(pendingIntent)
                return null
            }

            val triggerMillis = nextTrigger
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                }
            } catch (e: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }

            return nextTrigger
        }
    }
}
