package com.timer.ashora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.FocusSession
import com.timer.ashora.data.model.formatMinutes
import com.timer.ashora.ui.components.ActivityBreakdown
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.components.EmptyState
import com.timer.ashora.ui.components.GoalRing
import com.timer.ashora.ui.components.PawPointsChip
import com.timer.ashora.ui.components.SectionHeader
import com.timer.ashora.ui.components.StatTile
import com.timer.ashora.ui.components.WeeklyFocusChart
import com.timer.ashora.ui.viewmodel.AchievementState
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.ProgressViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProgressScreen(container: AppContainer) {
    val viewModel: ProgressViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = state.stats

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        AshoraTopBar(
            title = "Progress",
            subtitle = "Small steps, gently kept",
            actions = { PawPointsChip(points = state.settings.pawPoints) },
        )

        Column(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AshoraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoalRing(
                        progress = stats.todayProgress(state.settings.dailyGoalMinutes),
                        title = formatMinutes(stats.todayMinutes),
                        subtitle = "of ${state.settings.dailyGoalMinutes}m today",
                        modifier = Modifier.size(170.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (stats.todayMinutes >= state.settings.dailyGoalMinutes) {
                                "Daily goal complete"
                            } else {
                                "Today's progress"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when {
                                stats.streakDays >= 7 -> "${stats.streakDays} cozy days in a row. Asher is so proud."
                                stats.streakDays > 0 -> "${stats.streakDays} day streak \u2014 no pressure, just company."
                                else -> "Every session counts, even a tiny one."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Best day: ${formatMinutes(stats.bestDayMinutes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Total focus",
                    value = formatMinutes(stats.totalMinutes),
                    emoji = "\u23F3",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "This week",
                    value = formatMinutes(stats.weekMinutes),
                    emoji = "\uD83D\uDCC5",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Sessions",
                    value = stats.sessionCount.toString(),
                    emoji = "\uD83C\uDFAF",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Streak",
                    value = "${stats.streakDays}d",
                    emoji = "\uD83C\uDF31",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Tasks done",
                    value = stats.completedTasks.toString(),
                    emoji = "\u2705",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Pending",
                    value = stats.pendingTasks.toString(),
                    emoji = "\uD83D\uDCDD",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Dashed line marks your ${state.settings.dailyGoalMinutes}m daily goal.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                WeeklyFocusChart(
                    week = stats.week,
                    goalMinutes = state.settings.dailyGoalMinutes,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                Text(
                    text = "Activity breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                ActivityBreakdown(activities = stats.activities)
            }

            SectionHeader(title = "Achievements")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.achievements.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { achievement ->
                            AchievementCard(
                                state = achievement,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            SectionHeader(title = "Session history")
            AshoraCard(Modifier.fillMaxWidth()) {
                if (stats.recentSessions.isEmpty()) {
                    EmptyState(
                        title = "No sessions yet",
                        message = "Your history will appear here after your first focus session with Asher.",
                        emoji = "\uD83D\uDD6F\uFE0F",
                    )
                } else {
                    stats.recentSessions.take(10).forEachIndexed { index, session ->
                        SessionRow(session = session)
                        if (index < minOf(9, stats.recentSessions.size - 1)) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(session: FocusSession) {
    val time = Instant.ofEpochMilli(session.startedAt)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM \u00B7 h:mm a"))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = session.activity.emoji, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = session.activity.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatMinutes(session.minutes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (session.completed) "+${session.points} \uD83D\uDC3E" else "partial",
                style = MaterialTheme.typography.labelSmall,
                color = if (session.completed) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun AchievementCard(state: AchievementState, modifier: Modifier = Modifier) {
    AshoraCard(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
    ) {
        Text(
            text = if (state.isUnlocked) state.achievement.emoji else "\uD83D\uDD12",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = state.achievement.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (state.isUnlocked) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = state.achievement.description,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
    }
}
