package com.timer.ashora.data.repository

import com.timer.ashora.data.local.FocusSessionDao
import com.timer.ashora.data.local.TaskDao
import com.timer.ashora.data.local.toDomain
import com.timer.ashora.data.local.toEntity
import com.timer.ashora.data.model.Achievement
import com.timer.ashora.data.model.AshoraAchievements
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.ShopItem
import com.timer.ashora.data.model.Task
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TaskRepository(private val dao: TaskDao) {

    val tasks: Flow<List<Task>> = dao.observeTasks().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun get(id: Long): Task? = dao.getById(id)?.toDomain()

    suspend fun save(task: Task): Long {
        return if (task.id == 0L) {
            dao.insert(task.toEntity())
        } else {
            dao.update(task.toEntity())
            task.id
        }
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun setCompleted(task: Task, completed: Boolean) {
        dao.setCompleted(
            id = task.id,
            completed = completed,
            completedAt = if (completed) System.currentTimeMillis() else null,
        )
    }
}

class SessionRepository(private val dao: FocusSessionDao) {

    val sessions: Flow<List<FocusSession>> = dao.observeSessions().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun record(session: FocusSession): Long = dao.insert(session.toEntity())

    suspend fun delete(id: Long) = dao.deleteById(id)
}

class RewardRepository(private val settingsRepository: SettingsRepository) {

    val settings: Flow<AppSettings> = settingsRepository.settings

    suspend fun awardPoints(points: Int) = settingsRepository.addPoints(points.toLong())

    suspend fun purchase(item: ShopItem): Boolean =
        settingsRepository.purchase(item.id, item.cost)

    suspend fun equipAccessory(id: String?) = settingsRepository.equipAccessory(id)

    suspend fun equipToy(id: String?) = settingsRepository.equipToy(id)

    suspend fun setRoomTheme(id: String) = settingsRepository.setRoomTheme(id)

    suspend fun pet(): Int = settingsRepository.registerPetting()

    suspend fun feed() = settingsRepository.registerFeeding()

    suspend fun achievements(): List<Achievement> {
        val settings = settingsRepository.current()
        return AshoraAchievements.filter { settings.unlockedAchievements.contains(it.id) }
    }

    suspend fun unlockEligible(
        sessions: List<FocusSession>,
        tasks: List<Task>,
        streakDays: Int,
    ): List<Achievement> {
        val settings = settingsRepository.current()
        val unlocked = AchievementRules.eligible(
            sessions = sessions,
            tasks = tasks,
            streakDays = streakDays,
            lifetimePoints = settings.lifetimePoints,
        )
        val fresh = unlocked.filterNot { settings.unlockedAchievements.contains(it) }
        if (fresh.isNotEmpty()) {
            settingsRepository.unlockAchievements(fresh.toSet())
        }
        return fresh.mapNotNull { id -> AshoraAchievements.firstOrNull { it.id == id } }
    }
}

object AchievementRules {

    fun eligible(
        sessions: List<FocusSession>,
        tasks: List<Task>,
        streakDays: Int,
        lifetimePoints: Long,
    ): Set<String> {
        val completed = sessions.filter { it.completed }
        val totalMinutes = completed.sumOf { it.minutes }
        val doneTasks = tasks.count { it.isCompleted }
        val earlyBird = completed.any {
            Instant.ofEpochMilli(it.startedAt).atZone(ZoneId.systemDefault())
                .toLocalTime().isBefore(LocalTime.of(8, 0))
        }
        val nightOwl = completed.any {
            val time = Instant.ofEpochMilli(it.startedAt).atZone(ZoneId.systemDefault()).toLocalTime()
            time.isAfter(LocalTime.of(22, 0)) || time.isBefore(LocalTime.of(4, 0))
        }
        val ids = mutableSetOf<String>()
        if (completed.isNotEmpty()) ids += "first_session"
        if (completed.size >= 10) ids += "sessions_10"
        if (completed.size >= 50) ids += "sessions_50"
        if (totalMinutes >= 60) ids += "hour_1"
        if (totalMinutes >= 600) ids += "hours_10"
        if (doneTasks >= 5) ids += "tasks_5"
        if (doneTasks >= 25) ids += "tasks_25"
        if (streakDays >= 3) ids += "streak_3"
        if (streakDays >= 7) ids += "streak_7"
        if (lifetimePoints >= 250) ids += "points_250"
        if (earlyBird) ids += "early_bird"
        if (nightOwl) ids += "night_owl"
        return ids
    }
}

fun LocalDate.toEpochMillis(): Long =
    this.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
