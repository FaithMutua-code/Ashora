package com.timer.ashora.notifications

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object Feedback {

    /** A warm double buzz that pairs with the completion sound. */
    fun vibrateCompletion(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager?.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE) {
                return
            }
        }
        vibrate(context, longArrayOf(0, 45, 110, 45, 160, 60))
    }

    fun tap(context: Context, haptics: Boolean) {
        if (haptics) vibrate(context, longArrayOf(0, 18))
    }

    private fun vibrate(context: Context, pattern: LongArray) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }
}
