package com.timer.ashora.ui.screens

import com.timer.ashora.ui.components.AshoraIcons
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.ThemeMode
import com.timer.ashora.notifications.AlarmPlayer
import com.timer.ashora.notifications.CompletionSound
import com.timer.ashora.notifications.FocusDndAccess
import com.timer.ashora.ui.components.AccentColorPicker
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(container: AppContainer) {
    val viewModel: SettingsViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dnd by viewModel.dnd.collectAsStateWithLifecycle()
    // Re-read the access state when the user comes back from Android settings.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshDnd()
        onPauseOrDispose { }
    }

    var name by remember { mutableStateOf(settings.userName) }
    LaunchedEffect(settings.userName) {
        if (settings.userName != name) name = settings.userName
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setNotifications(granted)
    }

    val context = LocalContext.current
    var soundTarget by remember { mutableStateOf<SoundTarget?>(null) }

    soundTarget?.let { target ->
        val editingFocus = target == SoundTarget.FOCUS
        SoundPickerDialog(
            title = if (editingFocus) "Focus completion sound" else "Break completion sound",
            selected = CompletionSound.fromKey(
                if (editingFocus) settings.completionSound else settings.breakSound,
            ),
            onPreview = { sound ->
                AlarmPlayer.play(context, sound, settings.soundVolume, loop = false)
            },
            onSelect = { sound ->
                if (editingFocus) {
                    viewModel.setCompletionSound(sound.key)
                } else {
                    viewModel.setBreakSound(sound.key)
                }
                AlarmPlayer.stop()
                soundTarget = null
            },
            onDismiss = {
                AlarmPlayer.stop()
                soundTarget = null
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 30.dp),
    ) {
        AshoraTopBar(
            title = "Settings",
            subtitle = "Make Ashora feel like yours",
        )

        Column(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Appearance")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        ThemeChip(
                            label = when (mode) {
                                ThemeMode.SYSTEM -> "System"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            },
                            selected = settings.themeMode == mode,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setThemeMode(mode) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Light is warm cream and caramel; dark is warm charcoal and sage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                AccentColorPicker(
                    current = settings.accentColor,
                    onApply = { argb -> viewModel.setAccentColor(argb) },
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("You")
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viewModel.setUserName(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your name") },
                    placeholder = { Text("friend") },
                    singleLine = true,
                )
                Text(
                    text = "Asher uses this for his greetings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Focus timer")
                Spacer(Modifier.height(6.dp))
                StepperRow(
                    label = "Focus length",
                    value = settings.focusMinutes,
                    suffix = "min",
                    onChange = viewModel::setFocusMinutes,
                    step = 5,
                    range = 5..120,
                )
                StepperRow(
                    label = "Short break",
                    value = settings.shortBreakMinutes,
                    suffix = "min",
                    onChange = viewModel::setShortBreakMinutes,
                    step = 1,
                    range = 1..30,
                )
                StepperRow(
                    label = "Long break",
                    value = settings.longBreakMinutes,
                    suffix = "min",
                    onChange = viewModel::setLongBreakMinutes,
                    step = 5,
                    range = 5..60,
                )
                StepperRow(
                    label = "Sessions before long break",
                    value = settings.sessionsBeforeLongBreak,
                    suffix = "",
                    onChange = viewModel::setSessionsBeforeLongBreak,
                    step = 1,
                    range = 2..8,
                )
                ToggleRow(
                    label = "Auto-start breaks",
                    description = "Begin the break as soon as focus ends.",
                    checked = settings.autoStartBreaks,
                    onCheckedChange = viewModel::setAutoStartBreaks,
                )
                ToggleRow(
                    label = "Auto-start focus",
                    description = "Roll straight into the next focus session.",
                    checked = settings.autoStartFocus,
                    onCheckedChange = viewModel::setAutoStartFocus,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Focus & Distractions")
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    label = "Automatic Do Not Disturb",
                    description = "Let Ashora ask Android to hush interruptions while you focus.",
                    checked = settings.dndEnabled,
                    onCheckedChange = viewModel::setDndEnabled,
                )
                if (settings.dndEnabled) {
                    if (dnd.access == FocusDndAccess.MISSING) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Column(Modifier.padding(13.dp)) {
                                Text(
                                    text = "Android needs notification policy access",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "Do Not Disturb belongs to Android. Without this " +
                                        "access Ashora keeps its own focus mode inside the app, " +
                                        "but other apps keep notifying you. Ashora only switches " +
                                        "on its own rule and never changes a mode you turned on " +
                                        "yourself.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(viewModel.dndAccessIntent())
                                        }
                                    },
                                ) {
                                    Text("Open notification access settings")
                                }
                            }
                        }
                    } else {
                        ToggleRow(
                            label = "Only chosen activities",
                            description = "Turn this off to hush every focus activity.",
                            checked = settings.dndOnlySelectedActivities,
                            onCheckedChange = viewModel::setDndOnlySelected,
                        )
                        if (settings.dndOnlySelectedActivities) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Activities that switch it on",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            AsherActivity.entries.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { activity ->
                                        DndActivityChip(
                                            activity = activity,
                                            selected = activity.key in settings.dndActivities,
                                            modifier = Modifier.weight(1f),
                                            onClick = { viewModel.setDndActivity(activity) },
                                        )
                                    }
                                    repeat(3 - row.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        ToggleRow(
                            label = "Restore notifications after a session",
                            description = "Ashora removes only the rule it added when the session ends.",
                            checked = settings.dndRestoreAfterSession,
                            onCheckedChange = viewModel::setDndRestore,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Do Not Disturb may silence notifications and calls, " +
                        "depending on your Android settings. Ashora never touches " +
                        "emergency alerts or a mode you switched on yourself, and its " +
                        "in-app focus mode cannot block other apps.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Timer sounds & alerts")
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    label = "Timer sounds",
                    description = "Play a sound when focus or a break ends.",
                    checked = settings.soundEnabled,
                    onCheckedChange = viewModel::setSound,
                )
                ToggleRow(
                    label = "Vibration",
                    description = "A gentle double buzz with the alarm.",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = viewModel::setHaptics,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Volume",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${settings.soundVolume}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = settings.soundVolume.toFloat(),
                    onValueChange = { viewModel.setSoundVolume(it.toInt()) },
                    valueRange = 0f..100f,
                    steps = 19,
                )
                SoundRow(
                    label = "Focus completion",
                    sound = CompletionSound.fromKey(settings.completionSound),
                ) { soundTarget = SoundTarget.FOCUS }
                SoundRow(
                    label = "Break completion",
                    sound = CompletionSound.fromKey(settings.breakSound),
                ) { soundTarget = SoundTarget.BREAK }
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    label = "Repeat until dismissed",
                    description = "Keep the alarm ringing until you stop it.",
                    checked = settings.repeatSoundUntilDismissed,
                    onCheckedChange = viewModel::setRepeatSound,
                )
                Text(
                    text = "Sounds respect silent mode and Do Not Disturb, and play offline.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Reminders")
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    label = "Notifications",
                    description = "Timer updates and gentle task reminders.",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setNotifications(enabled)
                        }
                    },
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("Daily goal")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${settings.dailyGoalMinutes} minutes of focus each day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Slider(
                    value = settings.dailyGoalMinutes.toFloat(),
                    onValueChange = { viewModel.setDailyGoal(it.toInt()) },
                    valueRange = 15f..180f,
                    steps = 10,
                )
            }

            AshoraCard(Modifier.fillMaxWidth()) {
                CardTitle("About Ashora")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ashora is a cozy place to keep your tasks and focus sessions, " +
                        "with Asher \u2014 a soft silver-grey cat \u2014 as your companion. " +
                        "He studies, cooks, reads, works, cleans, exercises and naps right alongside you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Version 1.0 \u00B7 works fully offline \u00B7 no account needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Missing a day never breaks anything. Paw points and achievements only ever go up.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

private enum class SoundTarget { FOCUS, BREAK }

@Composable
private fun DndActivityChip(
    activity: AsherActivity,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = activity.emoji, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(4.dp))
            Text(
                text = activity.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SoundRow(
    label: String,
    sound: CompletionSound,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${sound.emoji}  ${sound.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = "Change",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SoundPickerDialog(
    title: String,
    selected: CompletionSound,
    onPreview: (CompletionSound) -> Unit,
    onSelect: (CompletionSound) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tap the play button to preview, then choose a sound.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                CompletionSound.entries.forEach { sound ->
                    val active = sound == selected
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clickable { onSelect(sound) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = sound.emoji)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = sound.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (active) {
                                Text(
                                    text = "Chosen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = { onPreview(sound) }) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Preview ${sound.label}",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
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
            modifier = Modifier.padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    suffix: String,
    onChange: (Int) -> Unit,
    step: Int,
    range: IntRange,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onChange((value - step).coerceIn(range.first, range.last)) }) {
            Icon(AshoraIcons.Remove, contentDescription = "Decrease $label")
        }
        Text(
            text = if (suffix.isBlank()) "$value" else "$value $suffix",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(64.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconButton(onClick = { onChange((value + step).coerceIn(range.first, range.last)) }) {
            Icon(Icons.Filled.Add, contentDescription = "Increase $label")
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}
