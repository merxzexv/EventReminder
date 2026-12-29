package com.example.birthdayreminder.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri

class SoundPreviewPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun play(context: Context, sound: NotificationSound) {
        val uri = sound.getSoundUri(context) ?: run {
            stop()
            return
        }
        playUri(context, uri)
    }

    fun playSoundId(context: Context, soundId: String?) {
        if (NotificationSound.isSilent(soundId)) {
            stop()
            return
        }
        val uri = NotificationSound.resolveUri(context, soundId) ?: run {
            stop()
            return
        }
        playUri(context, uri)
    }

    fun playUri(context: Context, uri: Uri) {
        stop()
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    it.release()
                    if (mediaPlayer === it) mediaPlayer = null
                }
                prepare()
                start()
            }
            mediaPlayer = player
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }
}
