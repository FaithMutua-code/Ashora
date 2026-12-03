package com.timer.ashora.notifications

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import androidx.annotation.RawRes
import com.timer.ashora.R

/** The six sounds bundled with Ashora, all real audio assets in res/raw. */
enum class CompletionSound(
    val key: String,
    val label: String,
    val emoji: String,
    @RawRes val resId: Int,
) {
    GENTLE_BELL("gentle_bell", "Gentle Bell", "\uD83D\uDD14", R.raw.gentle_bell),
    MAGIC_CHIME("magic_chime", "Magic Chime", "\u2728", R.raw.magic_chime),
    KITTY_BELL("kitty_bell", "Kitty Bell", "\uD83D\uDC3E", R.raw.kitty_bell),
    WOODEN_CHIME("wooden_chime", "Wooden Chime", "\uD83C\uDFB5", R.raw.wooden_chime),
    CLASSIC_ALARM("classic_alarm", "Classic Alarm", "\u23F0", R.raw.classic_alarm),
    SOFT_PIANO("soft_piano", "Soft Piano", "\uD83C\uDFB9", R.raw.soft_piano);

    companion object {
        fun fromKey(key: String?): CompletionSound =
            entries.firstOrNull { it.key == key } ?: GENTLE_BELL
    }
}

/**
 * Plays the completion alarm. One player is kept for the whole process, so a new
 * alarm or a dismissal can never leave two sounds overlapping, and stopping is
 * always possible from the completion screen or its notification.
 */
object AlarmPlayer {

    private const val PLAY_GAIN = 0.9f

    private var player: MediaPlayer? = null
    private var playingKey: String? = null

    fun play(context: Context, sound: CompletionSound, volumePercent: Int, loop: Boolean) {
        stop()
        if (!canPlay(context)) return
        val volume = (volumePercent.coerceIn(0, 100) / 100f) * PLAY_GAIN
        if (volume <= 0.005f) return

        val media = MediaPlayer()
        runCatching {
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            val descriptor = context.resources.openRawResourceFd(sound.resId)
                ?: error("Missing sound asset ${sound.key}")
            descriptor.use {
                media.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            media.isLooping = loop
            media.setVolume(volume, volume)
            media.prepare()
            media.start()
            player = media
            playingKey = sound.key
        }.onFailure {
            runCatching { media.release() }
            player = null
            playingKey = null
        }
    }

    fun stop() {
        player?.let { media ->
            runCatching { if (media.isPlaying) media.stop() }
            runCatching { media.release() }
        }
        player = null
        playingKey = null
    }

    fun isPlaying(): Boolean =
        player?.let { media -> runCatching { media.isPlaying }.getOrDefault(false) } ?: false

    fun playingKey(): String? = playingKey

    /**
     * Silent mode and a fully silenced device stay silent: Ashora never overrides
     * the ringer or a Do Not Disturb session.
     */
    private fun canPlay(context: Context): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio?.ringerMode == AudioManager.RINGER_MODE_SILENT) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager?.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE) {
                return false
            }
        }
        return true
    }
}

/** One entry point for everything that should happen when a phase ends. */
object TimerAlerts {

    fun complete(
        context: Context,
        title: String,
        text: String,
        sound: CompletionSound,
        volumePercent: Int,
        soundsEnabled: Boolean,
        vibrate: Boolean,
        repeatUntilDismissed: Boolean,
        notificationsEnabled: Boolean,
    ) {
        if (soundsEnabled) {
            AlarmPlayer.play(
                context = context,
                sound = sound,
                volumePercent = volumePercent,
                loop = repeatUntilDismissed,
            )
        }
        if (vibrate) Feedback.vibrateCompletion(context)
        if (notificationsEnabled) Notifications.showCompletion(context, title, text)
    }
}
