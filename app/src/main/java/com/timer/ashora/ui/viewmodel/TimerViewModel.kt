package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.notifications.FocusDndStatus
import com.timer.ashora.timer.TimerEvent
import com.timer.ashora.timer.TimerPhase
import com.timer.ashora.timer.TimerState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class TimerUiState(
    val timer: TimerState = TimerState(),
    val settings: AppSettings = AppSettings(),
    val todayMinutes: Int = 0,
    val todaySessions: Int = 0,
    val dnd: FocusDndStatus = FocusDndStatus(),
) {
    val isBreak: Boolean get() = timer.phase == TimerPhase.BREAK

    /** A focus session is running or paused, so in-app focus mode is on. */
    val inFocus: Boolean
        get() = timer.phase == TimerPhase.FOCUS && (timer.isRunning || timer.hasStarted)
    val primaryLabel: String
        get() = when {
            timer.isRunning -> "Pause"
            timer.hasStarted -> "Resume"
            else -> "Start focus"
        }
}

class TimerViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<TimerUiState> = combine(
        container.timer.state,
        container.settingsRepository.settings,
        container.sessionRepository.sessions,
        container.focusDnd.status,
    ) { timer, settings, sessions, dnd ->
        val today = LocalDate.now()
        val todaySessions = sessions.filter {
            it.completed && StatsCalculator.sessionDate(it) == today
        }
        TimerUiState(
            timer = timer,
            settings = settings,
            todayMinutes = todaySessions.sumOf { it.minutes },
            todaySessions = todaySessions.size,
            dnd = dnd,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimerUiState(),
    )

    val events: SharedFlow<TimerEvent> = container.timer.events

    fun selectActivity(activity: AsherActivity) = container.timer.selectActivity(activity)

    fun selectDuration(seconds: Int) = container.timer.selectDuration(seconds)

    fun toggle() = container.timer.toggle()

    fun start() {
        val state = container.timer.state.value
        container.timer.start(state.activity, state.plannedSeconds)
    }

    fun reset() = container.timer.reset()

    fun endSession() = container.timer.endSession()

    fun skipBreak() = container.timer.skipPhase()


}
