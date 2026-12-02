package com.timer.ashora.data.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class DayFocus(
    val date: LocalDate,
    val minutes: Int,
    val sessions: Int,
)

data class ActivityShare(
    val activity: AsherActivity,
    val minutes: Int,
    val sessions: Int,
) {
    fun fraction(total: Int): Float = if (total <= 0) 0f else minutes.toFloat() / total
}

data class ProgressStats(
    val totalMinutes: Int = 0,
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val sessionCount: Int = 0,
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val streakDays: Int = 0,
    val bestDayMinutes: Int = 0,
    val activities: List<ActivityShare> = emptyList(),
    val week: List<DayFocus> = emptyList(),
    val recentSessions: List<FocusSession> = emptyList(),
) {
    fun todayProgress(goal: Int): Float =
        if (goal <= 0) 0f else (todayMinutes.toFloat() / goal).coerceIn(0f, 1f)
}

object StatsCalculator {

    fun compute(
        sessions: List<FocusSession>,
        tasks: List<Task>,
        today: LocalDate = LocalDate.now(),
    ): ProgressStats {
        val completed = sessions.filter { it.completed && it.minutes > 0 }
        val byDay = completed.groupBy { sessionDate(it) }
        val week = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val daySessions = byDay[date].orEmpty()
            DayFocus(
                date = date,
                minutes = daySessions.sumOf { it.minutes },
                sessions = daySessions.size,
            )
        }
        val activityTotals = completed
            .groupBy { it.activity }
            .map { (activity, list) ->
                ActivityShare(
                    activity = activity,
                    minutes = list.sumOf { it.minutes },
                    sessions = list.size,
                )
            }
            .sortedByDescending { it.minutes }

        return ProgressStats(
            totalMinutes = completed.sumOf { it.minutes },
            todayMinutes = byDay[today].orEmpty().sumOf { it.minutes },
            weekMinutes = week.sumOf { it.minutes },
            sessionCount = completed.size,
            completedTasks = tasks.count { it.isCompleted },
            pendingTasks = tasks.count { !it.isCompleted },
            streakDays = streak(byDay, today),
            bestDayMinutes = byDay.values.maxOfOrNull { list -> list.sumOf { it.minutes } } ?: 0,
            activities = activityTotals,
            week = week,
            recentSessions = completed.sortedByDescending { it.startedAt }.take(25),
        )
    }

    fun streak(byDay: Map<LocalDate, List<FocusSession>>, today: LocalDate): Int {
        val activeDays = byDay.filterValues { list -> list.sumOf { it.minutes } > 0 }.keys
        if (activeDays.isEmpty()) return 0
        var cursor = if (activeDays.contains(today)) today else today.minusDays(1)
        var count = 0
        while (activeDays.contains(cursor)) {
            count += 1
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun sessionDate(session: FocusSession): LocalDate =
        Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()

    fun minutesBetweenDays(from: LocalDate, to: LocalDate): Long =
        ChronoUnit.DAYS.between(from, to)
}
