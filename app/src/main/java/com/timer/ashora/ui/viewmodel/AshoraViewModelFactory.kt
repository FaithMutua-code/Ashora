package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.timer.ashora.AppContainer

class AshoraViewModelFactory(
    private val container: AppContainer,
    private val taskId: Long? = null,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(container) as T

        modelClass.isAssignableFrom(TimerViewModel::class.java) ->
            TimerViewModel(container) as T

        modelClass.isAssignableFrom(TasksViewModel::class.java) ->
            TasksViewModel(container) as T

        modelClass.isAssignableFrom(TaskEditorViewModel::class.java) ->
            TaskEditorViewModel(container, taskId) as T

        modelClass.isAssignableFrom(AsherViewModel::class.java) ->
            AsherViewModel(container) as T

        modelClass.isAssignableFrom(ProgressViewModel::class.java) ->
            ProgressViewModel(container) as T

        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(container) as T

        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}
