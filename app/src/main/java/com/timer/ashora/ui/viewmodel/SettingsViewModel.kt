package com.timer.ashora.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.ThemeMode
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.notifications.FocusDndStatus
import com.timer.ashora.timer.TimerPhase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    /** Whether Android lets Ashora switch its own Do Not Disturb rule on. */
    val dnd: StateFlow<FocusDndStatus> = container.focusDnd.status

    fun refreshDnd() = container.focusDnd.refresh()

    fun dndAccessIntent(): Intent = container.focusDnd.accessIntent()

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsRepository.update(transform) }
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun setFocusMinutes(minutes: Int) {
        val safe = minutes.coerceIn(5, 120)
        update { it.copy(focusMinutes = safe) }
        // Keep an idle timer in step with the default length chosen here.
        val timer = container.timer.state.value
        if (!timer.hasStarted && !timer.isRunning && timer.phase == TimerPhase.FOCUS) {
            container.timer.selectDuration(safe * 60)
        }
    }

    fun setAccentColor(argb: Int) = update { it.copy(accentColor = argb) }

    fun setShortBreakMinutes(minutes: Int) =
        update { it.copy(shortBreakMinutes = minutes.coerceIn(1, 30)) }

    fun setLongBreakMinutes(minutes: Int) =
        update { it.copy(longBreakMinutes = minutes.coerceIn(5, 60)) }

    fun setSessionsBeforeLongBreak(count: Int) =
        update { it.copy(sessionsBeforeLongBreak = count.coerceIn(2, 8)) }

    fun setAutoStartBreaks(enabled: Boolean) = update { it.copy(autoStartBreaks = enabled) }

    fun setAutoStartFocus(enabled: Boolean) = update { it.copy(autoStartFocus = enabled) }

    fun setNotifications(enabled: Boolean) = update { it.copy(notificationsEnabled = enabled) }

    fun setSound(enabled: Boolean) = update { it.copy(soundEnabled = enabled) }

    fun setHaptics(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }

    fun setSoundVolume(percent: Int) =
        update { it.copy(soundVolume = percent.coerceIn(0, 100)) }

    fun setCompletionSound(key: String) = update { it.copy(completionSound = key) }

    fun setBreakSound(key: String) = update { it.copy(breakSound = key) }

    fun setRepeatSound(enabled: Boolean) =
        update { it.copy(repeatSoundUntilDismissed = enabled) }

    fun setDndEnabled(enabled: Boolean) {
        update { it.copy(dndEnabled = enabled) }
        viewModelScope.launch {
            if (enabled) container.focusDnd.refresh() else container.focusDnd.deactivate()
        }
    }

    fun setDndOnlySelected(enabled: Boolean) =
        update { it.copy(dndOnlySelectedActivities = enabled) }

    fun setDndActivity(activity: AsherActivity) = update {
        val chosen = it.dndActivities
        it.copy(
            dndActivities = if (activity.key in chosen) {
                chosen - activity.key
            } else {
                chosen + activity.key
            },
        )
    }

    fun setDndRestore(enabled: Boolean) =
        update { it.copy(dndRestoreAfterSession = enabled) }

    fun setDailyGoal(minutes: Int) = update { it.copy(dailyGoalMinutes = minutes.coerceIn(15, 480)) }

    fun setUserName(name: String) = update { it.copy(userName = name.take(24)) }
}
