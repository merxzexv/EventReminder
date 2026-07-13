package com.example.birthdayreminder.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.birthdayreminder.data.BirthdayRepository
import com.example.birthdayreminder.data.DataStoreManager
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.domain.BirthdayManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            scheduleDailyAlarm(context)
            return
        }

        val repository = BirthdayRepository(DataStoreManager(context))
        val notificationHelper = NotificationHelper(context)

        CoroutineScope(Dispatchers.IO).launch {
            val text = repository.birthdaysText.first()
            val birthdays = BirthdayManager.parseBirthdays(text)
            val todayBirthdays = birthdays.filter { BirthdayCalculator.isToday(it.date) }

            if (todayBirthdays.isNotEmpty()) {
                notificationHelper.showBirthdayNotification(todayBirthdays)
            }
            
            // Re-schedule for tomorrow
            scheduleDailyAlarm(context)
        }
    }

    companion object {
        fun scheduleDailyAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val repository = BirthdayRepository(DataStoreManager(context))
            
            CoroutineScope(Dispatchers.IO).launch {
                val timeStr = repository.notificationTime.first()
                val time = try {
                    LocalTime.parse(timeStr)
                } catch (e: Exception) {
                    LocalTime.of(9, 0)
                }

                val calendar = Calendar.getInstance().apply {
                    timeInMillis = System.currentTimeMillis()
                    set(Calendar.HOUR_OF_DAY, time.hour)
                    set(Calendar.MINUTE, time.minute)
                    set(Calendar.SECOND, 0)
                    
                    if (before(Calendar.getInstance())) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                calendar.timeInMillis,
                                pendingIntent
                            )
                        } else {
                            // Fallback to inexact or ask for permission (simplified here)
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                calendar.timeInMillis,
                                pendingIntent
                            )
                        }
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.timeInMillis,
                            pendingIntent
                        )
                    }
                } catch (e: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            }
        }
    }
}
