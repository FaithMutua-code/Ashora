package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.ProgressStats
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.model.Task
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.timer.TimerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val tasks: List<Task> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val stats: ProgressStats = ProgressStats(),
    val timer: TimerState = TimerState(),
) {
    val pendingTasks: List<Task> get() = tasks.filter { !it.isCompleted }
    val upNext: List<Task> get() = pendingTasks.take(3)
    val completedToday: Int
        get() {
            val today = LocalDate.now()
            return tasks.count { task ->
                val at = task.completedAt ?: return@count false
                task.isCompleted &&
                    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate() == today
            }
        }
    val pawPoints: Long get() = settings.pawPoints
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        container.settingsRepository.settings,
        container.taskRepository.tasks,
        container.sessionRepository.sessions,
        container.timer.state,
    ) { settings, tasks, sessions, timer ->
        HomeUiState(
            settings = settings,
            tasks = tasks,
            sessions = sessions,
            stats = StatsCalculator.compute(sessions, tasks),
            timer = timer,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            container.taskRepository.setCompleted(task, !task.isCompleted)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            container.taskRepository.delete(task.id)
        }
    }

    fun startFocusOn(task: Task) {
        container.timer.start(
            activity = task.activity,
            seconds = task.estimatedMinutes.coerceIn(5, 120) * 60,
            taskId = task.id,
            taskTitle = task.title,
        )
    }

    fun startQuickFocus() {
        val state = container.timer.state.value
        if (state.hasStarted && !state.isRunning) {
            container.timer.resume()
        } else if (state.hasStarted) {
            container.timer.pause()
        } else {
            container.timer.start()
        }
    }
}
