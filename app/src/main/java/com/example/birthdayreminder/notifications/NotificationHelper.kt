package com.example.birthdayreminder.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.birthdayreminder.MainActivity
import com.example.birthdayreminder.R
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.NotificationStyle
import com.example.birthdayreminder.domain.BirthdayCalculator
import java.io.File
import java.time.LocalDate

data class DueReminder(
    val birthday: Birthday,
    val daysBefore: Int,
    val soundId: String,
    val style: NotificationStyle = NotificationStyle.FLOATING
)

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_PREFIX = "birthday_reminders_v3_"
    }

    private fun channelIdFor(soundId: String?, style: NotificationStyle): String =
        "${CHANNEL_PREFIX}${NotificationSound.getChannelKey(soundId)}_${style.id}"

    private fun ensureChannel(
        notificationManager: NotificationManager,
        soundId: String?,
        style: NotificationStyle
    ): String {
        val channelId = channelIdFor(soundId, style)
        val isSilent = NotificationSound.isSilent(soundId) || style == NotificationStyle.QUIET
        val label = NotificationSound.getDisplayName(context, soundId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = notificationManager.getNotificationChannel(channelId)
            if (existing == null) {
                val importance = when {
                    isSilent -> NotificationManager.IMPORTANCE_LOW
                    style == NotificationStyle.FLOATING || style == NotificationStyle.STICKY ->
                        NotificationManager.IMPORTANCE_HIGH
                    else -> NotificationManager.IMPORTANCE_DEFAULT
                }
                val channel = NotificationChannel(
                    channelId,
                    "Birthday Reminders (${style.label} • $label)",
                    importance
                ).apply {
                    description = "${style.description} ($label)"
                    val soundUri = NotificationSound.resolveUri(context, soundId)
                    if (soundUri != null && !isSilent) {
                        val attrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        setSound(soundUri, attrs)
                    } else {
                        setSound(null, null)
                    }
                    enableVibration(!isSilent)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
        return channelId
    }

    private fun priorityFor(soundId: String?, style: NotificationStyle): Int {
        if (NotificationSound.isSilent(soundId) || style == NotificationStyle.QUIET) {
            return NotificationCompat.PRIORITY_LOW
        }
        return when (style) {
            NotificationStyle.FLOATING, NotificationStyle.STICKY -> NotificationCompat.PRIORITY_HIGH
            NotificationStyle.STANDARD -> NotificationCompat.PRIORITY_DEFAULT
            NotificationStyle.QUIET -> NotificationCompat.PRIORITY_LOW
        }
    }

    private fun buildSingleNotification(
        channelId: String,
        name: String,
        upcomingAge: Int,
        daysBefore: Int,
        photoPath: String?,
        soundId: String?,
        style: NotificationStyle,
        notificationId: Int
    ): android.app.Notification {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (daysBefore) {
            0 -> "Today's $name's Birthday!"
            1 -> "$name's birthday is tomorrow!"
            else -> "$name's birthday in $daysBefore days"
        }
        val body = when (daysBefore) {
            0 -> "$name turns $upcomingAge today."
            else -> "$name will turn $upcomingAge."
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priorityFor(soundId, style))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(tapPendingIntent)
            .setOngoing(style == NotificationStyle.STICKY)
            .setAutoCancel(style != NotificationStyle.STICKY)

        if (style == NotificationStyle.FLOATING && !NotificationSound.isSilent(soundId)) {
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        if (style == NotificationStyle.STICKY) {
            val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_DISMISS_NOTIFICATION
                putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val dismissPending = PendingIntent.getBroadcast(
                context,
                notificationId + 50000,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Dismiss", dismissPending)
        }

        val photoFile = photoPath?.let { File(it) }
        if (photoFile != null && photoFile.exists()) {
            runCatching { BitmapFactory.decodeFile(photoFile.absolutePath) }.getOrNull()
                ?.let { bmp -> builder.setLargeIcon(bmp) }
        }

        return builder.build()
    }

    fun showDueReminders(reminders: List<DueReminder>, today: LocalDate = LocalDate.now()) {
        if (reminders.isEmpty()) return
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val bySoundAndStyle = reminders.groupBy { it.soundId to it.style }
        bySoundAndStyle.forEach { (key, group) ->
            val (soundId, style) = key
            val channelId = ensureChannel(notificationManager, soundId, style)
            if (group.size == 1) {
                val item = group.first()
                val b = item.birthday
                val upcomingAge = BirthdayCalculator.getUpcomingAge(b.date, today)
                val notifId = b.id.hashCode()
                val notification = buildSingleNotification(
                    channelId = channelId,
                    name = b.name,
                    upcomingAge = upcomingAge,
                    daysBefore = item.daysBefore,
                    photoPath = b.photoPath,
                    soundId = soundId,
                    style = style,
                    notificationId = notifId
                )
                notificationManager.notify(notifId, notification)
            } else {
                val notifId = key.hashCode()
                val tapIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val tapPendingIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    tapIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val title = "${group.size} Birthday Reminders"
                val lines = group.joinToString("\n") { item ->
                    when (item.daysBefore) {
                        0 -> "• ${item.birthday.name} (Today!)"
                        1 -> "• ${item.birthday.name} (Tomorrow)"
                        else -> "• ${item.birthday.name} (In ${item.daysBefore} days)"
                    }
                }
                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText(group.joinToString(", ") { it.birthday.name })
                    .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
                    .setPriority(priorityFor(soundId, style))
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setContentIntent(tapPendingIntent)
                    .setOngoing(style == NotificationStyle.STICKY)
                    .setAutoCancel(style != NotificationStyle.STICKY)

                if (style == NotificationStyle.STICKY) {
                    val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                        action = AlarmReceiver.ACTION_DISMISS_NOTIFICATION
                        putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
                    }
                    val dismissPending = PendingIntent.getBroadcast(
                        context,
                        notifId + 50000,
                        dismissIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Dismiss", dismissPending)
                }

                notificationManager.notify(notifId, builder.build())
            }
        }
    }

    fun showTestNotification(
        soundId: String?,
        style: NotificationStyle = NotificationStyle.FLOATING,
        daysBefore: Int = 0
    ) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = ensureChannel(notificationManager, soundId, style)
        val notifId = 99990 + daysBefore
        val notification = buildSingleNotification(
            channelId = channelId,
            name = "Test",
            upcomingAge = 25,
            daysBefore = daysBefore,
            photoPath = null,
            soundId = soundId,
            style = style,
            notificationId = notifId
        )
        notificationManager.notify(notifId, notification)
    }
}
