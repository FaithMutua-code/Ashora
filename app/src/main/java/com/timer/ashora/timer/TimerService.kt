package com.timer.ashora.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.timer.ashora.AshoraApplication
import com.timer.ashora.R
import com.timer.ashora.notifications.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps the focus timer accurate while Ashora is backgrounded and mirrors the
 * countdown into an ongoing notification.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null
    private var tickJob: Job? = null

    private val timer: FocusTimer
        get() = (application as AshoraApplication).container.timer

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)

        val notification = Notifications.timerNotification(
            context = this,
            title = getString(R.string.timer_notification_title),
            text = timer.notificationText(),
            progressPercent = (timer.state.value.progress * 100).toInt(),
            running = true,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                Notifications.TIMER_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(Notifications.TIMER_NOTIFICATION_ID, notification)
        }

        stateJob = scope.launch {
            timer.state.collect { state ->
                if (!state.isRunning) {
                    stopSelf()
                } else {
                    updateNotification()
                }
            }
        }
        tickJob = scope.launch {
            while (isActive) {
                delay(1_000)
                timer.tick()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> timer.pause()
            ACTION_STOP -> {
                timer.pause()
                stopSelf()
            }
            else -> updateNotification()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stateJob?.cancel()
        tickJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun updateNotification() {
        val state = timer.state.value
        if (!state.isRunning) return
        val notification = Notifications.timerNotification(
            context = this,
            title = getString(R.string.timer_notification_title),
            text = timer.notificationText(),
            progressPercent = (state.progress * 100).toInt(),
            running = true,
        )
        runCatching {
            NotificationManagerCompat.from(this)
                .notify(Notifications.TIMER_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.timer.ashora.action.PAUSE_TIMER"
        const val ACTION_STOP = "com.timer.ashora.action.STOP_TIMER"

        fun ensureRunning(context: Context) {
            val intent = Intent(context, TimerService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, TimerService::class.java)) }
        }

        /** The running service already observes the timer state. */
        fun refresh(context: Context) {
            // No-op: the foreground service collects timer state directly.
        }
    }
}
