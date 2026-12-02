package com.timer.ashora.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.components.EmptyState
import com.timer.ashora.ui.components.TaskRow
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.TaskFilter
import com.timer.ashora.ui.viewmodel.TasksViewModel

@Composable
fun TasksScreen(
    container: AppContainer,
    onAddTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onOpenTimer: () -> Unit,
) {
    val viewModel: TasksViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AshoraTopBar(
                title = "Tasks",
                subtitle = "${state.pendingCount} pending \u00B7 ${state.completedCount} done",
                actions = {
                    IconButton(onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) viewModel.setSearch("")
                    }) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "Search tasks",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )

            if (searchOpen) {
                OutlinedTextField(
                    value = state.search,
                    onValueChange = viewModel::setSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    placeholder = { Text("Search tasks") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskFilter.entries.forEach { filter ->
                    val selected = state.filter == filter
                    val label = when (filter) {
                        TaskFilter.PENDING -> "Pending ${state.pendingCount}"
                        TaskFilter.COMPLETED -> "Done ${state.completedCount}"
                        TaskFilter.ALL -> "All ${state.all.size}"
                    }
                    Surface(
                        modifier = Modifier.clickable { viewModel.setFilter(filter) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    CategoryChip(
                        label = "\uD83D\uDC3E All",
                        selected = state.category == null,
                        onClick = { viewModel.setCategory(null) },
                    )
                }
                items(AsherActivity.entries.toList()) { activity ->
                    CategoryChip(
                        label = "${activity.emoji} ${activity.label}",
                        selected = state.category == activity,
                        onClick = {
                            viewModel.setCategory(if (state.category == activity) null else activity)
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.visible.isEmpty()) {
                    item {
                        AshoraCard {
                            EmptyState(
                                title = when (state.filter) {
                                    TaskFilter.PENDING -> "All clear"
                                    TaskFilter.COMPLETED -> "Nothing finished yet"
                                    TaskFilter.ALL -> "No tasks yet"
                                },
                                message = when (state.filter) {
                                    TaskFilter.PENDING -> "Nothing is waiting for you. Asher is very impressed."
                                    TaskFilter.COMPLETED -> "Completed tasks will gather here, like a little pile of wins."
                                    TaskFilter.ALL -> "Add your first task and Asher will help you keep track."
                                },
                            )
                        }
                    }
                } else {
                    items(state.visible, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            onToggle = { viewModel.toggleTask(task) },
                            onClick = { onEditTask(task.id) },
                            onStartTimer = {
                                viewModel.startTimer(task)
                                onOpenTimer()
                            },
                            onEdit = { onEditTask(task.id) },
                            onDelete = { viewModel.deleteTask(task) },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddTask,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 22.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add task") },
        )
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
