package com.timer.ashora.timer

import android.content.Context
import android.os.SystemClock
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.formatClock
import com.timer.ashora.data.model.pawPointsFor
import com.timer.ashora.data.prefs.SettingsRepository
import com.timer.ashora.data.prefs.dndAppliesTo
import com.timer.ashora.data.repository.RewardRepository
import com.timer.ashora.data.repository.SessionRepository
import com.timer.ashora.notifications.AlarmPlayer
import com.timer.ashora.notifications.CompletionSound
import com.timer.ashora.notifications.FocusDnd
import com.timer.ashora.notifications.TimerAlerts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

enum class TimerPhase(val label: String) {
    FOCUS("Focus"),
    BREAK("Break"),
}

data class TimerState(
    val activity: AsherActivity = AsherActivity.STUDY,
    val phase: TimerPhase = TimerPhase.FOCUS,
    val plannedSeconds: Int = 25 * 60,
    /** The focus length to restore after a break, so custom times survive cycles. */
    val focusSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedFocusInCycle: Int = 0,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val sessionStartMillis: Long = 0L,
    val readyForNextPhase: Boolean = false,
) {
    /** Whole minutes, rounded up, used for session records and paw points. */
    val plannedMinutes: Int get() = ((plannedSeconds + 59) / 60).coerceAtLeast(0)

    val progress: Float
        get() = if (totalSeconds <= 0) 0f else {
            ((totalSeconds - remainingSeconds).toFloat() / totalSeconds).coerceIn(0f, 1f)
        }

    val elapsedSeconds: Int
        get() = (totalSeconds - remainingSeconds).coerceAtLeast(0)

    val hasStarted: Boolean get() = remainingSeconds < totalSeconds || isRunning
}

sealed interface TimerEvent {
    data class FocusCompleted(
        val activity: AsherActivity,
        val minutes: Int,
        val points: Int,
    ) : TimerEvent

    data class BreakStarted(val minutes: Int, val longBreak: Boolean) : TimerEvent
    data object BreakCompleted : TimerEvent
    data class SessionEnded(val partialMinutes: Int) : TimerEvent
}

