package com.timer.ashora.ui.screens

import com.timer.ashora.ui.components.AshoraIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.Task
import com.timer.ashora.data.model.formatMinutes
import com.timer.ashora.ui.asher.AsherScene
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.EmptyState
import com.timer.ashora.ui.components.GoalRing
import com.timer.ashora.ui.components.PawPointsChip
import com.timer.ashora.ui.components.SectionHeader
import com.timer.ashora.ui.components.StatTile
import com.timer.ashora.ui.components.TaskRow
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.HomeViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    container: AppContainer,
    onAddTask: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenAsher: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenProgress: () -> Unit,
    onEditTask: (Long) -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val greeting = greetingFor(state.settings.greetingName)
    val dateLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    val timerActivity = if (state.timer.isRunning || state.timer.hasStarted) {
        state.timer.activity
    } else {
        AsherActivity.REST
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Ashora",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PawPointsChip(points = state.pawPoints)
            }
        }

        item {
            Box {
                AsherScene(
                    activity = timerActivity,
                    roomTheme = com.timer.ashora.data.model.RoomTheme.fromId(state.settings.roomTheme),
                    accessory = state.settings.equippedAccessory,
                    toy = state.settings.equippedToy,
                    mood = if (state.timer.isRunning) AsherMood.HAPPY else AsherMood.RELAXED,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenAsher,
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.timer.isRunning) {
                                state.timer.activity.emoji
                            } else {
                                "\uD83D\uDC3E"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.timer.isRunning) {
                                "Asher is ${state.timer.activity.label.lowercase()} too"
                            } else {
                                "Asher's cozy corner"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        item {
            AshoraCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoalRing(
                        progress = state.stats.todayProgress(state.settings.dailyGoalMinutes),
                        title = formatMinutes(state.stats.todayMinutes),
                        subtitle = "of ${state.settings.dailyGoalMinutes}m goal",
                        modifier = Modifier.size(126.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Today's focus",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = encouragement(
                                minutes = state.stats.todayMinutes,
                                goal = state.settings.dailyGoalMinutes,
                                streak = state.stats.streakDays,
                                name = state.settings.greetingName,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (state.timer.hasStarted) viewModel.startQuickFocus()
                                onOpenTimer()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(AshoraIcons.Timer, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.timer.isRunning) "Back to focus" else "Start focus")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Completed today",
                    value = state.completedToday.toString(),
                    emoji = "\u2705",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Pending",
                    value = state.pendingTasks.size.toString(),
                    emoji = "\uD83D\uDCDD",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Streak",
                    value = "${state.stats.streakDays}d",
                    emoji = "\uD83C\uDF31",
                    caption = "gentle, never punished",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Week focus",
                    value = formatMinutes(state.stats.weekMinutes),
                    emoji = "\u23F3",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAddTask, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add task")
                }
                FilledTonalButton(onClick = onOpenProgress, modifier = Modifier.weight(1f)) {
                    Icon(AshoraIcons.Paw, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Progress")
                }
            }
        }

        item {
            SectionHeader(
                title = "Up next",
                actionLabel = "See all",
                onAction = onOpenTasks,
            )
        }

        if (state.upNext.isEmpty()) {
            item {
                AshoraCard {
                    EmptyState(
                        title = "No tasks waiting",
                        message = "Asher is curled up with nothing to supervise. Add a task whenever you are ready.",
                    )
                    FilledTonalButton(
                        onClick = onAddTask,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add your first task")
                    }
                }
            }
        } else {
            items(state.upNext, key = { it.id }) { task ->
                HomeTaskRow(
                    task = task,
                    onToggle = { viewModel.toggleTask(task) },
                    onStart = {
                        viewModel.startFocusOn(task)
                        onOpenTimer()
                    },
                    onEdit = { onEditTask(task.id) },
                    onDelete = { viewModel.deleteTask(task) },
                )
            }
            if (state.pendingTasks.size > state.upNext.size) {
                item {
                    Text(
                        text = "+${state.pendingTasks.size - state.upNext.size} more waiting in Tasks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTaskRow(
    task: Task,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    TaskRow(
        task = task,
        onToggle = onToggle,
        onClick = onEdit,
        onStartTimer = onStart,
        onEdit = onEdit,
        onDelete = onDelete,
    )
}

private fun greetingFor(name: String): String {
    val hour = LocalTime.now().hour
    val prefix = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Still awake"
    }
    return "$prefix, $name"
}

private fun encouragement(minutes: Int, goal: Int, streak: Int, name: String): String = when {
    minutes == 0 && streak == 0 -> "A fresh start. Asher is stretching and ready."
    minutes == 0 -> "Asher saved your spot. One small session today?"
    minutes >= goal -> "Goal reached! Asher is doing happy little zoomies."
    minutes > 0 && streak > 1 -> "$streak days in a row \u2014 keep it gentle, $name."
    else -> "Asher is already curled up beside you."
}
