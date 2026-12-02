package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.prefs.AppSettings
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
) {
    val isBreak: Boolean get() = timer.phase == TimerPhase.BREAK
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
    ) { timer, settings, sessions ->
        val today = LocalDate.now()
        val todaySessions = sessions.filter {
            it.completed && StatsCalculator.sessionDate(it) == today
        }
        TimerUiState(
            timer = timer,
            settings = settings,
            todayMinutes = todaySessions.sumOf { it.minutes },
            todaySessions = todaySessions.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimerUiState(),
    )

    val events: SharedFlow<TimerEvent> = container.timer.events

    fun selectActivity(activity: AsherActivity) = container.timer.selectActivity(activity)

    fun selectDuration(minutes: Int) = container.timer.selectDuration(minutes)

    fun toggle() = container.timer.toggle()

    fun start() {
        val state = container.timer.state.value
        container.timer.start(state.activity, state.plannedMinutes)
    }

    fun reset() = container.timer.reset()

    fun endSession() = container.timer.endSession()

    fun skipBreak() = container.timer.skipPhase()

    fun syncDefaultDuration(minutes: Int) {
        val state = container.timer.state.value
        if (!state.hasStarted && !state.isRunning && state.phase == TimerPhase.FOCUS) {
            container.timer.selectDuration(minutes)
        }
    }
}
