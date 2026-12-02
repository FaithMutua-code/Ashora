package com.timer.ashora.timer

import android.content.Context
import android.os.SystemClock
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.formatClock
import com.timer.ashora.data.model.pawPointsFor
import com.timer.ashora.data.prefs.SettingsRepository
import com.timer.ashora.data.repository.RewardRepository
import com.timer.ashora.data.repository.SessionRepository
import com.timer.ashora.notifications.Feedback
import com.timer.ashora.notifications.Notifications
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
    val plannedMinutes: Int = 25,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedFocusInCycle: Int = 0,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val sessionStartMillis: Long = 0L,
    val readyForNextPhase: Boolean = false,
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else {
            ((totalSeconds - remainingSeconds).toFloat() / totalSeconds).coerceIn(0f, 1f)
        }

    val elapsedMinutes: Int
        get() = if (plannedMinutes <= 0) 0 else {
            val whole = plannedMinutes
            (whole - remainingSeconds / 60).coerceAtLeast(0)
        }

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
    }

    // region public controls

    fun selectActivity(activity: AsherActivity) {
        if (_state.value.isRunning) return
        _state.update { it.copy(activity = activity) }
        persist()
    }

    fun selectDuration(minutes: Int) {
        val safe = minutes.coerceIn(1, 180)
        val current = _state.value
        if (current.isRunning) return
        _state.update {
            it.copy(
                plannedMinutes = safe,
                totalSeconds = safe * 60,
                remainingSeconds = safe * 60,
                phase = TimerPhase.FOCUS,
                readyForNextPhase = false,
            )
        }
        persist()
    }

    fun start(
        activity: AsherActivity = _state.value.activity,
        minutes: Int = _state.value.plannedMinutes,
        taskId: Long? = _state.value.taskId,
        taskTitle: String = _state.value.taskTitle,
    ) {
        val safe = minutes.coerceIn(1, 180)
        _state.update {
            it.copy(
                activity = activity,
                phase = TimerPhase.FOCUS,
                plannedMinutes = safe,
                totalSeconds = safe * 60,
                remainingSeconds = safe * 60,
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
        val state = _state.value
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        TimerService.stop(context)
        _state.update {
            it.copy(
                isRunning = false,
                phase = TimerPhase.FOCUS,
                totalSeconds = it.plannedMinutes * 60,
                remainingSeconds = it.plannedMinutes * 60,
                readyForNextPhase = false,
                sessionStartMillis = 0L,
            )
        }
        persist()
        refreshNotification()
    }

    /** Ends the session early, keeping an honest partial record. */
    fun endSession() {
        val state = _state.value
        val elapsed = elapsedSeconds()
        ticker?.cancel()
        ticker = null
        endAtElapsed = 0L
        TimerService.stop(context)

        val minutes = (elapsed / 60).coerceAtLeast(0)
        if (state.phase == TimerPhase.FOCUS && minutes >= 1 && state.sessionStartMillis > 0L) {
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
                totalSeconds = it.plannedMinutes * 60,
                remainingSeconds = it.plannedMinutes * 60,
                readyForNextPhase = false,
                sessionStartMillis = 0L,
            )
        }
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
            val current = settings.current()
            _state.update {
                it.copy(
                    phase = TimerPhase.FOCUS,
                    plannedMinutes = current.focusMinutes,
                    totalSeconds = current.focusMinutes * 60,
                    remainingSeconds = current.focusMinutes * 60,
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

    private fun elapsedSeconds(): Int {
        val state = _state.value
        val total = state.totalSeconds
        val remaining = if (state.isRunning) remainingSecondsNow() else state.remainingSeconds
        return (total - remaining).coerceAtLeast(0)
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
                if (state.phase == TimerPhase.FOCUS) {
                    val minutes = state.plannedMinutes
                    val points = pawPointsFor(minutes)
                    val endedAt = System.currentTimeMillis()
                    val startedAt = state.sessionStartMillis.takeIf { it > 0L }
                        ?: (endedAt - minutes * 60_000L)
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
                    Feedback.focusComplete(
                        context,
                        haptics = settings.hapticsEnabled,
                        sound = settings.soundEnabled,
                    )
                    if (settings.notificationsEnabled) {
                        Notifications.showCompletion(
                            context,
                            context.getString(com.timer.ashora.R.string.focus_finished_title),
                            "Asher is proud of you. +$points paw points",
                        )
                    }
                    _events.emit(TimerEvent.FocusCompleted(state.activity, minutes, points))

                    val cycle = state.completedFocusInCycle + 1
                    val longBreak = cycle % settings.sessionsBeforeLongBreak.coerceAtLeast(1) == 0
                    val breakMinutes = if (longBreak) {
                        settings.longBreakMinutes
                    } else {
                        settings.shortBreakMinutes
                    }
                    _state.update {
                        it.copy(
                            phase = TimerPhase.BREAK,
                            plannedMinutes = breakMinutes,
                            totalSeconds = breakMinutes * 60,
                            remainingSeconds = breakMinutes * 60,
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
                    Feedback.focusComplete(
                        context,
                        haptics = settings.hapticsEnabled,
                        sound = settings.soundEnabled,
                    )
                    if (settings.notificationsEnabled) {
                        Notifications.showCompletion(
                            context,
                            context.getString(com.timer.ashora.R.string.break_finished_title),
                            "Ready for another cozy focus round?",
                        )
                    }
                    val nextMinutes = settings.focusMinutes
                    _state.update {
                        it.copy(
                            phase = TimerPhase.FOCUS,
                            plannedMinutes = nextMinutes,
                            totalSeconds = nextMinutes * 60,
                            remainingSeconds = nextMinutes * 60,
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

    private fun refreshNotification() {
        TimerService.refresh(context)
    }

    private fun persist() {
        val state = _state.value
        prefs.edit()
            .putString(KEY_ACTIVITY, state.activity.key)
            .putString(KEY_PHASE, state.phase.name)
            .putInt(KEY_PLANNED, state.plannedMinutes)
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
        val planned = prefs.getInt(KEY_PLANNED, 25)
        val total = prefs.getInt(KEY_TOTAL, planned * 60)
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
                plannedMinutes = planned,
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
                plannedMinutes = planned,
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
                    val endedAt = System.currentTimeMillis()
                    val startedAt = sessionStart.takeIf { it > 0L } ?: (endedAt - planned * 60_000L)
                    val points = pawPointsFor(planned)
                    sessionRepository.record(
                        FocusSession(
                            activity = activity,
                            startedAt = startedAt,
                            endedAt = endedAt,
                            minutes = planned,
                            points = points,
                            completed = true,
                            taskId = taskId,
                            taskTitle = taskTitle,
                        ),
                    )
                    rewardRepository.awardPoints(points)
                    _events.emit(TimerEvent.FocusCompleted(activity, planned, points))
                }
                _state.update { it.copy(remainingSeconds = it.totalSeconds) }
            }
            persist()
            return
        }

        _state.value = TimerState(
            activity = activity,
            phase = phase,
            plannedMinutes = planned,
            totalSeconds = total,
            remainingSeconds = remaining,
            isRunning = true,
            completedFocusInCycle = cycle,
            taskId = taskId,
            taskTitle = taskTitle,
            readyForNextPhase = false,
            sessionStartMillis = sessionStart.takeIf { it > 0L } ?: (System.currentTimeMillis() - (total - remaining) * 1000L),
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

    private companion object {
        const val KEY_ACTIVITY = "activity"
        const val KEY_PHASE = "phase"
        const val KEY_PLANNED = "planned"
        const val KEY_TOTAL = "total"
        const val KEY_REMAINING = "remaining"
        const val KEY_RUNNING = "running"
        const val KEY_SESSION_START = "session_start"
        const val KEY_TASK_ID = "task_id"
        const val KEY_TASK_TITLE = "task_title"
        const val KEY_CYCLE = "cycle"
        const val KEY_SAVED_ELAPSED = "saved_elapsed"
    }
}