class FocusTimer(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val rewardRepository: RewardRepository,
    private val focusDnd: FocusDnd,
    private val scope: CoroutineScope,
) {

    private val prefs = context.getSharedPreferences("ashora_timer", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    private var ticker: Job? = null
    private var endAtElapsed: Long = 0L
    private var finishing = false

    init {
        restore()
        reconcileDnd()
    }

    // region public controls

    fun selectActivity(activity: AsherActivity) {
        if (_state.value.isRunning) return
        _state.update { it.copy(activity = activity) }
        persist()
    }

    /** Accepts any duration, from a preset or the custom wheel picker, in seconds. */
    fun selectDuration(seconds: Int) {
        val safe = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        val current = _state.value
        if (current.isRunning) return
        _state.update {
            it.copy(
                plannedSeconds = safe,
                focusSeconds = safe,
                totalSeconds = safe,
                remainingSeconds = safe,
                phase = TimerPhase.FOCUS,
                readyForNextPhase = false,
            )
        }
        persist()
    }

    fun start(
        activity: AsherActivity = _state.value.activity,
        seconds: Int = _state.value.plannedSeconds,
        taskId: Long? = _state.value.taskId,
        taskTitle: String = _state.value.taskTitle,
    ) {
        val safe = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        AlarmPlayer.stop()
        _state.update {
            it.copy(
                activity = activity,
                phase = TimerPhase.FOCUS,
                plannedSeconds = safe,
                focusSeconds = safe,
                totalSeconds = safe,
                remainingSeconds = safe,
                taskId = taskId,
                taskTitle = taskTitle,
                sessionStartMillis = System.currentTimeMillis(),
                completedFocusInCycle = 0,
                readyForNextPhase = false,
            )
        }
        beginRunning()
    }

    fun pause() {
        if (!_state.value.isRunning) return
        val remaining = remainingSecondsNow()
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        _state.update { it.copy(isRunning = false, remainingSeconds = remaining) }
        TimerService.stop(context)
        // A paused session stops hushing notifications until it resumes.
        focusDnd.deactivate()
        persist()
        refreshNotification()
    }

    fun resume() {
        val state = _state.value
        if (state.isRunning) return
        if (state.remainingSeconds <= 0) return
        if (state.sessionStartMillis == 0L) {
            _state.update { it.copy(sessionStartMillis = System.currentTimeMillis()) }
        }
        beginRunning()
    }

    fun toggle() {
        if (_state.value.isRunning) pause() else resume()
    }

    fun reset() {
        AlarmPlayer.stop()
        val state = _state.value
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        TimerService.stop(context)
        _state.update {
            it.copy(
                isRunning = false,
                phase = TimerPhase.FOCUS,
                totalSeconds = it.plannedSeconds,
                remainingSeconds = it.plannedSeconds,
                readyForNextPhase = false,
                sessionStartMillis = 0L,
            )
        }
        restoreDndAfterSession()
        persist()
        refreshNotification()
    }

    /** Ends the session early, keeping an honest partial record. */
    fun endSession() {
        AlarmPlayer.stop()
        val state = _state.value
        val elapsed = elapsedSecondsNow()
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        TimerService.stop(context)

        val minutes = ceil(elapsed / 60.0).toInt().coerceAtLeast(0)
        if (state.phase == TimerPhase.FOCUS && elapsed >= 60 && state.sessionStartMillis > 0L) {
            scope.launch {
                sessionRepository.record(
                    FocusSession(
                        activity = state.activity,
                        startedAt = state.sessionStartMillis,
                        endedAt = System.currentTimeMillis(),
                        minutes = minutes,
                        points = 0,
                        completed = false,
                        taskId = state.taskId,
                        taskTitle = state.taskTitle,
                    ),
                )
                _events.emit(TimerEvent.SessionEnded(minutes))
            }
        } else {
            scope.launch { _events.emit(TimerEvent.SessionEnded(minutes)) }
        }

        _state.update {
            it.copy(
                isRunning = false,
                phase = TimerPhase.FOCUS,
                totalSeconds = it.plannedSeconds,
                remainingSeconds = it.plannedSeconds,
                readyForNextPhase = false,
                sessionStartMillis = 0L,
            )
        }
        restoreDndAfterSession()
        persist()
        refreshNotification()
    }

    fun skipPhase() {
        val state = _state.value
        if (state.phase != TimerPhase.BREAK) return
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        val settings = settingsRepository
        scope.launch {
            settings.current()
            val focusSeconds = state.focusSeconds
            _state.update {
                it.copy(
                    phase = TimerPhase.FOCUS,
                    plannedSeconds = focusSeconds,
                    totalSeconds = focusSeconds,
                    remainingSeconds = focusSeconds,
                    isRunning = false,
                    readyForNextPhase = false,
                    sessionStartMillis = 0L,
                )
            }
            TimerService.stop(context)
            persist()
            refreshNotification()
            _events.emit(TimerEvent.BreakCompleted)
        }
    }

    fun clearTaskLink() {
        _state.update { it.copy(taskId = null, taskTitle = "") }
        persist()
    }

    fun linkTask(taskId: Long, taskTitle: String) {
        _state.update { it.copy(taskId = taskId, taskTitle = taskTitle) }
        persist()
    }

    /** Called by the foreground service and the in-app ticker. */
    fun tick() {
        if (!_state.value.isRunning || endAtElapsed == 0L) return
        val remaining = remainingSecondsNow()
        if (remaining != _state.value.remainingSeconds) {
            _state.update { it.copy(remainingSeconds = remaining) }
        }
        if (remaining <= 0) {
            completePhase()
        }
    }

    // endregion

    // region internals

    private fun beginRunning() {
        val remaining = _state.value.remainingSeconds.coerceAtLeast(1)
        endAtElapsed = SystemClock.elapsedRealtime() + remaining * 1000L
        _state.update { it.copy(isRunning = true) }
        startTicker()
        TimerService.ensureRunning(context)
        persist()
        refreshNotification()
        syncDnd()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                delay(500)
                tick()
            }
        }
    }

    private fun remainingSecondsNow(): Int {
        if (endAtElapsed == 0L) return _state.value.remainingSeconds
        val millisLeft = endAtElapsed - SystemClock.elapsedRealtime()
        return ceil(millisLeft / 1000.0).toInt().coerceAtLeast(0)
    }

    private fun elapsedSecondsNow(): Int {
        val state = _state.value
        val remaining = if (state.isRunning) remainingSecondsNow() else state.remainingSeconds
        return (state.totalSeconds - remaining).coerceAtLeast(0)
    }

    private fun completePhase() {
        if (finishing) return
        finishing = true
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        val state = _state.value
        _state.update { it.copy(isRunning = false, remainingSeconds = 0) }
        TimerService.stop(context)

        scope.launch {
            try {
                val settings = settingsRepository.current()
                if (settings.dndRestoreAfterSession) {
                    focusDnd.deactivate()
                }
                if (state.phase == TimerPhase.FOCUS) {
                    val minutes = ceil(state.plannedSeconds / 60.0).toInt().coerceAtLeast(1)
                    val points = pawPointsFor(minutes)
                    val endedAt = System.currentTimeMillis()
                    val startedAt = state.sessionStartMillis.takeIf { it > 0L }
                        ?: (endedAt - state.plannedSeconds * 1000L)
                    sessionRepository.record(
                        FocusSession(
                            activity = state.activity,
                            startedAt = startedAt,
                            endedAt = endedAt,
                            minutes = minutes,
                            points = points,
                            completed = true,
                            taskId = state.taskId,
                            taskTitle = state.taskTitle,
                        ),
                    )
                    rewardRepository.awardPoints(points)
                    TimerAlerts.complete(
                        context = context,
                        title = context.getString(com.timer.ashora.R.string.focus_finished_title),
                        text = "You did it! Asher is proud of you. +$points paw points",
                        sound = CompletionSound.fromKey(settings.completionSound),
                        volumePercent = settings.soundVolume,
                        soundsEnabled = settings.soundEnabled,
                        vibrate = settings.hapticsEnabled,
                        repeatUntilDismissed = settings.repeatSoundUntilDismissed,
                        notificationsEnabled = settings.notificationsEnabled,
                    )
                    _events.emit(TimerEvent.FocusCompleted(state.activity, minutes, points))

                    val cycle = state.completedFocusInCycle + 1
                    val longBreak = cycle % settings.sessionsBeforeLongBreak.coerceAtLeast(1) == 0
                    val breakMinutes = if (longBreak) {
                        settings.longBreakMinutes
                    } else {
                        settings.shortBreakMinutes
                    }
                    val breakSeconds = breakMinutes * 60
                    _state.update {
                        it.copy(
                            phase = TimerPhase.BREAK,
                            plannedSeconds = breakSeconds,
                            totalSeconds = breakSeconds,
                            remainingSeconds = breakSeconds,
                            completedFocusInCycle = cycle,
                            readyForNextPhase = true,
                            sessionStartMillis = 0L,
                        )
                    }
                    _events.emit(TimerEvent.BreakStarted(breakMinutes, longBreak))
                    if (settings.autoStartBreaks) {
                        beginRunning()
                    }
                } else {
                    TimerAlerts.complete(
                        context = context,
                        title = context.getString(com.timer.ashora.R.string.break_finished_title),
                        text = "Break time is over. Ready for another session?",
                        sound = CompletionSound.fromKey(settings.breakSound),
                        volumePercent = settings.soundVolume,
                        soundsEnabled = settings.soundEnabled,
                        vibrate = settings.hapticsEnabled,
                        repeatUntilDismissed = settings.repeatSoundUntilDismissed,
                        notificationsEnabled = settings.notificationsEnabled,
                    )
                    val nextSeconds = state.focusSeconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
                    _state.update {
                        it.copy(
                            phase = TimerPhase.FOCUS,
                            plannedSeconds = nextSeconds,
                            totalSeconds = nextSeconds,
                            remainingSeconds = nextSeconds,
                            readyForNextPhase = true,
                            sessionStartMillis = 0L,
                        )
                    }
                    _events.emit(TimerEvent.BreakCompleted)
                    if (settings.autoStartFocus) {
                        _state.update { it.copy(sessionStartMillis = System.currentTimeMillis()) }
                        beginRunning()
                    }
                }
                persist()
            } finally {
                finishing = false
            }
        }
    }

    /** Turns Ashora's Do Not Disturb rule on or off to match the running phase. */
    private fun syncDnd() {
        scope.launch {
            val timer = _state.value
            val wanted = timer.isRunning && timer.phase == TimerPhase.FOCUS &&
                settingsRepository.current().dndAppliesTo(timer.activity)
            if (wanted) focusDnd.activate() else focusDnd.deactivate()
        }
    }

    /** Puts notifications back after a session unless the user turned that off. */
    private fun restoreDndAfterSession() {
        scope.launch {
            if (settingsRepository.current().dndRestoreAfterSession) {
                focusDnd.deactivate()
            } else {
                focusDnd.refresh()
            }
        }
    }

    /** Re-aligns Do Not Disturb with a session that survived an app restart. */
    private fun reconcileDnd() {
        scope.launch {
            val settings = settingsRepository.current()
            val timer = _state.value
            when {
                timer.isRunning && timer.phase == TimerPhase.FOCUS &&
                    settings.dndAppliesTo(timer.activity) -> focusDnd.activate()
                settings.dndRestoreAfterSession -> focusDnd.deactivate()
                else -> focusDnd.refresh()
            }
        }
    }

    private fun refreshNotification() {
        TimerService.refresh(context)
    }

    private fun persist() {
        val state = _state.value
        prefs.edit()
            .putString(KEY_ACTIVITY, state.activity.key)
            .putString(KEY_PHASE, state.phase.name)
            .putInt(KEY_PLANNED, state.plannedSeconds)
            .putInt(KEY_FOCUS, state.focusSeconds)
            .putInt(KEY_TOTAL, state.totalSeconds)
            .putInt(KEY_REMAINING, state.remainingSeconds)
            .putBoolean(KEY_RUNNING, state.isRunning)
            .putLong(KEY_SESSION_START, state.sessionStartMillis)
            .putLong(KEY_TASK_ID, state.taskId ?: -1L)
            .putString(KEY_TASK_TITLE, state.taskTitle)
            .putInt(KEY_CYCLE, state.completedFocusInCycle)
            .putLong(KEY_SAVED_ELAPSED, SystemClock.elapsedRealtime())
            .apply()
    }

    private fun restore() {
        val running = prefs.getBoolean(KEY_RUNNING, false)
        val activity = AsherActivity.fromKey(prefs.getString(KEY_ACTIVITY, null))
        val phase = runCatching {
            TimerPhase.valueOf(prefs.getString(KEY_PHASE, TimerPhase.FOCUS.name) ?: TimerPhase.FOCUS.name)
        }.getOrDefault(TimerPhase.FOCUS)
        // Older builds stored whole minutes; fall back to that when no seconds are saved.
        val planned = prefs.getInt(KEY_PLANNED, 25 * 60).coerceIn(MIN_SECONDS, MAX_SECONDS)
        val focusSeconds = prefs.getInt(KEY_FOCUS, planned).coerceIn(MIN_SECONDS, MAX_SECONDS)
        val total = prefs.getInt(KEY_TOTAL, planned).coerceAtLeast(1)
        val storedRemaining = prefs.getInt(KEY_REMAINING, total)
        val sessionStart = prefs.getLong(KEY_SESSION_START, 0L)
        val taskId = prefs.getLong(KEY_TASK_ID, -1L).takeIf { it >= 0L }
        val taskTitle = prefs.getString(KEY_TASK_TITLE, "").orEmpty()
        val cycle = prefs.getInt(KEY_CYCLE, 0)
        val savedAt = prefs.getLong(KEY_SAVED_ELAPSED, SystemClock.elapsedRealtime())

        if (!running) {
            _state.value = TimerState(
                activity = activity,
                phase = phase,
                plannedSeconds = planned,
                focusSeconds = focusSeconds,
                totalSeconds = total,
                remainingSeconds = storedRemaining,
                isRunning = false,
                completedFocusInCycle = cycle,
                taskId = taskId,
                taskTitle = taskTitle,
                readyForNextPhase = false,
                sessionStartMillis = 0L,
            )
            return
        }

        val awaySeconds = ((SystemClock.elapsedRealtime() - savedAt) / 1000).toInt().coerceAtLeast(0)
        val remaining = storedRemaining - awaySeconds
        if (remaining <= 0) {
            // The session finished while the app was not running: record it as a full session.
            _state.value = TimerState(
                activity = activity,
                phase = phase,
                plannedSeconds = planned,
                focusSeconds = focusSeconds,
                totalSeconds = total,
                remainingSeconds = 0,
                isRunning = false,
                completedFocusInCycle = cycle,
                taskId = taskId,
                taskTitle = taskTitle,
                readyForNextPhase = true,
            )
            scope.launch {
                if (phase == TimerPhase.FOCUS) {
                    val minutes = ceil(planned / 60.0).toInt().coerceAtLeast(1)
                    val endedAt = System.currentTimeMillis()
                    val startedAt = sessionStart.takeIf { it > 0L } ?: (endedAt - planned * 1000L)
                    val points = pawPointsFor(minutes)
                    sessionRepository.record(
                        FocusSession(
                            activity = activity,
                            startedAt = startedAt,
                            endedAt = endedAt,
                            minutes = minutes,
                            points = points,
                            completed = true,
                            taskId = taskId,
                            taskTitle = taskTitle,
                        ),
                    )
                    rewardRepository.awardPoints(points)
                    val settings = settingsRepository.current()
                    TimerAlerts.complete(
                        context = context,
                        title = context.getString(com.timer.ashora.R.string.focus_finished_title),
                        text = "You did it! Asher is proud of you. +$points paw points",
                        sound = CompletionSound.fromKey(settings.completionSound),
                        volumePercent = settings.soundVolume,
                        soundsEnabled = settings.soundEnabled,
                        vibrate = settings.hapticsEnabled,
                        repeatUntilDismissed = settings.repeatSoundUntilDismissed,
                        notificationsEnabled = settings.notificationsEnabled,
                    )
                    _events.emit(TimerEvent.FocusCompleted(activity, minutes, points))
                }
                _state.update { it.copy(remainingSeconds = it.totalSeconds) }
            }
            persist()
            return
        }

        _state.value = TimerState(
            activity = activity,
            phase = phase,
            plannedSeconds = planned,
            focusSeconds = focusSeconds,
            totalSeconds = total,
            remainingSeconds = remaining,
            isRunning = true,
            completedFocusInCycle = cycle,
            taskId = taskId,
            taskTitle = taskTitle,
            readyForNextPhase = false,
            sessionStartMillis = sessionStart.takeIf { it > 0L }
                ?: (System.currentTimeMillis() - (total - remaining) * 1000L),
        )
        endAtElapsed = SystemClock.elapsedRealtime() + remaining * 1000L
        startTicker()
        TimerService.ensureRunning(context)
        persist()
    }

    fun notificationText(): String {
        val state = _state.value
        return "${state.activity.label} \u00B7 ${formatClock(state.remainingSeconds)}"
    }

    // endregion

    companion object {
        const val MIN_SECONDS = 5
        const val MAX_SECONDS = 12 * 3600 + 59 * 60 + 59

        private const val KEY_ACTIVITY = "activity"
        private const val KEY_PHASE = "phase"
        private const val KEY_FOCUS = "focus_seconds"
        private const val KEY_PLANNED = "planned_seconds"
        private const val KEY_TOTAL = "total"
        private const val KEY_REMAINING = "remaining"
        private const val KEY_RUNNING = "running"
        private const val KEY_SESSION_START = "session_start"
        private const val KEY_TASK_ID = "task_id"
        private const val KEY_TASK_TITLE = "task_title"
        private const val KEY_CYCLE = "cycle"
        private const val KEY_SAVED_ELAPSED = "saved_elapsed"
    }
}
