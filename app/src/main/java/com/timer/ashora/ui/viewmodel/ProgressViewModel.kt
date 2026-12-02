package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.Achievement
import com.timer.ashora.data.model.AshoraAchievements
import com.timer.ashora.data.model.ProgressStats
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.prefs.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AchievementState(
    val achievement: Achievement,
    val isUnlocked: Boolean,
)

data class ProgressUiState(
    val stats: ProgressStats = ProgressStats(),
    val settings: AppSettings = AppSettings(),
    val achievements: List<AchievementState> = emptyList(),
) {
    val unlockedAchievements: List<AchievementState> get() = achievements.filter { it.isUnlocked }
}

class ProgressViewModel(container: AppContainer) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        container.sessionRepository.sessions,
        container.taskRepository.tasks,
        container.settingsRepository.settings,
    ) { sessions, tasks, settings ->
        val stats = StatsCalculator.compute(sessions, tasks)
        val unlocked = settings.unlockedAchievements
        ProgressUiState(
            stats = stats,
            settings = settings,
            achievements = AshoraAchievements.map { achievement ->
                AchievementState(achievement, unlocked.contains(achievement.id))
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(
            achievements = AshoraAchievements.map { AchievementState(it, false) },
        ),
    )
}
