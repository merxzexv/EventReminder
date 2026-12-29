package com.example.birthdayreminder.notifications

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.example.birthdayreminder.R

enum class NotificationSound(
    val id: String,
    val displayName: String,
    val rawResId: Int?
) {
    SILENT("silent", "Silent", null),
    MORNING_BREEZE("morning_breeze", "Morning Breeze", R.raw.sound_morning_breeze);

    fun getSoundUri(context: Context): Uri? {
        val resId = rawResId ?: return null
        return Uri.parse("android.resource://${context.packageName}/$resId")
    }

    companion object {
        const val CUSTOM_URI_PREFIX = "uri:"

        fun isCustomUri(soundId: String?): Boolean {
            return soundId != null && soundId.startsWith(CUSTOM_URI_PREFIX)
        }

        fun extractCustomUri(soundId: String?): Uri? {
            if (!isCustomUri(soundId)) return null
            val raw = soundId!!.removePrefix(CUSTOM_URI_PREFIX)
            return runCatching { Uri.parse(raw) }.getOrNull()
        }

        fun toCustomSoundId(uri: Uri): String = "$CUSTOM_URI_PREFIX$uri"

        fun fromId(id: String?): NotificationSound {
            return entries.firstOrNull { it.id == id } ?: MORNING_BREEZE
        }

        fun resolveUri(context: Context, soundId: String?): Uri? {
            if (isCustomUri(soundId)) {
                return extractCustomUri(soundId)
            }
            return fromId(soundId).getSoundUri(context)
        }

        fun isSilent(soundId: String?): Boolean = soundId == SILENT.id

        fun getDisplayName(context: Context, soundId: String?): String {
            if (isCustomUri(soundId)) {
                val uri = extractCustomUri(soundId)
                val title = if (uri != null) {
                    runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
                } else null
                return if (!title.isNullOrBlank()) "Phone: $title" else "Custom Phone Sound"
            }
            return fromId(soundId).displayName
        }

        fun getChannelKey(soundId: String?): String {
            if (isCustomUri(soundId)) {
                return "custom_${soundId.hashCode()}"
            }
            return fromId(soundId).id
        }
    }
}
