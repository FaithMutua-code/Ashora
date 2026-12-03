package com.timer.ashora

import android.content.Context
import com.timer.ashora.data.local.AshoraDatabase
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.prefs.SettingsRepository
import com.timer.ashora.data.repository.RewardRepository
import com.timer.ashora.data.repository.SessionRepository
import com.timer.ashora.data.repository.TaskRepository
import com.timer.ashora.notifications.FocusDnd
import com.timer.ashora.timer.FocusTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Simple manual dependency container. Everything is offline-first: Room for tasks
 * and sessions, DataStore for settings, rewards and room customisation.
 */
class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: AshoraDatabase by lazy { AshoraDatabase.create(appContext) }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val taskRepository: TaskRepository by lazy { TaskRepository(database.taskDao()) }
    val sessionRepository: SessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val rewardRepository: RewardRepository by lazy { RewardRepository(settingsRepository) }
    val focusDnd: FocusDnd by lazy { FocusDnd(appContext) }

    val timer: FocusTimer by lazy {
        FocusTimer(
            context = appContext,
            settingsRepository = settingsRepository,
            sessionRepository = sessionRepository,
            rewardRepository = rewardRepository,
            focusDnd = focusDnd,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        )
    }

    init {
        // Unlock achievements quietly whenever progress changes.
        backgroundScope.launch {
            combine(taskRepository.tasks, sessionRepository.sessions) { tasks, sessions ->
                tasks to sessions
            }.collect { (tasks, sessions) ->
                val stats = StatsCalculator.compute(sessions, tasks)
                rewardRepository.unlockEligible(sessions, tasks, stats.streakDays)
            }
        }
    }
}
