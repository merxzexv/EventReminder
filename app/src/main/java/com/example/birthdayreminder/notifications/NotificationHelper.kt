package com.example.birthdayreminder.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.birthdayreminder.R
import com.example.birthdayreminder.data.Birthday

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "birthday_reminders"
        private const val CHANNEL_NAME = "Birthday Reminders"
    }

    fun showBirthdayNotification(birthdays: List<Birthday>) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val title = "Birthday Reminder"
        val content = if (birthdays.size == 1) {
            "Today is ${birthdays[0].name}'s birthday!"
        } else {
            "Today's birthdays:\n" + birthdays.joinToString("\n") { it.name }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Use existing icon
            .setContentTitle(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }
}
