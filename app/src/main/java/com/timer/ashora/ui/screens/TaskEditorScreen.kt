package com.timer.ashora.ui.screens

import com.timer.ashora.ui.components.AshoraIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.timer.ashora.data.model.Priority
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.TaskEditorViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(
    container: AppContainer,
    taskId: Long?,
    onClose: () -> Unit,
) {
    val viewModel: TaskEditorViewModel = viewModel(
        factory = AshoraViewModelFactory(container, taskId),
    )
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val titleError by viewModel.titleError.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { viewModel.saved.collect { onClose() } }
        launch { viewModel.closing.collect { onClose() } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        AshoraTopBar(
            title = if (draft.isEditing) "Edit task" else "New task",
            subtitle = if (draft.isEditing) "Asher remembers the details" else "What would you like to do?",
            onBack = onClose,
            actions = {
                if (draft.isEditing) {
                    IconButton(onClick = { viewModel.delete() }) {
                        Icon(
                            imageVector = AshoraIcons.Trash,
                            contentDescription = "Delete task",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )

        Column(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { value -> viewModel.update { it.copy(title = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Task title") },
                isError = titleError,
                supportingText = {
                    if (titleError) {
                        Text("Please give this task a name.")
                    }
                },
                singleLine = true,
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = { value -> viewModel.update { it.copy(description = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Description (optional)") },
                minLines = 3,
            )

            AshoraCard {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AsherActivity.entries.toList()) { activity ->
                        SelectableChip(
                            label = "${activity.emoji} ${activity.label}",
                            selected = draft.activity == activity,
                            onClick = { viewModel.update { it.copy(activity = activity) } },
                        )
                    }
                }
                if (draft.activity == AsherActivity.CUSTOM) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.customCategory,
                        onValueChange = { value -> viewModel.update { it.copy(customCategory = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name your category") },
                        singleLine = true,
                    )
                }
            }

            AshoraCard {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = draft.dueDate?.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                                ?: "Add date",
                        )
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = draft.dueTime?.format(DateTimeFormatter.ofPattern("h:mm a"))
                                ?: "Add time",
                        )
                    }
                }
                if (draft.dueDate != null || draft.dueTime != null) {
                    TextButton(
                        onClick = { viewModel.update { it.copy(dueDate = null, dueTime = null) } },
                    ) {
                        Text("Clear date and time")
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Estimated duration",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${draft.estimatedMinutes} minutes",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                viewModel.update {
                                    it.copy(estimatedMinutes = (it.estimatedMinutes - 5).coerceAtLeast(5))
                                }
                            },
                        ) {
                            Icon(AshoraIcons.Remove, contentDescription = "Less time")
                        }
                        IconButton(
                            onClick = {
                                viewModel.update {
                                    it.copy(estimatedMinutes = (it.estimatedMinutes + 5).coerceAtMost(180))
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "More time")
                        }
                    }
                }
            }

            AshoraCard {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { priority ->
                        SelectableChip(
                            label = priority.label,
                            selected = draft.priority == priority,
                            onClick = { viewModel.update { it.copy(priority = priority) } },
                        )
                    }
                }
            }

            AshoraCard {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Reminder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (draft.reminderEnabled) {
                                "Asher will gently nudge you"
                            } else {
                                "No reminder"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = draft.reminderEnabled,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(reminderEnabled = value) }
                        },
                    )
                }
                if (draft.reminderEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 10, 30, 60).forEach { offset ->
                            SelectableChip(
                                label = if (offset == 0) "At time" else "$offset min before",
                                selected = draft.reminderOffsetMinutes == offset,
                                onClick = {
                                    viewModel.update { it.copy(reminderOffsetMinutes = offset) }
                                },
                            )
                        }
                    }
                    if (draft.dueDate == null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add a due date so the reminder knows when to arrive.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = { viewModel.save() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (draft.isEditing) "Save changes" else "Create task")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = draft.dueDate?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        viewModel.update {
                            it.copy(
                                dueDate = millis?.let { value ->
                                    Instant.ofEpochMilli(value).atZone(ZoneOffset.UTC).toLocalDate()
                                },
                            )
                        }
                        showDatePicker = false
                    },
                ) { Text("Set date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = draft.dueTime?.hour ?: 9,
            initialMinute = draft.dueTime?.minute ?: 0,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.update {
                            it.copy(dueTime = LocalTime.of(timePickerState.hour, timePickerState.minute))
                        }
                        showTimePicker = false
                    },
                ) { Text("Set time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            title = { Text("Due time") },
            text = {
                TimePicker(state = timePickerState)
            },
        )
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
