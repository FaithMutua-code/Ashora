package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.Priority
import com.timer.ashora.data.model.Task
import com.timer.ashora.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class TaskFilter(val label: String) {
    PENDING("Pending"),
    ALL("All"),
    COMPLETED("Done"),
}

data class TasksUiState(
    val all: List<Task> = emptyList(),
    val visible: List<Task> = emptyList(),
    val filter: TaskFilter = TaskFilter.PENDING,
    val category: AsherActivity? = null,
    val search: String = "",
    val pendingCount: Int = 0,
    val completedCount: Int = 0,
)

class TasksViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.PENDING)
    private val category = MutableStateFlow<AsherActivity?>(null)
    private val search = MutableStateFlow("")

    val uiState: StateFlow<TasksUiState> = combine(
        container.taskRepository.tasks,
        filter,
        category,
        search,
    ) { tasks, activeFilter, activeCategory, query ->
        val visible = tasks.filter { task ->
            val matchesFilter = when (activeFilter) {
                TaskFilter.PENDING -> !task.isCompleted
                TaskFilter.COMPLETED -> task.isCompleted
                TaskFilter.ALL -> true
            }
            val matchesCategory = activeCategory == null || task.activity == activeCategory
            val matchesQuery = query.isBlank() ||
                task.title.contains(query, ignoreCase = true) ||
                task.description.contains(query, ignoreCase = true) ||
                task.categoryLabel.contains(query, ignoreCase = true)
            matchesFilter && matchesCategory && matchesQuery
        }
        TasksUiState(
            all = tasks,
            visible = visible,
            filter = activeFilter,
            category = activeCategory,
            search = query,
            pendingCount = tasks.count { !it.isCompleted },
            completedCount = tasks.count { it.isCompleted },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun setFilter(value: TaskFilter) {
        filter.value = value
    }

    fun setCategory(value: AsherActivity?) {
        category.value = value
    }

    fun setSearch(value: String) {
        search.value = value
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            container.taskRepository.setCompleted(task, !task.isCompleted)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            ReminderScheduler.cancel(container.appContext, task.id)
            container.taskRepository.delete(task.id)
        }
    }

    fun startTimer(task: Task) {
        container.timer.start(
            activity = task.activity,
            seconds = task.estimatedMinutes.coerceIn(5, 120) * 60,
            taskId = task.id,
            taskTitle = task.title,
        )
    }
}

data class TaskDraft(
    val id: Long = 0L,
    val title: String = "",
    val description: String = "",
    val activity: AsherActivity = AsherActivity.PERSONAL,
    val customCategory: String = "",
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val estimatedMinutes: Int = 25,
    val priority: Priority = Priority.MEDIUM,
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 10,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val loaded: Boolean = false,
) {
    val isEditing: Boolean get() = id != 0L

    fun resolvedReminderAt(): Long? {
        if (!reminderEnabled) return null
        val date = dueDate ?: LocalDate.now()
        val time = dueTime ?: LocalTime.of(9, 0)
        val base = LocalDateTime.of(date, time)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return base - reminderOffsetMinutes * 60_000L
    }

    fun toTask(): Task = Task(
        id = id,
        title = title.trim(),
        description = description.trim(),
        activity = activity,
        customCategory = customCategory.trim(),
        dueDate = dueDate,
        dueTime = dueTime,
        estimatedMinutes = estimatedMinutes,
        priority = priority,
        reminderAt = resolvedReminderAt(),
        isCompleted = isCompleted,
        completedAt = completedAt,
        createdAt = createdAt,
    )
}

class TaskEditorViewModel(
    private val container: AppContainer,
    private val taskId: Long?,
) : ViewModel() {

    private val _draft = MutableStateFlow(TaskDraft(loaded = taskId == null))
    val draft: StateFlow<TaskDraft> = _draft.asStateFlow()

    private val _titleError = MutableStateFlow(false)
    val titleError: StateFlow<Boolean> = _titleError.asStateFlow()

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()

    private val _closing = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closing: SharedFlow<Unit> = _closing.asSharedFlow()

    init {
        if (taskId != null) {
            viewModelScope.launch {
                val task = container.taskRepository.get(taskId)
                if (task != null) {
                    _draft.value = TaskDraft(
                        id = task.id,
                        title = task.title,
                        description = task.description,
                        activity = task.activity,
                        customCategory = task.customCategory,
                        dueDate = task.dueDate,
                        dueTime = task.dueTime,
                        estimatedMinutes = task.estimatedMinutes,
                        priority = task.priority,
                        reminderEnabled = task.reminderAt != null,
                        isCompleted = task.isCompleted,
                        completedAt = task.completedAt,
                        createdAt = task.createdAt,
                        loaded = true,
                    )
                } else {
                    _draft.update { it.copy(loaded = true) }
                }
            }
        }
    }

    fun update(transform: (TaskDraft) -> TaskDraft) {
        _draft.update(transform)
        if (_draft.value.title.isNotBlank()) _titleError.value = false
    }

    fun save() {
        val draft = _draft.value
        if (draft.title.isBlank()) {
            _titleError.value = true
            return
        }
        viewModelScope.launch {
            val savedId = container.taskRepository.save(draft.toTask())
            val reminderAt = draft.resolvedReminderAt()
            if (reminderAt != null) {
                ReminderScheduler.schedule(
                    context = container.appContext,
                    taskId = savedId,
                    title = draft.title.trim(),
                    text = draft.description.ifBlank {
                        "Asher is ready whenever you are."
                    },
                    atMillis = reminderAt,
                )
            } else {
                ReminderScheduler.cancel(container.appContext, savedId)
            }
            _saved.emit(Unit)
        }
    }

    fun delete() {
        val id = _draft.value.id
        if (id == 0L) return
        viewModelScope.launch {
            ReminderScheduler.cancel(container.appContext, id)
            container.taskRepository.delete(id)
            _closing.emit(Unit)
        }
    }
}
