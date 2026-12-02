package com.timer.ashora.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

object ReminderScheduler {

    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_TEXT = "extra_text"

    fun schedule(context: Context, taskId: Long, title: String, text: String, atMillis: Long) {
        if (atMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(context, taskId, title, text)
        runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
        }
    }

    fun cancel(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            alarmManager.cancel(pendingIntent(context, taskId, "", ""))
        }
    }

    private fun pendingIntent(
        context: Context,
        taskId: Long,
        title: String,
        text: String,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
            putExtra("extra_id", (2000 + (taskId % 10000)).toInt())
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifications.ensureChannels(context)
        val title = intent.getStringExtra("extra_title").orEmpty().ifBlank { "Ashora reminder" }
        val text = intent.getStringExtra("extra_text").orEmpty().ifBlank { "Asher says it is a good moment for this task." }
        val id = intent.getIntExtra("extra_id", 2000)
        Notifications.showTaskReminder(context, id, title, text)
    }
}
