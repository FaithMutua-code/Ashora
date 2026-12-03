package com.timer.ashora.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/** Lets the completion notification stop a repeating alarm without opening the app. */
class AlarmDismissReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        AlarmPlayer.stop()
        runCatching {
            NotificationManagerCompat.from(context)
                .cancel(Notifications.COMPLETION_NOTIFICATION_ID)
        }
    }
}
