package com.timer.ashora.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.Priority
import com.timer.ashora.data.model.Task
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val activity: String = AsherActivity.PERSONAL.key,
    val customCategory: String = "",
    val dueDate: String? = null,
    val dueTime: String? = null,
    val estimatedMinutes: Int = 25,
    val priority: String = Priority.MEDIUM.key,
    val reminderAt: Long? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activity: String = AsherActivity.STUDY.key,
    val startedAt: Long = 0L,
    val endedAt: Long = 0L,
    val minutes: Int = 0,
    val points: Int = 0,
    val completed: Boolean = true,
    val taskId: Long? = null,
    val taskTitle: String = "",
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    activity = AsherActivity.fromKey(activity),
    customCategory = customCategory,
    dueDate = dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    dueTime = dueTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
    estimatedMinutes = estimatedMinutes,
    priority = Priority.fromKey(priority),
    reminderAt = reminderAt,
    isCompleted = isCompleted,
    completedAt = completedAt,
    createdAt = createdAt,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title.trim(),
    description = description.trim(),
    activity = activity.key,
    customCategory = customCategory.trim(),
    dueDate = dueDate?.toString(),
    dueTime = dueTime?.toString(),
    estimatedMinutes = estimatedMinutes,
    priority = priority.key,
    reminderAt = reminderAt,
    isCompleted = isCompleted,
    completedAt = completedAt,
    createdAt = createdAt,
)

fun FocusSessionEntity.toDomain(): FocusSession = FocusSession(
    id = id,
    activity = AsherActivity.fromKey(activity),
    startedAt = startedAt,
    endedAt = endedAt,
    minutes = minutes,
    points = points,
    completed = completed,
    taskId = taskId,
    taskTitle = taskTitle,
)

fun FocusSession.toEntity(): FocusSessionEntity = FocusSessionEntity(
    id = id,
    activity = activity.key,
    startedAt = startedAt,
    endedAt = endedAt,
    minutes = minutes,
    points = points,
    completed = completed,
    taskId = taskId,
    taskTitle = taskTitle,
)
